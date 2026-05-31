package org.self.studyaiassitant.agent.model;

import java.util.ArrayList;
import java.util.List;

public class LearningPlan {

    private String summary;
    private List<PlanStep> steps = new ArrayList<>();

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public List<PlanStep> getSteps() { return steps; }
    public void setSteps(List<PlanStep> steps) { this.steps = steps; }

    public PlanStep currentStep() {
        if (steps.isEmpty()) return null;
        return steps.stream()
                .filter(s -> "IN_PROGRESS".equals(s.getStatus()))
                .findFirst()
                .orElse(null);
    }

    public boolean allCompleted() {
        return steps.stream().allMatch(s -> "COMPLETED".equals(s.getStatus()));
    }
}
