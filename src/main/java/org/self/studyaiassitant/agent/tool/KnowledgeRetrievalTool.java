package org.self.studyaiassitant.agent.tool;

import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class KnowledgeRetrievalTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeRetrievalTool.class);
    private final DashScopeDocumentRetriever bailianRetriever;

    public KnowledgeRetrievalTool(DashScopeDocumentRetriever bailianRetriever) {
        this.bailianRetriever = bailianRetriever;
    }

    @Override
    public String getName() { return "knowledge_retrieval"; }

    @Override
    public String getDescription() {
        return "从Java知识库检索相关学习资料，输入为搜索关键词";
    }

    @Override
    public ToolResult execute(String input) {
        try {
            log.info("KnowledgeRetrievalTool searching: {}", input);
            List<Document> docs = bailianRetriever.retrieve(new Query(input));
            String knowledge = docs.stream()
                    .map(doc -> doc.getText())
                    .collect(Collectors.joining("\n---\n"));
            log.info("Retrieved {} documents", docs.size());
            return ToolResult.ok(knowledge, "检索到 " + docs.size() + " 条相关资料");
        } catch (Exception e) {
            log.error("KnowledgeRetrievalTool failed", e);
            return ToolResult.fail("知识检索失败：" + e.getMessage());
        }
    }
}
