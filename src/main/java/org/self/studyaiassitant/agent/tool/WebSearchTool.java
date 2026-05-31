package org.self.studyaiassitant.agent.tool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 网络搜索工具 — 用于 RAG 知识库内容不足时补充资料。
 *
 * 当前为基础骨架实现，直接返回提示信息。
 * 后续接入方式（任选其一）：
 *   1. 接入搜索 API（如 SerpAPI、Bing Search API）
 *   2. 使用 DashScope 的 web-search 插件能力
 */
@Component
public class WebSearchTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(WebSearchTool.class);

    @Override
    public String getName() { return "web_search"; }

    @Override
    public String getDescription() {
        return "搜索网络资料补充知识库中不足的内容，输入为搜索关键词";
    }

    @Override
    public ToolResult execute(String input) {
        log.warn("WebSearchTool called but not yet implemented. Search query: {}", input);
        return ToolResult.ok(
                "【提示】网络搜索功能正在接入中，当前暂不可用。建议使用 knowledge_retrieval 工具从知识库检索。",
                "网络搜索暂不可用"
        );
    }
}
