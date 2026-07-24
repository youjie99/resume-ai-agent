package com.resumeai.server.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeai.ai.agent.ResumeAgent;
import com.resumeai.common.dto.ResumeProfile;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.common.result.Result;
import com.resumeai.server.entity.ResumeRecord;
import com.resumeai.server.service.ResumeFileService;
import com.resumeai.server.service.ResumeRecordService;
import com.resumeai.server.utils.UserContext;
import com.resumeai.rag.service.RagService;
import com.resumeai.server.cache.CacheService;
import com.resumeai.server.storage.FileStorageService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.time.Duration;
import com.resumeai.server.utils.InputGuard;

@RestController
@RequestMapping("/resume")
public class ResumeController {
    private final ResumeAgent resumeAgent;
    private final ResumeFileService resumeFileService;
    private final ResumeRecordService resumeRecordService;
    private final ObjectMapper objectMapper;
    private final RagService ragService;
    private final FileStorageService fileStorageService;
    private final CacheService cacheService;

    public ResumeController(ResumeAgent resumeAgent, ResumeFileService resumeFileService,
                            ResumeRecordService resumeRecordService, ObjectMapper objectMapper,
                            RagService ragService, FileStorageService fileStorageService,
                            CacheService cacheService) {
        this.resumeAgent = resumeAgent;
        this.resumeFileService = resumeFileService;
        this.resumeRecordService = resumeRecordService;
        this.objectMapper = objectMapper;
        this.ragService = ragService;
        this.fileStorageService = fileStorageService;
        this.cacheService = cacheService;
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) throws Exception {
        if (file.isEmpty() || file.getOriginalFilename() == null) {
            throw new BusinessException("\u8bf7\u9009\u62e9\u7b80\u5386\u6587\u4ef6");
        }
        String storageKey = UserContext.requireUserId() + "/" + UUID.randomUUID() + "-"
                + file.getOriginalFilename().replaceAll("[^a-zA-Z0-9._-]", "_");
        boolean stored = false;
        try {
            String storedAt = fileStorageService.put(storageKey, file);
            stored = true;
            String resumeText = resumeFileService.parse(file);
            InputGuard.maxLength(resumeText, 100_000, "\u7b80\u5386\u6587\u672c");
            if (resumeText.isBlank()) {
                throw new BusinessException("\u672a\u80fd\u4ece\u6587\u4ef6\u4e2d\u63d0\u53d6\u6587\u672c");
            }
            ResumeProfile profile = resumeAgent.parse(resumeText);
            ResumeRecord record = new ResumeRecord();
            record.setUserId(UserContext.requireUserId());
            record.setFileName(file.getOriginalFilename());
            record.setResumeContent(resumeText);
            record.setAnalysisResult(objectMapper.writeValueAsString(profile));
            resumeRecordService.save(record);
            cacheService.put("resume:profile:" + record.getId(), record.getAnalysisResult(),
                    Duration.ofHours(24));
            return Result.success(Map.of("id", record.getId().toString(), "profile", profile, "storedAt", storedAt));
        } catch (Exception exception) {
            if (stored) {
                try {
                    fileStorageService.delete(storageKey);
                } catch (Exception cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw exception;
        }
    }

    @GetMapping("/list")
    public Result<List<ResumeRecord>> list() {
        return Result.success(resumeRecordService.lambdaQuery()
                .eq(ResumeRecord::getUserId, UserContext.requireUserId())
                .orderByDesc(ResumeRecord::getId).list());
    }

    @GetMapping("/{id}")
    public Result<ResumeRecord> detail(@PathVariable("id") Long id) {
        ResumeRecord record = ownedRecord(id);
        return Result.success(record);
    }

    @PostMapping("/optimize")
    public Result<String> optimize(@RequestBody Map<String, String> params) {
        String resumeId = params.get("resumeId");
        String jd = params.get("jd");
        InputGuard.maxLength(jd, 30_000, "JD");
        if (resumeId == null || jd == null || jd.isBlank()) {
            throw new BusinessException("简历 ID 和岗位描述不能为空");
        }
        ResumeRecord record;
        try {
            record = ownedRecord(Long.parseLong(resumeId));
        } catch (NumberFormatException e) {
            throw new BusinessException("简历 ID 格式不正确");
        }
        String knowledge = ragService.retrieve(jd + "\n" + record.getResumeContent(), 3);
        return Result.success(resumeAgent.optimize(record.getResumeContent(), jd, knowledge));
    }

    private ResumeRecord ownedRecord(Long id) {
        ResumeRecord record = resumeRecordService.lambdaQuery()
                .eq(ResumeRecord::getId, id)
                .eq(ResumeRecord::getUserId, UserContext.requireUserId()).one();
        if (record == null) {
            throw new BusinessException("简历不存在或无权访问");
        }
        return record;
    }
}
