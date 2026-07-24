package com.resumeai.common.dto;

import lombok.Data;

@Data
public class InterviewEvaluation {
    private int score;
    private String feedback = "";
    private String referencePoints = "";
    private String nextQuestion = "";
    private String nextQuestionType = "";
}
