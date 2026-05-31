package org.self.studyaiassitant.Config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetrieverOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BailianKnowledgeConfig {

    // 从配置文件读取 API-KEY
    @Value("${spring.ai.dashscope.api-key}")
    private String apiKey;

    @Bean
    public DashScopeApi dashScopeApi() {
        return DashScopeApi.builder()
                .apiKey(apiKey)
                .build();
    }

    @Bean
    //TODO后续使用时记得修改这个Name 对应于 知识库的名字
    public DashScopeDocumentRetriever dashScopeDocumentRetriever(DashScopeApi dashScopeApi) {
        return new DashScopeDocumentRetriever(
                dashScopeApi,
                DashScopeDocumentRetrieverOptions.builder()
                        .withIndexName("学习笔记") // ← 在这里改！
                        .withRerankTopN(3)
                        .build()
        );
    }
}
