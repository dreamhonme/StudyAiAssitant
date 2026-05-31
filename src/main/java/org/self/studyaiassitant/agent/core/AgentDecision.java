package org.self.studyaiassitant.agent.core;

public class AgentDecision {

    public enum ActionType {
        CALL_TOOL,
        OUTPUT_TEXT,
        WAIT_ANSWER,
        COMPLETE_STEP,
        FINISH
    }

    private ActionType actionType;
    private String toolName;
    private String toolInput;
    private String outputText;
    private String reasoning;

    public ActionType getActionType() { return actionType; }
    public void setActionType(ActionType actionType) { this.actionType = actionType; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public String getToolInput() { return toolInput; }
    public void setToolInput(String toolInput) { this.toolInput = toolInput; }

    public String getOutputText() { return outputText; }
    public void setOutputText(String outputText) { this.outputText = outputText; }

    public String getReasoning() { return reasoning; }
    public void setReasoning(String reasoning) { this.reasoning = reasoning; }
}
