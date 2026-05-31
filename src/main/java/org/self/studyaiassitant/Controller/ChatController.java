package org.self.studyaiassitant.Controller;

import lombok.extern.slf4j.Slf4j;
import org.self.studyaiassitant.Service.ChatService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/send")
    public ChatResponse send(@RequestBody ChatRequest request) {
        log.info("收到Chat请求: userId={}, chatId={}, message={}",
                request.userId(), request.chatId(), truncate(request.message(), 50));
        long start = System.currentTimeMillis();
        String reply = chatService.chat(request.message(), request.chatId(), request.userId());
        log.info("Chat响应完成: 耗时={}ms, 回复长度={}",
                System.currentTimeMillis() - start, reply != null ? reply.length() : 0);
        return new ChatResponse(reply);
    }

    @PostMapping("/agent/send")
    public ChatResponse agentSend(@RequestBody ChatRequest request) {
        log.info("收到Agent请求: userId={}, chatId={}, message={}",
                request.userId(), request.chatId(), truncate(request.message(), 50));
        long start = System.currentTimeMillis();
        String reply = chatService.agentChat(request.message(), request.chatId(), request.userId());
        log.info("Agent响应完成: 耗时={}ms, 回复长度={}",
                System.currentTimeMillis() - start, reply != null ? reply.length() : 0);
        return new ChatResponse(reply);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        log.debug("健康检查");
        return Map.of("status", "ok");
    }

    private String truncate(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }

    public record ChatRequest(String message, String chatId, String userId) {}
    public record ChatResponse(String reply) {}
}
