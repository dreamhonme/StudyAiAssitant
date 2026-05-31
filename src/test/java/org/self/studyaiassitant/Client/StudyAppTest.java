package org.self.studyaiassitant.Client;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.self.studyaiassitant.ChatMemory.RedisChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@SpringBootTest
@Disabled("需要连接知识库API，手动测试时移除")
class StudyAppTest {
    @Autowired
    private StudyApp studyApp;
    @Autowired
    private RedisChatMemory redisChatMemory;
    @Test
    void chatApp() {
        String chatId = UUID.randomUUID().toString();
        String userId = UUID.randomUUID().toString();

        String conversationId = userId + "_" + chatId;
//        String reply = studyApp.chatApp("你好，我是JAVA小白,小码。我想知道你是谁",chatId,userId);
//        System.out.println("AI 回复："+reply);
//        String reply2 = studyApp.chatApp("请问你知道我是谁吗",chatId,userId);
//        System.out.println("AI第二次回复："+reply2);

        String reply3 = studyApp.chatApp("来一题关于RAG 查询增强",chatId,userId);
        System.out.println("AI第三次次回复："+reply3);
        String reply4 = studyApp.chatApp("A",chatId,userId);
        System.out.println("AI第三次次回复："+reply4);
        //查看时候存入到了Redis
        System.out.println("\n===== Redis 中存储的聊天记录 =====");
        redisChatMemory.getChatHistory(conversationId).forEach(System.out::println);
    }
}