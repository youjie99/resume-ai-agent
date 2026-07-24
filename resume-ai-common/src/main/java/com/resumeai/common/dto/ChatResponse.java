package com.resumeai.common.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ChatResponse {
    private String sessionId;
    private String route;
    private double confidence;
    private String content;
    private Object data;
}
