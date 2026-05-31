package org.self.studyaiassitant.agent.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

@Component
public class CodeAnalysisTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(CodeAnalysisTool.class);
    private final ChatClient chatClient;

    private static final String ANALYSIS_PROMPT = """
            你是一位Java代码评审专家。分析用户提交的代码，从以下维度给出反馈：

            【用户代码】
            %s

            【关联知识点】
            %s

            请按以下格式输出：
            1. 问题列表（语法、设计模式、最佳实践）
            2. 改进建议
            3. 标准写法参考
            """;

    public CodeAnalysisTool(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    @Override
    public String getName() { return "code_analysis"; }

    @Override
    public String getDescription() {
        return "分析用户提交的Java代码，给出改进建议，输入格式：代码片段|关联知识点";
    }

    @Override
    public ToolResult execute(String input) {
        try {
            String[] parts = input.split("\\|", 2);
            String code = parts[0].trim();
            String context = parts.length > 1 ? parts[1].trim() : "";

            log.info("CodeAnalysisTool analyzing code");
            String response = chatClient.prompt()
                    .user(ANALYSIS_PROMPT.formatted(code, context))
                    .call()
                    .content();

            return ToolResult.ok(response, "代码分析完成");
        } catch (Exception e) {
            log.error("CodeAnalysisTool failed", e);
            return ToolResult.fail("代码分析失败：" + e.getMessage());
        }
    }
}
