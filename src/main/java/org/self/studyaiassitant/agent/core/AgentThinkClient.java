package org.self.studyaiassitant.agent.core;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

/**
 * Agent 内部"思考"专用的 LLM 客户端。
 * 与用户看到的 ChatClient 隔离，不注入 ChatMemory，避免内部思考污染对话历史。
 */
@Component
public class AgentThinkClient {

    private final ChatClient chatClient;

    public AgentThinkClient(ChatModel dashscopeChatModel) {
        this.chatClient = ChatClient.builder(dashscopeChatModel).build();
    }

    public String think(String prompt) {
        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}
