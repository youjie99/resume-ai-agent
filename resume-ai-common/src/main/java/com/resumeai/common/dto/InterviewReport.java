package com.resumeai.common.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class InterviewReport {
    private String sessionId;
    private int totalScore;
    private String level;
    private List<String> strengths;
    private List<String> weaknesses;
    private List<String> suggestions;
    private List<InterviewTurn> turns;
}
