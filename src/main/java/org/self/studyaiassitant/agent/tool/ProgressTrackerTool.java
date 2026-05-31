package org.self.studyaiassitant.agent.tool;

import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ProgressTrackerTool implements AgentTool {

    private static final Logger log = LoggerFactory.getLogger(ProgressTrackerTool.class);
    private final LearningProgressStore progressStore;

    public ProgressTrackerTool(LearningProgressStore progressStore) {
        this.progressStore = progressStore;
    }

    @Override
    public String getName() { return "progress_tracker"; }

    @Override
    public String getDescription() {
        return "记录或查询用户学习进度，输入格式：QUERY userId 或 UPDATE userId|知识点|掌握程度";
    }

    @Override
    public ToolResult execute(String input) {
        try {
            if (input.startsWith("QUERY ")) {
                String userId = input.substring(6).trim();
                LearningProfile profile = progressStore.load(userId);
                if (profile == null) {
                    return ToolResult.ok("暂无学习记录", "新用户");
                }
                return ToolResult.ok(formatProgress(profile), "已查询学习进度");
            } else if (input.startsWith("UPDATE ")) {
                String data = input.substring(7).trim();
                if (data.contains("|")) {
                    String[] parts = data.split("\\|", 3);
                    if (parts.length >= 3) {
                        LearningProfile profile = progressStore.load(parts[0].trim());
                        if (profile != null) {
                            profile.updateKnowledge(parts[1].trim(),
                                    LearningProfile.MasteryLevel.valueOf(parts[2].trim()));
                            progressStore.save(profile);
                        }
                    }
                }
                return ToolResult.ok("学习进度已更新", "更新完成");
            }

            return ToolResult.ok("使用 QUERY userId 查询，或 UPDATE userId|知识点|掌握程度 来更新", "格式说明");
        } catch (Exception e) {
            log.error("ProgressTrackerTool failed", e);
            return ToolResult.fail("进度操作失败：" + e.getMessage());
        }
    }

    private String formatProgress(LearningProfile profile) {
        return String.format("""
                当前水平：%s
                学习次数：%d
                答题数量：%d
                正确率：%.1f%%
                薄弱点：%s
                """,
                profile.getLevel(),
                profile.getTotalQuizzes(),
                profile.getTotalQuestions(),
                profile.getTotalQuestions() > 0
                        ? 100.0 * profile.getCorrectCount() / profile.getTotalQuestions()
                        : 0.0,
                profile.getKnowledgeMap().entrySet().stream()
                        .filter(e -> e.getValue() == LearningProfile.MasteryLevel.UNTOUCHED
                                || e.getValue() == LearningProfile.MasteryLevel.LEARNING)
                        .map(e -> e.getKey() + "(" + e.getValue() + ")")
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("暂无")
        );
    }
}
