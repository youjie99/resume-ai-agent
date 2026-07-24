package com.resumeai.server.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeai.ai.agent.AssistantAgent;
import com.resumeai.ai.agent.JobAgent;
import com.resumeai.ai.agent.ResumeAgent;
import com.resumeai.common.dto.*;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.rag.service.RagService;
import com.resumeai.server.cache.CacheService;
import com.resumeai.server.entity.ResumeRecord;
import com.resumeai.server.utils.UserContext;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class AgentRouterService {
    private static final Logger log = LoggerFactory.getLogger(AgentRouterService.class);
    private final AssistantAgent assistantAgent;
    private final ResumeAgent resumeAgent;
    private final JobAgent jobAgent;
    private final JobMatchService jobMatchService;
    private final InterviewService interviewService;
    private final ResumeRecordService resumeRecordService;
    private final RagService ragService;
    private final CacheService cacheService;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public AgentRouterService(AssistantAgent assistantAgent, ResumeAgent resumeAgent, JobAgent jobAgent,
                              JobMatchService jobMatchService, InterviewService interviewService,
                              ResumeRecordService resumeRecordService, RagService ragService,
                              CacheService cacheService, ObjectMapper objectMapper,
                              MeterRegistry meterRegistry) {
        this.assistantAgent = assistantAgent;
        this.resumeAgent = resumeAgent;
        this.jobAgent = jobAgent;
        this.jobMatchService = jobMatchService;
        this.interviewService = interviewService;
        this.resumeRecordService = resumeRecordService;
        this.ragService = ragService;
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    public ChatResponse chat(ChatRequest request) {
        if (request.getMessage() == null || request.getMessage().isBlank()) {
            throw new BusinessException("\u5bf9\u8bdd\u5185\u5bb9\u4e0d\u80fd\u4e3a\u7a7a");
        }
        String sessionId = request.getSessionId() == null || request.getSessionId().isBlank()
                ? UUID.randomUUID().toString() : request.getSessionId();
        List<ChatMessage> history = loadHistory(sessionId);
        RouteDecision decision = route(request);
        String route = decision.route();
        long startedAt = System.nanoTime();
        Object data = null;
        String content;

        try {
            switch (route) {
                case "ATS_AGENT" -> {
                    requireResumeAndJd(request);
                    AtsScoreResult ats = jobMatchService.match(request.getJd(), Long.parseLong(request.getResumeId()));
                    data = ats;
                    content = "## ATS \u5339\u914d\u7ed3\u679c\n\n\u603b\u5206\uff1a**" + ats.getScore()
                            + "/100**\n\n\u7f3a\u5931\u6280\u80fd\uff1a"
                            + (ats.getMissingSkills().isEmpty() ? "\u65e0" : String.join("\u3001", ats.getMissingSkills()))
                            + "\n\n" + String.join("\n", ats.getSuggestions());
                }
                case "OPTIMIZE_AGENT" -> {
                    requireResumeAndJd(request);
                    ResumeRecord resume = ownedResume(request.getResumeId());
                    String knowledge = ragService.retrieve(request.getJd() + "\n" + resume.getResumeContent(), 3);
                    content = resumeAgent.optimize(resume.getResumeContent(), request.getJd(), knowledge);
                }
                case "INTERVIEW_AGENT" -> {
                    requireResumeAndJd(request);
                    InterviewSession interview = interviewService.create(
                            Long.parseLong(request.getResumeId()), request.getJd(), 5);
                    data = interview;
                    content = "\u5df2\u521b\u5efa\u6a21\u62df\u9762\u8bd5\u3002\n\n**\u7b2c 1 \u9898\uff1a** "
                            + interview.getCurrentQuestion();
                }
                case "RESUME_AGENT" -> {
                    ResumeRecord resume = ownedResume(request.getResumeId());
                    data = objectMapper.convertValue(
                            readJson(resume.getAnalysisResult()), Object.class);
                    content = "## \u7b80\u5386\u7ed3\u6784\u5316\u7ed3\u679c\n\n```json\n"
                            + pretty(resume.getAnalysisResult()) + "\n```";
                }
                case "JD_AGENT" -> {
                    String jd = request.getJd() == null || request.getJd().isBlank()
                            ? request.getMessage() : request.getJd();
                    JobProfile profile = jobAgent.parse(jd);
                    data = profile;
                    content = "## \u5c97\u4f4d\u753b\u50cf\n\n```json\n"
                            + pretty(writeJson(profile)) + "\n```";
                }
                default -> {
                    String knowledge = ragService.retrieve(request.getMessage(), 4);
                    content = assistantAgent.answer(request.getMessage(), knowledge, history);
                }
            }
        } catch (RuntimeException exception) {
            recordMetrics(route, "error", System.nanoTime() - startedAt);
            throw exception;
        }

        history.add(new ChatMessage("user", request.getMessage()));
        history.add(new ChatMessage("assistant", content));
        saveHistory(sessionId, history);
        log.info("agent_route route={} confidence={} elapsedMs={} userId={}",
                route, decision.confidence(),
                (System.nanoTime() - startedAt) / 1_000_000, UserContext.requireUserId());
        recordMetrics(route, "success", System.nanoTime() - startedAt);
        return ChatResponse.builder().sessionId(sessionId).route(route)
                .confidence(decision.confidence()).content(content).data(data).build();
    }

    private void recordMetrics(String route, String outcome, long elapsedNanos) {
        meterRegistry.counter("resume_ai_agent_requests", "route", route, "outcome", outcome).increment();
        Timer.builder("resume_ai_agent_duration")
                .description("AI Agent request duration")
                .tag("route", route)
                .tag("outcome", outcome)
                .register(meterRegistry)
                .record(elapsedNanos, TimeUnit.NANOSECONDS);
    }

    private RouteDecision route(ChatRequest request) {
        if (request.getMode() != null && !request.getMode().isBlank()
                && !"AUTO".equalsIgnoreCase(request.getMode())) {
            return new RouteDecision(request.getMode().toUpperCase(Locale.ROOT), 1.0);
        }
        String message = request.getMessage().toLowerCase(Locale.ROOT);
        if (message.contains("ats") || message.contains("\u5339\u914d") || message.contains("\u8bc4\u5206"))
            return new RouteDecision("ATS_AGENT", 0.92);
        if (message.contains("\u4f18\u5316") || message.contains("\u6539\u5199"))
            return new RouteDecision("OPTIMIZE_AGENT", 0.9);
        if (message.contains("\u9762\u8bd5") || message.contains("\u51fa\u9898"))
            return new RouteDecision("INTERVIEW_AGENT", 0.9);
        if (message.contains("jd") || message.contains("\u5c97\u4f4d\u753b\u50cf"))
            return new RouteDecision("JD_AGENT", 0.88);
        if (message.contains("\u7b80\u5386") && request.getResumeId() != null)
            return new RouteDecision("RESUME_AGENT", 0.82);
        return new RouteDecision("RAG_ASSISTANT", 0.6);
    }

    private ResumeRecord ownedResume(String resumeId) {
        if (resumeId == null || resumeId.isBlank()) throw new BusinessException("\u8bf7\u586b\u5199\u7b80\u5386 ID");
        ResumeRecord record = resumeRecordService.lambdaQuery()
                .eq(ResumeRecord::getId, Long.parseLong(resumeId))
                .eq(ResumeRecord::getUserId, UserContext.requireUserId()).one();
        if (record == null) throw new BusinessException("\u7b80\u5386\u4e0d\u5b58\u5728\u6216\u65e0\u6743\u8bbf\u95ee");
        return record;
    }

    private void requireResumeAndJd(ChatRequest request) {
        if (request.getResumeId() == null || request.getResumeId().isBlank()
                || request.getJd() == null || request.getJd().isBlank()) {
            throw new BusinessException("\u8be5\u4efb\u52a1\u9700\u8981\u7b80\u5386 ID \u548c JD");
        }
    }

    private List<ChatMessage> loadHistory(String sessionId) {
        String json = cacheService.get("chat:session:" + UserContext.requireUserId() + ":" + sessionId);
        if (json == null) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    private void saveHistory(String sessionId, List<ChatMessage> history) {
        cacheService.put("chat:session:" + UserContext.requireUserId() + ":" + sessionId,
                writeJson(history), Duration.ofHours(24));
    }

    private Object readJson(String json) {
        try { return objectMapper.readValue(json, Object.class); }
        catch (JsonProcessingException e) { return json; }
    }

    private String writeJson(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new BusinessException("\u5bf9\u8bdd\u6570\u636e\u5e8f\u5217\u5316\u5931\u8d25"); }
    }

    private String pretty(String json) {
        try { return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(readJson(json)); }
        catch (JsonProcessingException e) { return json; }
    }

    private record RouteDecision(String route, double confidence) {}
}
