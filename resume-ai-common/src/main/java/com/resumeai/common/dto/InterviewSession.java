package com.resumeai.common.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class InterviewSession {
    private String sessionId;
    private Long userId;
    private Long resumeId;
    private String jd;
    private String status = "ACTIVE";
    private String currentQuestion;
    private String questionType;
    private int currentRound;
    private int maxRounds = 5;
    private LocalDateTime createdAt;
    private List<InterviewTurn> turns = new ArrayList<>();
    private AtsScoreResult atsContext;
}
