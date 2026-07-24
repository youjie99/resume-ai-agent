package com.resumeai.rag.store;

import com.resumeai.rag.embedding.EmbeddingService;
import com.resumeai.rag.model.DocumentChunk;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@ConditionalOnProperty(name = "rag.vector-store", havingValue = "local", matchIfMissing = true)
public class LocalVectorStore implements VectorStore {
    private final EmbeddingService embeddingService;
    private final List<StoredChunk> chunks = new CopyOnWriteArrayList<>();

    public LocalVectorStore(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @Override
    public void upsert(List<DocumentChunk> documents) {
        for (DocumentChunk document : documents) {
            chunks.removeIf(existing -> existing.document().getId().equals(document.getId()));
            chunks.add(new StoredChunk(document, embeddingService.embed(document.getText())));
        }
    }

    @Override
    public List<DocumentChunk> search(String query, int topK) {
        float[] queryVector = embeddingService.embed(query);
        return chunks.stream()
                .sorted(Comparator.comparingDouble(
                        item -> -embeddingService.cosine(queryVector, item.vector())))
                .limit(Math.max(1, topK))
                .map(StoredChunk::document)
                .toList();
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        chunks.removeIf(item -> documentId.equals(
                item.document().getMetadata().get("documentId")));
    }

    private record StoredChunk(DocumentChunk document, float[] vector) {
    }
}
