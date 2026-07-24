package com.resumeai.rag.store;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.resumeai.rag.embedding.EmbeddingService;
import com.resumeai.rag.model.DocumentChunk;
import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;
import io.milvus.v2.service.collection.request.CreateCollectionReq;
import io.milvus.v2.service.vector.request.InsertReq;
import io.milvus.v2.service.vector.request.SearchReq;
import io.milvus.v2.service.vector.request.data.FloatVec;
import io.milvus.v2.service.vector.request.DeleteReq;
import io.milvus.v2.service.vector.response.SearchResp;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "rag.vector-store", havingValue = "milvus")
public class MilvusVectorStore implements VectorStore {
    private static final int DIMENSION = 256;
    private final EmbeddingService embeddingService;
    private final MilvusClientV2 client;
    private final String collectionName;
    private final Gson gson = new Gson();

    public MilvusVectorStore(EmbeddingService embeddingService,
                             @Value("${rag.milvus.uri:http://localhost:19530}") String uri,
                             @Value("${rag.milvus.token:root:Milvus}") String token,
                             @Value("${rag.milvus.collection:resume_knowledge}") String collectionName) {
        this.embeddingService = embeddingService;
        this.collectionName = collectionName;
        this.client = new MilvusClientV2(ConnectConfig.builder().uri(uri).token(token).build());
        ensureCollection();
    }

    private void ensureCollection() {
        try {
            client.createCollection(CreateCollectionReq.builder()
                    .collectionName(collectionName)
                    .dimension(DIMENSION)
                    .metricType("COSINE")
                    .build());
        } catch (Exception ignored) {
            // Milvus returns an error when the collection already exists; it is safe to reuse it.
        }
    }

    @Override
    public void upsert(List<DocumentChunk> chunks) {
        List<JsonObject> rows = new ArrayList<>();
        for (DocumentChunk chunk : chunks) {
            JsonObject row = new JsonObject();
            row.addProperty("id", stableId(chunk.getId()));
            row.add("vector", gson.toJsonTree(toList(embeddingService.embed(chunk.getText()))));
            row.addProperty("text", chunk.getText());
            row.addProperty("source", chunk.getMetadata().getOrDefault("source", ""));
            row.addProperty("documentId", chunk.getMetadata().getOrDefault("documentId", ""));
            row.addProperty("category", chunk.getMetadata().getOrDefault("category", "GENERAL"));
            rows.add(row);
        }
        client.insert(InsertReq.builder().collectionName(collectionName).data(rows).build());
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        String escaped = documentId.replace("\\", "\\\\").replace("\"", "\\\"");
        client.delete(DeleteReq.builder().collectionName(collectionName)
                .filter("documentId == \"" + escaped + "\"").build());
    }

    @Override
    public List<DocumentChunk> search(String query, int topK) {
        SearchReq request = SearchReq.builder()
                .collectionName(collectionName)
                .data(List.of(new FloatVec(embeddingService.embed(query))))
                .outputFields(List.of("text", "source"))
                .topK(Math.max(1, topK))
                .build();
        SearchResp response = client.search(request);
        if (response.getSearchResults() == null || response.getSearchResults().isEmpty()) return List.of();
        return response.getSearchResults().get(0).stream().map(result -> {
            Map<String, Object> fields = result.getEntity();
            String text = String.valueOf(fields.getOrDefault("text", ""));
            String source = String.valueOf(fields.getOrDefault("source", ""));
            return new DocumentChunk(String.valueOf(result.getId()), text, Map.of("source", source));
        }).toList();
    }

    private long stableId(String id) {
        return Integer.toUnsignedLong(id.hashCode());
    }

    private List<Float> toList(float[] vector) {
        List<Float> result = new ArrayList<>(vector.length);
        for (float value : vector) result.add(value);
        return result;
    }
}
