package com.resumeai.common.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ResumeProfile {
    private String name = "";
    private String education = "";
    private Integer yearsOfExperience = 0;
    private List<String> skills = new ArrayList<>();
    private List<Project> projects = new ArrayList<>();
    private List<String> experiences = new ArrayList<>();
    private List<String> highlights = new ArrayList<>();

    @Data
    public static class Project {
        private String name = "";
        private List<String> technologies = new ArrayList<>();
        private String description = "";
    }
}
