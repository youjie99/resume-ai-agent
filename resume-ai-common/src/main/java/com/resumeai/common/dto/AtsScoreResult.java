package com.resumeai.common.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class AtsScoreResult {
    private int score;
    private Map<String, Integer> dimensions;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> suggestions;
    private ResumeProfile resumeProfile;
    private JobProfile jobProfile;
}
