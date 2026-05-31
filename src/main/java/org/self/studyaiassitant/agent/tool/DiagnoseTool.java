package org.self.studyaiassitant.agent.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

@Component
public class DiagnoseTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(DiagnoseTool.class);
    private final ChatClient chatClient;

    private static final String DIAGNOSE_PROMPT = """
            你是一位Java教学诊断专家。请根据用户的消息判断其Java水平。

            请从以下维度诊断并严格以JSON格式返回：
            {
              "level": "BEGINNER / INTERMEDIATE / ADVANCED",
              "reason": "简短诊断理由"
            }

            水平定义：
            - BEGINNER：初学者，基础语法不熟或完全零基础
            - INTERMEDIATE：有一定基础，能理解概念但缺乏实践
            - ADVANCED：经验丰富，需要深度或底层原理内容

            用户消息：%s
            """;

    public DiagnoseTool(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    @Override
    public String getName() { return "diagnose"; }

    @Override
    public String getDescription() {
        return "诊断用户当前Java水平，返回 BEGINNER/INTERMEDIATE/ADVANCED";
    }

    @Override
    public ToolResult execute(String input) {
        try {
            log.info("DiagnoseTool executing for input: {}", input);
            String response = chatClient.prompt()
                    .user(DIAGNOSE_PROMPT.formatted(input))
                    .call()
                    .content();
            return ToolResult.ok(response, "诊断完成");
        } catch (Exception e) {
            log.error("DiagnoseTool failed", e);
            return ToolResult.fail("诊断失败：" + e.getMessage());
        }
    }
}
