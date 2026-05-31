package org.self.studyaiassitant.agent.model;

import java.time.LocalDateTime;

public class StepRecord {

    private String phase;       // THINK, ACT, OBSERVE
    private String toolName;
    private String input;
    private String output;
    private LocalDateTime timestamp = LocalDateTime.now();

    public StepRecord() {}

    public StepRecord(String phase, String toolName, String input, String output) {
        this.phase = phase;
        this.toolName = toolName;
        this.input = input;
        this.output = output;
    }

    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }

    public String getOutput() { return output; }
    public void setOutput(String output) { this.output = output; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
