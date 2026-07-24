package com.resumeai.common.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class JobProfile {
    private String position = "";
    private String level = "";
    private Integer requiredYears = 0;
    private List<String> requiredSkills = new ArrayList<>();
    private List<String> preferredSkills = new ArrayList<>();
    private List<String> responsibilities = new ArrayList<>();
    private List<String> keywords = new ArrayList<>();
}
