package com.resumeai.ai.agent;

import com.resumeai.common.dto.AtsScoreResult;
import com.resumeai.common.dto.JobProfile;
import com.resumeai.common.dto.ResumeProfile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AtsAgentTest {
    private final AtsAgent agent = new AtsAgent();

    @Test
    void fullSkillMatchGetsAllSkillPoints() {
        ResumeProfile resume = resume(List.of("Java", "Spring Boot", "Redis"), 3);
        JobProfile job = job(List.of("Java", "SpringBoot", "Redis"), 3);
        AtsScoreResult result = agent.score(resume, job, "Java Spring Boot Redis");
        assertEquals(25, result.getDimensions().get("技能匹配"));
        assertTrue(result.getMissingSkills().isEmpty());
    }

    @Test
    void missingSkillsAreReported() {
        ResumeProfile resume = resume(List.of("Java"), 1);
        JobProfile job = job(List.of("Java", "Redis", "MySQL"), 2);
        AtsScoreResult result = agent.score(resume, job, "Java");
        assertTrue(result.getMissingSkills().containsAll(List.of("Redis", "MySQL")));
        assertTrue(result.getDimensions().get("技能匹配") < 25);
    }

    @Test
    void experienceScoreIsCappedAtTen() {
        ResumeProfile resume = resume(List.of("Java"), 8);
        JobProfile job = job(List.of("Java"), 3);
        AtsScoreResult result = agent.score(resume, job, "Java");
        assertEquals(10, result.getDimensions().get("经验匹配"));
    }

    private ResumeProfile resume(List<String> skills, int years) {
        ResumeProfile value = new ResumeProfile();
        value.setName("Candidate");
        value.setEducation("Bachelor");
        value.setSkills(skills);
        value.setYearsOfExperience(years);
        ResumeProfile.Project project = new ResumeProfile.Project();
        project.setName("Project");
        project.setTechnologies(skills);
        project.setDescription(String.join(" ", skills));
        value.setProjects(List.of(project));
        value.setExperiences(List.of("Backend development"));
        return value;
    }

    private JobProfile job(List<String> skills, int years) {
        JobProfile value = new JobProfile();
        value.setRequiredSkills(skills);
        value.setKeywords(skills);
        value.setRequiredYears(years);
        return value;
    }
}
