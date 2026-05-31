package org.self.studyaiassitant.agent.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class LearningProgressStore {

    private static final Logger log = LoggerFactory.getLogger(LearningProgressStore.class);
    private static final String PROFILE_KEY_PREFIX = "agent:profile:";
    private static final String CONTEXT_KEY_PREFIX = "agent:context:";
    private static final long CONTEXT_TTL_HOURS = 24;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public LearningProgressStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public void save(LearningProfile profile) {
        try {
            String json = objectMapper.writeValueAsString(profile);
            redisTemplate.opsForValue().set(PROFILE_KEY_PREFIX + profile.getUserId(), json);
            log.debug("Saved profile for user: {}", profile.getUserId());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize LearningProfile", e);
        }
    }

    public LearningProfile load(String userId) {
        try {
            String json = redisTemplate.opsForValue().get(PROFILE_KEY_PREFIX + userId);
            if (json == null) return null;
            return objectMapper.readValue(json, LearningProfile.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize LearningProfile", e);
            return null;
        }
    }

    public void saveContext(AgentContext context) {
        try {
            String json = objectMapper.writeValueAsString(context);
            String key = CONTEXT_KEY_PREFIX + context.getUserId() + ":" + context.getChatId();
            redisTemplate.opsForValue().set(key, json, CONTEXT_TTL_HOURS, TimeUnit.HOURS);
            log.debug("Saved agent context for user: {}", context.getUserId());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize AgentContext", e);
        }
    }

    public AgentContext loadContext(String userId, String chatId) {
        try {
            String json = redisTemplate.opsForValue().get(CONTEXT_KEY_PREFIX + userId + ":" + chatId);
            if (json == null) return null;
            return objectMapper.readValue(json, AgentContext.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize AgentContext", e);
            return null;
        }
    }

    public void deleteContext(String userId, String chatId) {
        redisTemplate.delete(CONTEXT_KEY_PREFIX + userId + ":" + chatId);
    }
}
