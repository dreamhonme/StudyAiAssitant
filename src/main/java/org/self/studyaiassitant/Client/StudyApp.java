package org.self.studyaiassitant.Client;


import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import lombok.extern.slf4j.Slf4j;
import org.self.studyaiassitant.ChatMemory.RedisChatMemory;
import org.self.studyaiassitant.Constant.StudyAssistantPrompt;
import org.self.studyaiassitant.RAG.QueryRewrite;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Component
public class StudyApp {
    private  final ChatClient chatClient;

    @Autowired
    private QueryRewrite queryRewrite;

//    @Autowired
//    private VectorStore vectorStore;
    @Autowired
    private DashScopeDocumentRetriever bailianRetriever;
    //构造短期记忆---消息窗口聊天内存
    ChatMemory shotTermMemory = MessageWindowChatMemory.builder()
            .maxMessages(10)
            .build();

    //构造函数
    public StudyApp(ChatModel dashscopeChatModel, RedisChatMemory redisChatMemory, ChatClient.Builder chatClientBuilder) {
        chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem(StudyAssistantPrompt.STUDY_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(shotTermMemory).build(),
                        MessageChatMemoryAdvisor.builder(redisChatMemory).build()
                )
                .build();
        //不能使用直接使用需要自定义一个 应为这个默认的话会将问题重写为英文
//        this.rewriteQueryTransformer = RewriteQueryTransformer.builder()
//                .chatClientBuilder(chatClientBuilder)
//                .build();

    }

    public String chatApp(String message, String chatId, String userId) {
        String conversationId = userId + "_" + chatId;
        //判断：用户是要出题？还是在回答问题？
        boolean needGenerateQuestion = isNeedGenerateQuestion(message);
        if (needGenerateQuestion) {

            // 【出题流程】用户要出题 → 重写关键词 → 生成题目
            log.info("=== 用户请求出题 ===");
            String keyword = queryRewrite.doQueryRewrite(message);
            log.info("原始提问：{}，重写后关键词：{}", message, keyword);

            // 阿里云百炼知识库检索
            List<Document> docs = bailianRetriever.retrieve(new Query(keyword));

            String knowledge = docs.stream()
                    .map(doc -> doc.getText())
                    .collect(Collectors.joining("\n---\n"));
            log.info("知识库内容：{}", knowledge);

            // 发送出题指令（完全贴合你的提示词）
            String prompt = """
                    你是Java考试出题老师，围绕指定知识点，严格依据下方参考资料出题，禁止编造内容
                                 【知识点】%s
                                 【参考资料】%s
                                 请出一道单选题，仅输出题目与选项，不要给出答案
                    """.formatted(keyword,knowledge);

            return chatClient.prompt()
                    .user(prompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .call()
                    .content();

        } else {
            // ==============================================
            // 【判分流程】用户在回答 → 直接判分 + 给解析
            // ==============================================
            log.info("=== 用户回答问题，执行判分 ===");
            String reply = chatClient.prompt()
                    .user(message)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .call()
                    .content();
            log.info("LLM判分回复({}字符): {}", reply.length(), reply.length() > 200 ? reply.substring(0, 200) + "..." : reply);
            return reply;
        }
    }




    /**
     * 判断：用户是不是要【出题】
     * 只有包含这些关键词，才触发出题！
     * 其他全部当成【回答/聊天】
     */
    private boolean isNeedGenerateQuestion(String message) {
        String lower = message.toLowerCase();
        return lower.contains("出题")
                || lower.contains("来一题")
                || lower.contains("再来一题")
                || lower.contains("继续")
                || lower.contains("题目")
                || lower.contains("知识点");
    }
}
