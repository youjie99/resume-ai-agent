package com.resumeai.rag.service;

import com.resumeai.rag.model.DocumentChunk;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class DocumentSplitter {
    public List<DocumentChunk> split(String documentId, String text, int chunkSize, int overlap) {
        List<DocumentChunk> result = new ArrayList<>();
        if (text == null || text.isBlank()) return result;
        int safeSize = Math.max(100, chunkSize);
        int safeOverlap = Math.min(Math.max(0, overlap), safeSize - 1);
        int start = 0;
        int index = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + safeSize);
            String chunk = text.substring(start, end).trim();
            if (!chunk.isBlank()) {
                result.add(new DocumentChunk(documentId + "-" + index++, chunk,
                        new HashMap<>(java.util.Map.of("source", documentId))));
            }
            if (end == text.length()) break;
            start = end - safeOverlap;
        }
        return result;
    }
}
