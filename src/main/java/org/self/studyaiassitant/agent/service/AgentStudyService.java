package org.self.studyaiassitant.agent.service;

import org.self.studyaiassitant.agent.core.AgentEngine;
import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Agent 模式门面。
 *
 * 与 Chat 模式（StudyApp）平级，两个模式通过意图路由切换：
 *   - "来一题/出题/继续" → StudyApp（Chat 模式）
 *   - "想学/教教我/学习" → AgentStudyService（Agent 模式）
 *
 * 内部流程：Plan(诊断+规划) → Execute(逐步 ReAct) → Reflect(复盘总结)
 */
@Service
public class AgentStudyService {

    private static final Logger log = LoggerFactory.getLogger(AgentStudyService.class);

    private final AgentEngine agentEngine;
    private final LearningProgressStore progressStore;

    public AgentStudyService(AgentEngine agentEngine, LearningProgressStore progressStore) {
        this.agentEngine = agentEngine;
        this.progressStore = progressStore;
    }

    /**
     * Agent 模式主入口。
     *
     * @param message 用户消息
     * @param chatId  会话 ID
     * @param userId  用户 ID
     * @return Agent 响应文本
     */
    public String chatWithAgent(String message, String chatId, String userId) {
        String conversationId = userId + "_" + chatId;

        // 1. 从 Redis 加载或创建上下文
        AgentContext context = loadOrCreateContext(userId, chatId);

        // 2. 记录用户消息
        context.logMessage("[用户] " + message);

        // 3. 交给 AgentEngine 处理
        try {
            String response = agentEngine.processTurn(message, context);

            // 4. 持久化上下文（支持断点续传）
            if (!"COMPLETED".equals(context.getPhase())) {
                progressStore.saveContext(context);
            }

            log.info("Agent response to user {}: {}", userId, truncate(response, 100));
            return response;

        } catch (Exception e) {
            log.error("AgentEngine error for user {}", userId, e);
            return "抱歉，我在思考时遇到了问题：" + e.getMessage() + "\n请稍后重试。";
        }
    }

    private AgentContext loadOrCreateContext(String userId, String chatId) {
        AgentContext context = progressStore.loadContext(userId, chatId);
        if (context != null) {
            log.info("Loaded existing agent context for user {}", userId);
            return context;
        }

        // 创建全新上下文
        context = new AgentContext();
        context.setUserId(userId);
        context.setChatId(chatId);
        context.setPhase("NEW");

        // 加载学习画像
        LearningProfile profile = progressStore.load(userId);
        if (profile == null) {
            profile = new LearningProfile();
            profile.setUserId(userId);
            log.info("Created new learning profile for user {}", userId);
        } else {
            log.info("Loaded existing learning profile for user {}, level: {}",
                    userId, profile.getLevel());
        }
        context.setProfile(profile);

        return context;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "null";
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
