package org.self.studyaiassitant.RAG;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer;
import org.springframework.stereotype.Component;

/**
 * 自定义重写器
 *
 */
@Component
public class QueryRewrite {
    private final QueryTransformer queryTransformer;

    public QueryRewrite(ChatModel dashscopeChatModel) {
        //创建一个 Builder 因为---RewriteQueryTransformer（查询重写）自己没有 AI 能力！
        ChatClient.Builder builder= ChatClient.builder(dashscopeChatModel);
        this.queryTransformer = RewriteQueryTransformer.builder()
                .chatClientBuilder(builder)
                .build();
    }

    public String doQueryRewrite(String message) {
        Query query = new Query(message);
        Query transform = queryTransformer.transform(query);
        return transform.text();

    }
}
