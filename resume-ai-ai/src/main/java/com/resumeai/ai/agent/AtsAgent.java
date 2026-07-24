package com.resumeai.ai.agent;

import com.resumeai.common.dto.AtsScoreResult;
import com.resumeai.common.dto.JobProfile;
import com.resumeai.common.dto.ResumeProfile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AtsAgent {

    public AtsScoreResult score(ResumeProfile resume, JobProfile job, String resumeText) {
        Set<String> resumeTerms = normalized(resume.getSkills());
        safe(resume.getProjects()).forEach(p -> resumeTerms.addAll(normalized(p.getTechnologies())));
        List<String> required = safe(job.getRequiredSkills());

        List<String> matched = required.stream()
                .filter(skill -> resumeTerms.contains(normalize(skill))).distinct().toList();
        List<String> missing = required.stream()
                .filter(skill -> !resumeTerms.contains(normalize(skill))).distinct().toList();

        int keyword = ratio(safe(job.getKeywords()), t -> contains(resumeText, t), 30);
        int skill = ratio(required, t -> resumeTerms.contains(normalize(t)), 25);
        List<String> projectTexts = safe(resume.getProjects()).stream()
                .map(p -> p.getName() + " " + p.getDescription() + " "
                        + String.join(" ", safe(p.getTechnologies()))).toList();
        int project = ratio(required,
                t -> projectTexts.stream().anyMatch(text -> contains(text, t)), 20);
        int format = formatScore(resume);
        int experience = experienceScore(resume, job);

        LinkedHashMap<String, Integer> dimensions = new LinkedHashMap<>();
        dimensions.put("关键词匹配", keyword);
        dimensions.put("技能匹配", skill);
        dimensions.put("项目匹配", project);
        dimensions.put("格式完整度", format);
        dimensions.put("经验匹配", experience);

        List<String> suggestions = new ArrayList<>();
        if (!missing.isEmpty()) suggestions.add("如确实掌握，请补充技能及使用场景：" + String.join("、", missing));
        if (project < 12) suggestions.add("项目与岗位关联较弱，建议用 STAR 法则描述技术选型、职责和真实成果。");
        if (format < 12) suggestions.add("建议补齐教育背景、技能、工作经历和项目经历等标准模块。");
        if (experience < 6) suggestions.add("工作年限与岗位要求存在差距，建议突出同等复杂度项目和可迁移经验。");
        safe(job.getPreferredSkills()).stream()
                .filter(s -> !resumeTerms.contains(normalize(s))).limit(3)
                .forEach(s -> suggestions.add("加分项“" + s + "”尚未在简历中体现。"));

        return AtsScoreResult.builder()
                .score(dimensions.values().stream().mapToInt(Integer::intValue).sum())
                .dimensions(dimensions).matchedSkills(matched).missingSkills(missing)
                .suggestions(suggestions).resumeProfile(resume).jobProfile(job).build();
    }

    private int formatScore(ResumeProfile r) {
        int n = 0;
        if (!blank(r.getName())) n++;
        if (!blank(r.getEducation())) n++;
        if (!safe(r.getSkills()).isEmpty()) n++;
        if (!safe(r.getProjects()).isEmpty()) n++;
        if (!safe(r.getExperiences()).isEmpty()) n++;
        return Math.round(n / 5f * 15);
    }

    private int experienceScore(ResumeProfile r, JobProfile j) {
        int required = j.getRequiredYears() == null ? 0 : j.getRequiredYears();
        int actual = r.getYearsOfExperience() == null ? 0 : r.getYearsOfExperience();
        return required <= 0 ? 10 : Math.min(10, Math.round(actual / (float) required * 10));
    }

    private int ratio(List<String> terms, Matcher matcher, int max) {
        List<String> valid = safe(terms).stream().filter(t -> !blank(t)).distinct().toList();
        if (valid.isEmpty()) return max;
        return Math.round(valid.stream().filter(matcher::matches).count() / (float) valid.size() * max);
    }

    private Set<String> normalized(List<String> values) {
        return safe(values).stream().filter(v -> !blank(v)).map(this::normalize)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[\\s._\\-]+", "");
    }

    private boolean contains(String text, String term) {
        return normalize(text).contains(normalize(term));
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    @FunctionalInterface
    private interface Matcher {
        boolean matches(String value);
    }
}
