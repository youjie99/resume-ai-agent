package com.resumeai.server.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeai.ai.agent.InterviewAgent;
import com.resumeai.common.dto.*;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.server.cache.CacheService;
import com.resumeai.server.entity.InterviewRecord;
import com.resumeai.server.mapper.InterviewRecordMapper;
import com.resumeai.server.utils.UserContext;
import com.resumeai.rag.service.RagService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class InterviewService {
    private final InterviewAgent interviewAgent;
    private final JobMatchService jobMatchService;
    private final CacheService cacheService;
    private final ObjectMapper objectMapper;
    private final InterviewRecordMapper recordMapper;
    private final RagService ragService;

    public InterviewService(InterviewAgent interviewAgent, JobMatchService jobMatchService,
                            CacheService cacheService, ObjectMapper objectMapper,
                            InterviewRecordMapper recordMapper, RagService ragService) {
        this.interviewAgent = interviewAgent;
        this.jobMatchService = jobMatchService;
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
        this.recordMapper = recordMapper;
        this.ragService = ragService;
    }

    public InterviewSession create(Long resumeId, String jd, int maxRounds) {
        AtsScoreResult ats = jobMatchService.match(jd, resumeId);
        String knowledge = ragService.retrieve(jd + " " + String.join(" ", ats.getMissingSkills()), 4);
        InterviewEvaluation first = interviewAgent.firstQuestion(ats, knowledge);
        InterviewSession session = new InterviewSession();
        session.setSessionId(UUID.randomUUID().toString());
        session.setUserId(UserContext.requireUserId());
        session.setResumeId(resumeId);
        session.setJd(jd);
        session.setMaxRounds(Math.min(10, Math.max(3, maxRounds)));
        session.setCreatedAt(LocalDateTime.now());
        session.setCurrentRound(1);
        session.setCurrentQuestion(first.getNextQuestion());
        session.setQuestionType(first.getNextQuestionType());
        session.setAtsContext(ats);
        save(session);
        InterviewRecord record = new InterviewRecord();
        record.setSessionId(session.getSessionId());
        record.setUserId(session.getUserId());
        record.setResumeId(resumeId);
        record.setPositionName(ats.getJobProfile().getPosition());
        record.setStatus(session.getStatus());
        record.setSessionJson(writeJson(session));
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        recordMapper.insert(record);
        return session;
    }

    public InterviewSession answer(String sessionId, String answer) {
        InterviewSession session = getOwned(sessionId);
        if (!"ACTIVE".equals(session.getStatus())) {
            throw new BusinessException("\u8be5\u9762\u8bd5\u5df2\u7ed3\u675f");
        }
        if (answer == null || answer.isBlank()) {
            throw new BusinessException("\u9762\u8bd5\u56de\u7b54\u4e0d\u80fd\u4e3a\u7a7a");
        }
        AtsScoreResult ats = session.getAtsContext();
        if (ats == null) {
            ats = jobMatchService.match(session.getJd(), session.getResumeId());
            session.setAtsContext(ats);
        }
        String knowledge = ragService.retrieve(session.getCurrentQuestion() + " "
                + String.join(" ", ats.getMissingSkills()), 4);
        InterviewEvaluation evaluation = interviewAgent.evaluate(session, answer, ats, knowledge);

        InterviewTurn turn = new InterviewTurn();
        turn.setRound(session.getCurrentRound());
        turn.setQuestionType(session.getQuestionType());
        turn.setQuestion(session.getCurrentQuestion());
        turn.setAnswer(answer);
        turn.setScore(evaluation.getScore());
        turn.setFeedback(evaluation.getFeedback());
        turn.setReferencePoints(evaluation.getReferencePoints());
        session.getTurns().add(turn);

        if (session.getCurrentRound() >= session.getMaxRounds()) {
            session.setStatus("COMPLETED");
            session.setCurrentQuestion("");
        } else {
            session.setCurrentRound(session.getCurrentRound() + 1);
            session.setCurrentQuestion(evaluation.getNextQuestion());
            session.setQuestionType(evaluation.getNextQuestionType());
        }
        save(session);
        updateRecord(session, null);
        return session;
    }

    public InterviewSession get(String sessionId) {
        return getOwned(sessionId);
    }

    public InterviewReport report(String sessionId) {
        InterviewSession session = getOwned(sessionId);
        List<InterviewTurn> turns = session.getTurns();
        int total = turns.isEmpty() ? 0 :
                (int) Math.round(turns.stream().mapToInt(InterviewTurn::getScore).average().orElse(0));
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        turns.forEach(turn -> {
            if (turn.getScore() >= 75) strengths.add("第 " + turn.getRound() + " 轮：" + turn.getFeedback());
            if (turn.getScore() < 60) weaknesses.add("第 " + turn.getRound() + " 轮：" + turn.getFeedback());
        });
        List<String> suggestions = weaknesses.isEmpty()
                ? List.of("\u7ee7\u7eed\u4fdd\u6301\u7ed3\u6784\u5316\u8868\u8fbe\uff0c\u7528\u771f\u5b9e\u9879\u76ee\u6570\u636e\u652f\u6491\u7ed3\u8bba")
                : List.of("\u9488\u5bf9\u4f4e\u5206\u95ee\u9898\u8865\u9f50\u77e5\u8bc6\u70b9\u5e76\u91cd\u65b0\u7ec4\u7ec7 STAR \u56de\u7b54");
        InterviewReport report = InterviewReport.builder().sessionId(sessionId).totalScore(total)
                .level(total >= 85 ? "EXCELLENT" : total >= 70 ? "GOOD" : total >= 60 ? "PASS" : "NEEDS_IMPROVEMENT")
                .strengths(strengths).weaknesses(weaknesses).suggestions(suggestions).turns(turns).build();
        updateRecord(session, report);
        return report;
    }

    public List<InterviewRecord> history() {
        return recordMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<InterviewRecord>()
                .eq(InterviewRecord::getUserId, UserContext.requireUserId())
                .orderByDesc(InterviewRecord::getCreateTime))
                .stream().peek(record -> {
                    record.setSessionJson(null);
                    record.setReportJson(null);
                }).toList();
    }

    public InterviewRecord historyDetail(String sessionId) {
        InterviewRecord record = recordMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<InterviewRecord>()
                        .eq(InterviewRecord::getSessionId, sessionId)
                        .eq(InterviewRecord::getUserId, UserContext.requireUserId()));
        if (record == null) throw new BusinessException("\u9762\u8bd5\u8bb0\u5f55\u4e0d\u5b58\u5728");
        return record;
    }

    private InterviewSession getOwned(String sessionId) {
        String json = cacheService.get(key(sessionId));
        if (json == null) throw new BusinessException("\u9762\u8bd5\u4f1a\u8bdd\u4e0d\u5b58\u5728\u6216\u5df2\u8fc7\u671f");
        try {
            InterviewSession session = objectMapper.readValue(json, InterviewSession.class);
            if (!UserContext.requireUserId().equals(session.getUserId())) {
                throw new BusinessException("\u65e0\u6743\u8bbf\u95ee\u8be5\u9762\u8bd5\u4f1a\u8bdd");
            }
            return session;
        } catch (JsonProcessingException e) {
            throw new BusinessException("\u9762\u8bd5\u4f1a\u8bdd\u89e3\u6790\u5931\u8d25");
        }
    }

    private void save(InterviewSession session) {
        try {
            cacheService.put(key(session.getSessionId()), objectMapper.writeValueAsString(session),
                    Duration.ofHours(2));
        } catch (JsonProcessingException e) {
            throw new BusinessException("\u9762\u8bd5\u4f1a\u8bdd\u4fdd\u5b58\u5931\u8d25");
        }
    }

    private void updateRecord(InterviewSession session, InterviewReport report) {
        InterviewRecord record = recordMapper.selectById(session.getSessionId());
        if (record == null) return;
        record.setStatus(session.getStatus());
        record.setSessionJson(writeJson(session));
        record.setUpdateTime(LocalDateTime.now());
        if (report != null) {
            record.setTotalScore(report.getTotalScore());
            record.setReportJson(writeJson(report));
        }
        recordMapper.updateById(record);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException("\u9762\u8bd5\u8bb0\u5f55\u5e8f\u5217\u5316\u5931\u8d25");
        }
    }

    private String key(String sessionId) {
        return "interview:session:" + sessionId;
    }
}
