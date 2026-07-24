package com.resumeai.rag.service;

import com.resumeai.rag.model.DocumentChunk;
import com.resumeai.rag.store.VectorStore;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {
    private final DocumentSplitter splitter;
    private final VectorStore vectorStore;
    private final boolean enabled;

    public RagService(DocumentSplitter splitter, VectorStore vectorStore,
                      @Value("${rag.enabled:true}") boolean enabled) {
        this.splitter = splitter;
        this.vectorStore = vectorStore;
        this.enabled = enabled;
    }

    @PostConstruct
    public void loadDefaultKnowledge() {
        if (!enabled) return;
        List<DocumentChunk> chunks = splitter.split("builtin-resume-cases", """
                Java 项目描述建议使用 STAR：说明业务场景、个人职责、技术方案和真实结果。
                示例：基于 Spring Boot 设计订单服务，使用 Redis 缓存热点数据，并通过压测结果说明优化效果。

                简历优化必须保持事实真实，不得凭空添加公司、项目、技术或量化指标。
                技术栈关键词应同时出现在技能清单和对应项目经历中，方便 ATS 解析。
                """, 220, 40);
        vectorStore.upsert(chunks);
        vectorStore.upsert(splitter.split("builtin-interview-bank", """
                Java interview: explain dependency injection, Spring Boot auto-configuration,
                transaction propagation, JVM memory areas and concurrent collections.
                Database interview: explain index design, transaction isolation, slow query analysis
                and MySQL execution plans. Follow up with trade-offs and production incidents.
                Redis interview: ask about cache penetration, breakdown, avalanche, consistency,
                distributed locks and eviction policies. Require concrete project context.
                Project interview: use STAR. Ask for business background, personal responsibility,
                architecture decisions, alternatives, measurable results and retrospective.
                HR interview: motivation, conflict handling, learning ability, career goals and
                ownership. Avoid discriminatory or private questions.
                """, 260, 40));
    }

    public String retrieve(String query, int topK) {
        if (!enabled || query == null || query.isBlank()) return "";
        return vectorStore.search(query, topK).stream()
                .map(DocumentChunk::getText)
                .collect(Collectors.joining("\n\n"));
    }

    public int ingest(String source, String text) {
        return ingest("legacy-" + System.currentTimeMillis(), source, "GENERAL", text);
    }

    public int ingest(String documentId, String source, String category, String text) {
        if (!enabled) return 0;
        String safeSource = source == null || source.isBlank()
                ? "knowledge-" + System.currentTimeMillis() : source;
        List<DocumentChunk> chunks = splitter.split(safeSource, text, 500, 80);
        chunks.forEach(chunk -> {
            chunk.getMetadata().put("documentId", documentId);
            chunk.getMetadata().put("category", category == null ? "GENERAL" : category);
        });
        vectorStore.upsert(chunks);
        return chunks.size();
    }

    public void delete(String documentId) {
        if (enabled) vectorStore.deleteByDocumentId(documentId);
    }
}
