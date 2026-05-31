package org.self.studyaiassitant.Service;

import lombok.extern.slf4j.Slf4j;
import org.self.studyaiassitant.Client.StudyApp;
import org.self.studyaiassitant.agent.service.AgentStudyService;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ChatService {

    private final StudyApp studyApp;
    private final AgentStudyService agentStudyService;

    public ChatService(StudyApp studyApp, AgentStudyService agentStudyService) {
        this.studyApp = studyApp;
        this.agentStudyService = agentStudyService;
    }

    public String chat(String message, String chatId, String userId) {
        log.info("ChatService 分发到 StudyApp: userId={}, chatId={}", userId, chatId);
        String reply = studyApp.chatApp(message, chatId, userId);
        log.info("ChatService 返回 ({} chars): {}", reply != null ? reply.length() : 0, truncate(reply, 100));
        return reply;
    }

    public String agentChat(String message, String chatId, String userId) {
        log.info("ChatService 分发到 AgentStudyService: userId={}, chatId={}", userId, chatId);
        String reply = agentStudyService.chatWithAgent(message, chatId, userId);
        log.info("ChatService 返回 ({} chars): {}", reply != null ? reply.length() : 0, truncate(reply, 100));
        return reply;
    }

    private String truncate(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }
}
