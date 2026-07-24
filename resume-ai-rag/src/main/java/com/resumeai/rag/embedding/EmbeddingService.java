package com.resumeai.rag.embedding;

import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * 可替换的 Embedding 抽象。当前默认实现不依赖外部模型，便于开发环境运行；
 * 生产环境可替换为 DashScope/OpenAI/BGE Embedding 实现。
 */
@Service
public class EmbeddingService {
    private static final int DIMENSION = 256;

    public float[] embed(String text) {
        float[] vector = new float[DIMENSION];
        if (text == null) return vector;
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String token : normalized.split("[^\\p{L}\\p{N}]+")) {
            if (token.isBlank()) continue;
            int index = Math.floorMod(token.hashCode(), DIMENSION);
            vector[index] += 1;
        }
        float norm = 0;
        for (float value : vector) norm += value * value;
        norm = (float) Math.sqrt(norm);
        if (norm > 0) for (int i = 0; i < vector.length; i++) vector[i] /= norm;
        return vector;
    }

    public double cosine(float[] left, float[] right) {
        double score = 0;
        for (int i = 0; i < Math.min(left.length, right.length); i++) score += left[i] * right[i];
        return score;
    }
}
