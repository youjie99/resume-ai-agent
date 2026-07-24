package com.resumeai.server.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeai.ai.agent.AtsAgent;
import com.resumeai.ai.agent.JobAgent;
import com.resumeai.ai.agent.ResumeAgent;
import com.resumeai.common.dto.AtsScoreResult;
import com.resumeai.common.dto.JobProfile;
import com.resumeai.common.dto.ResumeProfile;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.server.entity.ResumeRecord;
import com.resumeai.server.utils.UserContext;
import org.springframework.stereotype.Service;

@Service
public class JobMatchService {
    private final ResumeRecordService resumeRecordService;
    private final ResumeAgent resumeAgent;
    private final JobAgent jobAgent;
    private final AtsAgent atsAgent;
    private final ObjectMapper objectMapper;

    public JobMatchService(ResumeRecordService resumeRecordService, ResumeAgent resumeAgent,
                           JobAgent jobAgent, AtsAgent atsAgent, ObjectMapper objectMapper) {
        this.resumeRecordService = resumeRecordService;
        this.resumeAgent = resumeAgent;
        this.jobAgent = jobAgent;
        this.atsAgent = atsAgent;
        this.objectMapper = objectMapper;
    }

    public AtsScoreResult match(String jd, Long resumeId) {
        ResumeRecord record = resumeRecordService.lambdaQuery()
                .eq(ResumeRecord::getId, resumeId)
                .eq(ResumeRecord::getUserId, UserContext.requireUserId())
                .one();
        if (record == null) {
            throw new BusinessException("简历不存在或无权访问");
        }
        ResumeProfile resume = parseStoredProfile(record);
        JobProfile job = jobAgent.parse(jd);
        return atsAgent.score(resume, job, record.getResumeContent());
    }

    private ResumeProfile parseStoredProfile(ResumeRecord record) {
        try {
            return objectMapper.readValue(record.getAnalysisResult(), ResumeProfile.class);
        } catch (JsonProcessingException ignored) {
            return resumeAgent.parse(record.getResumeContent());
        }
    }
}
