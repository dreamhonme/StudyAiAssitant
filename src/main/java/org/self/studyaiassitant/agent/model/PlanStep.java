package org.self.studyaiassitant.agent.model;

public class PlanStep {

    private int stepIndex;
    private String topic;
    private String goal;
    private String difficulty = "BEGINNER";
    private String status = "PENDING"; // PENDING, IN_PROGRESS, COMPLETED

    public int getStepIndex() { return stepIndex; }
    public void setStepIndex(int stepIndex) { this.stepIndex = stepIndex; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
