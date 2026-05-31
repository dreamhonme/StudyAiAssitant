package org.self.studyaiassitant.agent.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

@Component
public class QuizGeneratorTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(QuizGeneratorTool.class);
    private final ChatClient chatClient;

    private static final String QUIZ_PROMPT = """
            你是一位Java考试出题老师。围绕指定知识点和难度级别出题。

            【知识点】%s
            【难度】%s
            【参考资料】%s

            要求：
            1. 出一道单选题，仅输出题目与选项，不要给出答案
            2. 严格依据参考资料出题，禁止编造内容
            3. 题目难度与指定难度匹配：
               - BEGINNER：基础概念、语法题
               - INTERMEDIATE：原理理解、代码分析题
               - ADVANCED：场景应用、设计原理题
            """;

    public QuizGeneratorTool(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    @Override
    public String getName() { return "quiz_generator"; }

    @Override
    public String getDescription() {
        return "根据知识点和难度生成一道单选题，输入格式：知识点|难度|参考资料";
    }

    @Override
    public ToolResult execute(String input) {
        try {
            // input format: topic|difficulty|reference
            String[] parts = input.split("\\|", 3);
            String topic = parts.length > 0 ? parts[0].trim() : input;
            String difficulty = parts.length > 1 ? parts[1].trim() : "BEGINNER";
            String reference = parts.length > 2 ? parts[2].trim() : "";

            log.info("QuizGeneratorTool: topic={}, difficulty={}", topic, difficulty);

            String response = chatClient.prompt()
                    .user(QUIZ_PROMPT.formatted(topic, difficulty, reference))
                    .call()
                    .content();

            return ToolResult.ok(response, "已出题，难度：" + difficulty);
        } catch (Exception e) {
            log.error("QuizGeneratorTool failed", e);
            return ToolResult.fail("出题失败：" + e.getMessage());
        }
    }
}
