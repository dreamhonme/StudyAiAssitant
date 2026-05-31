package org.self.studyaiassitant.ChatMemory;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 使用Redis实现长期记忆
 */
@Component
@RequiredArgsConstructor //自动生成构造方法
public class RedisChatMemory implements ChatMemory {

    private final StringRedisTemplate redisTemplate;

    //Redis 键名统一前缀
    private static final String PREFIX = "study:user:";

    /**
     * 构建唯一Redis Key
     * @param userId
     * @param chatId
     * @return
     */
    private String buildKey(String userId, String chatId) {
        return PREFIX + userId + ":chat:" + chatId;
    }

    /**
     * 保存到Redis
     * @param conversationId
     * @param messages
     */
    @Override
    public void add(String conversationId, List<Message> messages) {
        //先做判空条件
        if(conversationId == null || messages == null || messages.isEmpty()) return;

        String[] split = conversationId.split("_", 2);
        // 【改动2：加一行防错】
        if(split.length < 2) return;
        // conversationId 格式：userId_chatId
        String userId = split[0];
        String chatId = split[1];
        String key = buildKey(userId, chatId);

        // 把每一条消息存入Redis
        for (Message msg : messages) {
            redisTemplate.opsForList().rightPush(key, msg.getMessageType() + "：" + msg.getText());
        }
    }

    /**
     * 这边返回空是为了不干扰短期记忆，这边不参与AI上下文
     * @param conversationId
     * @return
     */
    @Override
    public List<Message> get(String conversationId) {
        return List.of();
    }


    /**
     * 清空对话
     * @param conversationId
     */
    @Override
    public void clear(String conversationId) {
        if(conversationId == null) return;
        String[] split = conversationId.split("_", 2);
        if(split.length < 2) return;
        String userId = split[0];
        String chatId = split[1];
        String key = buildKey(userId, chatId);
        redisTemplate.delete(key);
    }
    // 这个才是给你【打开会话、显示历史】用的
    public List<String> getChatHistory(String conversationId) {
        if(conversationId == null) return List.of();
        String[] split = conversationId.split("_", 2);
        if(split.length < 2) return List.of();
        String userId = split[0];
        String chatId = split[1];
        String key = buildKey(userId, chatId);
        return redisTemplate.opsForList().range(key, 0, -1);
    }


}
