package org.self.studyaiassitant.agent.tool;

public class ToolResult {

    private boolean success;
    private String output;
    private String summary;

    public ToolResult() {}

    public ToolResult(boolean success, String output, String summary) {
        this.success = success;
        this.output = output;
        this.summary = summary;
    }

    public static ToolResult ok(String output, String summary) {
        return new ToolResult(true, output, summary);
    }

    public static ToolResult fail(String error) {
        return new ToolResult(false, error, error);
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getOutput() { return output; }
    public void setOutput(String output) { this.output = output; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
}
