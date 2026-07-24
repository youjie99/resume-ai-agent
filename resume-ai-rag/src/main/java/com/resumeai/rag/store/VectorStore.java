package com.resumeai.rag.store;

import com.resumeai.rag.model.DocumentChunk;

import java.util.List;

public interface VectorStore {
    void upsert(List<DocumentChunk> chunks);
    List<DocumentChunk> search(String query, int topK);
    void deleteByDocumentId(String documentId);
}
