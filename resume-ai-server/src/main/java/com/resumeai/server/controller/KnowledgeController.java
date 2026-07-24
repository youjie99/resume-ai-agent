package com.resumeai.server.controller;

import com.resumeai.common.exception.BusinessException;
import com.resumeai.common.result.Result;
import com.resumeai.rag.service.RagService;
import com.resumeai.server.utils.UserContext;
import com.resumeai.server.service.KnowledgeDocumentService;
import com.resumeai.server.entity.KnowledgeDocument;
import com.resumeai.server.utils.InputGuard;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/knowledge")
public class KnowledgeController {
    private final RagService ragService;
    private final KnowledgeDocumentService documentService;

    public KnowledgeController(RagService ragService, KnowledgeDocumentService documentService) {
        this.ragService = ragService;
        this.documentService = documentService;
    }

    @PostMapping("/ingest")
    public Result<Map<String, Object>> ingest(@RequestBody Map<String, String> request) {
        UserContext.requireUserId();
        String text = request.get("text");
        InputGuard.maxLength(text, 200_000, "\u77e5\u8bc6\u5e93\u6587\u6863");
        if (text == null || text.isBlank()) {
            throw new BusinessException("知识库文本不能为空");
        }
        KnowledgeDocument document = documentService.ingest(
                request.get("source"), request.get("category"), text);
        return Result.success(Map.of("chunks", document.getChunkCount(),
                "documentId", document.getId().toString()));
    }

    @GetMapping("/search")
    public Result<String> search(@RequestParam("query") String query,
                                 @RequestParam(name = "topK", defaultValue = "3") int topK) {
        UserContext.requireUserId();
        if (query == null || query.isBlank()) {
            throw new BusinessException("检索内容不能为空");
        }
        InputGuard.maxLength(query, 2_000, "\u68c0\u7d22\u5185\u5bb9");
        return Result.success(ragService.retrieve(query, Math.min(Math.max(topK, 1), 10)));
    }

    @GetMapping("/documents")
    public Result<List<KnowledgeDocument>> documents() {
        return Result.success(documentService.list());
    }

    @DeleteMapping("/documents/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        documentService.delete(id);
        return Result.success(null);
    }
}
