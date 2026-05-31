package org.self.studyaiassitant.agent.tool;

public interface AgentTool {

    String getName();

    String getDescription();

    ToolResult execute(String input);
}
