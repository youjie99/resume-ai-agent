package com.resumeai.server.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.rag.service.RagService;
import com.resumeai.server.entity.KnowledgeDocument;
import com.resumeai.server.mapper.KnowledgeDocumentMapper;
import com.resumeai.server.utils.UserContext;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

@Service
public class KnowledgeDocumentService {
    private final KnowledgeDocumentMapper mapper;
    private final RagService ragService;

    public KnowledgeDocumentService(KnowledgeDocumentMapper mapper, RagService ragService) {
        this.mapper = mapper;
        this.ragService = ragService;
    }

    public KnowledgeDocument ingest(String source, String category, String text) {
        Long userId = UserContext.requireUserId();
        String hash = sha256(text);
        KnowledgeDocument existing = mapper.selectOne(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getUserId, userId)
                .eq(KnowledgeDocument::getContentHash, hash));
        if (existing != null && "ACTIVE".equals(existing.getStatus())) {
            throw new BusinessException("\u76f8\u540c\u5185\u5bb9\u5df2\u5b58\u5728\u4e8e\u77e5\u8bc6\u5e93");
        }

        KnowledgeDocument document = existing == null ? new KnowledgeDocument() : existing;
        document.setUserId(userId);
        document.setSourceName(source == null || source.isBlank() ? "\u672a\u547d\u540d\u6587\u6863" : source);
        document.setCategory(category == null || category.isBlank() ? "GENERAL" : category.toUpperCase());
        document.setContentHash(hash);
        document.setDocumentVersion(existing == null ? 1 : existing.getDocumentVersion() + 1);
        document.setStatus("PROCESSING");
        document.setCreateTime(existing == null ? LocalDateTime.now() : existing.getCreateTime());
        document.setUpdateTime(LocalDateTime.now());
        if (existing == null) mapper.insert(document); else mapper.updateById(document);

        try {
            int chunks = ragService.ingest(document.getId().toString(), document.getSourceName(),
                    document.getCategory(), text);
            document.setChunkCount(chunks);
            document.setStatus("ACTIVE");
            document.setUpdateTime(LocalDateTime.now());
            mapper.updateById(document);
            return document;
        } catch (Exception e) {
            document.setStatus("FAILED");
            document.setUpdateTime(LocalDateTime.now());
            mapper.updateById(document);
            throw e;
        }
    }

    public List<KnowledgeDocument> list() {
        return mapper.selectList(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getUserId, UserContext.requireUserId())
                .orderByDesc(KnowledgeDocument::getCreateTime));
    }

    public void delete(Long id) {
        KnowledgeDocument document = mapper.selectOne(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, id)
                .eq(KnowledgeDocument::getUserId, UserContext.requireUserId()));
        if (document == null) throw new BusinessException("\u77e5\u8bc6\u6587\u6863\u4e0d\u5b58\u5728");
        ragService.delete(id.toString());
        document.setStatus("DELETED");
        document.setUpdateTime(LocalDateTime.now());
        mapper.updateById(document);
    }

    private String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
