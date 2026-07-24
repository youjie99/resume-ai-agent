package com.resumeai.common.dto;

import lombok.Data;

@Data
public class InterviewTurn {
    private int round;
    private String questionType;
    private String question;
    private String answer;
    private int score;
    private String feedback;
    private String referencePoints;
}
