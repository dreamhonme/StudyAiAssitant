package org.self.studyaiassitant.agent.core;

import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningPlan;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.self.studyaiassitant.agent.model.PlanStep;
import org.self.studyaiassitant.agent.tool.AgentTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Agent 核心引擎，编排 Plan → Execute(ReAct逐Step) → Reflect 三层流程。
 *
 * 每次调用 processTurn() 处理一个用户消息轮次，返回需要展示给用户的内容。
 */
@Component
public class AgentEngine {

    private static final Logger log = LoggerFactory.getLogger(AgentEngine.class);

    private static final String PLAN_PROMPT = """
            你是一位Java学习规划专家。根据用户水平和需求，制定学习计划。

            用户当前水平：%s
            用户需求：%s
            诊断结果：%s

            请生成学习计划，严格按JSON格式返回：
            {
              "summary": "计划概述（一句话）",
              "steps": [
                {
                  "topic": "第一步主题",
                  "goal": "学习目标",
                  "difficulty": "BEGINNER/INTERMEDIATE/ADVANCED"
                }
              ]
            }

            要求：
            - 每次 2-4 个步骤，由浅入深
            - 难度与用户水平匹配
            - 步骤之间有递进关系
            """;

    private static final String DIAGNOSE_QUESTION_PROMPT = """
            你是一位Java教学诊断专家。用户想学习以下内容：
            【主题】%s

            请生成2-3道技术诊断题来考察用户的真实水平。
            必须是能判断对错的技术问题（概念题或代码分析题），由浅入深。
            每个问题请用单个问句，不要编号，每行一个。

            示例：
            Class.forName()和ClassLoader.loadClass()的区别是什么？
            如何获取一个类中所有被@Deprecated注解标记的方法？
            """;

    private static final String DIAGNOSE_ANALYZE_PROMPT = """
            你是一位Java教学诊断专家。根据以下信息判断用户的Java水平。

            【学习主题】%s
            【诊断问题】%s
            【用户回答】%s

            请严格按JSON格式返回诊断结果：
            {"level": "BEGINNER", "reason": "判断理由"}

            判分标准——按用户答案的正确性和深度定级：
            - BEGINNER：答案错误、偏离主题、或"不知道/不了解"
            - INTERMEDIATE：答案基本正确，但不够深入或缺少关键细节
            - ADVANCED：答案准确完整，理解底层原理
            """;

    private static final String REFLECT_PROMPT = """
            请总结本次学习会话的成果。

            【学习计划】%s
            【执行记录】%s

            请按以下格式输出总结：
            1. 本次学习内容
            2. 正确率
            3. 薄弱点
            4. 下一步建议
            """;

    private final List<AgentTool> tools;
    private final AgentThinkClient thinkClient;
    private final LearningProgressStore progressStore;

    public AgentEngine(List<AgentTool> tools, AgentThinkClient thinkClient,
                       LearningProgressStore progressStore) {
        this.tools = tools;
        this.thinkClient = thinkClient;
        this.progressStore = progressStore;
    }

    /**
     * 处理一次用户输入，驱动 Plan → Execute → Reflect 流程。
     *
     * @return 展示给用户的文本
     */
    public String processTurn(String userMessage, AgentContext context) {
        // ──────────────────────────────────────────
        // Phase 1: Plan — 首次进入，诊断并生成计划
        // ──────────────────────────────────────────
        if ("NEW".equals(context.getPhase())) {
            context.setPhase("DIAGNOSING");
            context.setDiagnosticTopic(userMessage);
            return startDiagnosis(context, userMessage);
        }

        if ("DIAGNOSING".equals(context.getPhase())) {
            return continueDiagnosis(context, userMessage);
        }

        // 计划已确认
        if ("PLAN_REVIEW".equals(context.getPhase())) {
            context.setPhase("EXECUTING");
            context.setCurrentStepIndex(0);
            context.logMessage("[系统] 开始执行学习计划");
        }

        // ──────────────────────────────────────────
        // Phase 2: Execute — 逐 Step 执行 ReAct
        // ──────────────────────────────────────────
        if ("EXECUTING".equals(context.getPhase()) || "WAITING_ANSWER".equals(context.getPhase())) {
            context.logMessage("[用户] " + userMessage);

            PlanStep current = getCurrentStep(context);
            if (current == null) {
                // 所有步骤已完成 → 进入 Reflect
                return doReflect(context);
            }

            StepExecutor executor = new StepExecutor(tools, thinkClient);
            String result = executor.executeTurn(context, current);

            if (result == null) {
                // 本步完成，推进到下一步
                context.setCurrentStepIndex(context.getCurrentStepIndex() + 1);
                PlanStep next = getCurrentStep(context);
                if (next == null) {
                    return doReflect(context);
                }
                next.setStatus("IN_PROGRESS");
                return "✅ 已完成「" + current.getTopic() + "」，进入下一步：「" + next.getTopic() + "」";
            }

            // 保存上下文（支持断点续传）
            progressStore.saveContext(context);
            return result;
        }

        // ──────────────────────────────────────────
        // Phase 3: Reflect — 已完成
        // ──────────────────────────────────────────
        if ("COMPLETED".equals(context.getPhase())) {
            return "你已经完成了当前学习计划！输入新的学习内容可以开始新的学习。";
        }

        return "当前状态异常，请重新开始。";
    }
    
    // 生成诊断问题
    private String startDiagnosis(AgentContext context, String userMessage) {
        log.info("=== 诊断阶段：生成诊断问题 ===");
        String prompt = DIAGNOSE_QUESTION_PROMPT.formatted(userMessage);
        String questions = thinkClient.think(prompt);
        context.logMessage("[诊断问题] " + questions);

        // 分行存储问题
        for (String line : questions.split("\n")) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("{") && !line.startsWith("}")) {
                // 去掉行首的编号
                line = line.replaceAll("^\\d+[.、\\s]+", "");
                if (line.length() > 4) {
                    context.getDiagnosticQuestions().add(line);
                }
            }
        }

        // 如果没有成功解析出问题，用默认问题
        if (context.getDiagnosticQuestions().isEmpty()) {
            context.getDiagnosticQuestions().add("你目前对Java的掌握程度如何？学过哪些知识点？");
            context.getDiagnosticQuestions().add("你理解" + userMessage + "相关的哪些概念？");
        }

        context.setPhase("DIAGNOSING");
        progressStore.saveContext(context);

        StringBuilder sb = new StringBuilder();
        sb.append("🔍 我先了解一下你的基础：\n\n");
        for (int i = 0; i < context.getDiagnosticQuestions().size(); i++) {
            sb.append(i + 1).append(". ").append(context.getDiagnosticQuestions().get(i)).append("\n");
        }
        sb.append("\n请回答上面的问题，我来为你制定合适的学习计划。");
        return sb.toString();
    }

    //不断地通过AI分析等级指定计划
    private String continueDiagnosis(AgentContext context, String userMessage) {
        log.info("=== 诊断阶段：分析用户回答 ===");
        context.getDiagnosticAnswers().add(userMessage);
        context.logMessage("[用户回答] " + userMessage);

        // 分析用户回答 → 定级
        String questions = String.join("\n", context.getDiagnosticQuestions());
        String answers = String.join("\n", context.getDiagnosticAnswers());
        String analyzePrompt = DIAGNOSE_ANALYZE_PROMPT.formatted(
                context.getDiagnosticTopic(), questions, answers);
        String analyzeResult = thinkClient.think(analyzePrompt);//利用AI去定级
        context.logMessage("[诊断结果] " + analyzeResult);

        LearningProfile.Level level = parseLevel(analyzeResult);
        context.getProfile().setLevel(level);
        log.info("诊断定级: {} (reason: {})", level, analyzeResult);

        // 生成学习计划
        String planPrompt = PLAN_PROMPT.formatted(level, context.getDiagnosticTopic(), analyzeResult);
        String planResponse = thinkClient.think(planPrompt);
        context.logMessage("[规划] " + planResponse);

        LearningPlan plan = parsePlan(planResponse);
        plan.getSteps().forEach(s -> log.info("Plan step: {} - {} ({})", s.getStepIndex(), s.getTopic(), s.getDifficulty()));
        context.setPlan(plan);

        context.setPhase("PLAN_REVIEW");
        progressStore.saveContext(context);

        return "📋 **学习计划**\n\n" + plan.getSummary() + "\n\n"
                + formatPlanSteps(plan) + "\n\n回复任意内容开始学习，或告诉我你想调整的地方。";
    }

    //反思学习计划
    private String doReflect(AgentContext context) {
        String recordSummary = context.getRecentHistoryForAI();

        String reflectPrompt = REFLECT_PROMPT.formatted(
                context.getPlan() != null ? context.getPlan().getSummary() : "",
                recordSummary
        );
        String reflection = thinkClient.think(reflectPrompt);

        // 更新 LearningProfile
        LearningProfile profile = context.getProfile();
        profile.setLastStudyTime(java.time.LocalDateTime.now());
        progressStore.save(profile);

        context.setPhase("COMPLETED");
        progressStore.saveContext(context);
        progressStore.deleteContext(context.getUserId(), context.getChatId());

        return "🎯 **学习总结**\n\n" + reflection + "\n\n你可以继续输入新内容开始新的学习。";
    }

    // 解析诊断结果为学习等级
    private LearningProfile.Level parseLevel(String diagnoseResult) {
        if (diagnoseResult.contains("ADVANCED")) return LearningProfile.Level.ADVANCED;
        if (diagnoseResult.contains("INTERMEDIATE")) return LearningProfile.Level.INTERMEDIATE;
        return LearningProfile.Level.BEGINNER;
    }

    private PlanStep getCurrentStep(AgentContext context) {
        LearningPlan plan = context.getPlan();
        if (plan == null || plan.getSteps().isEmpty()) return null;

        int idx = context.getCurrentStepIndex();
        if (idx >= 0 && idx < plan.getSteps().size()) {
            PlanStep step = plan.getSteps().get(idx);
            step.setStatus("IN_PROGRESS");
            return step;
        }
        return null;
    }

    private LearningPlan parsePlan(String llmResponse) {
        LearningPlan plan = new LearningPlan();

        try {
            String json = extractJson(llmResponse);
            plan.setSummary(extractField(json, "summary"));

            // 提取 steps 数组（简化解析，按 topic 字段分段）
            String stepsSection = json.substring(json.indexOf("\"steps\""));
            int arrayStart = stepsSection.indexOf('[');
            int arrayEnd = stepsSection.lastIndexOf(']');
            if (arrayStart >= 0 && arrayEnd > arrayStart) {
                String arrayContent = stepsSection.substring(arrayStart + 1, arrayEnd);
                String[] stepBlocks = arrayContent.split("\\}\\s*,\\s*\\{");
                for (int i = 0; i < stepBlocks.length; i++) {
                    String block = stepBlocks[i].trim();
                    if (!block.startsWith("{")) block = "{" + block;
                    if (!block.endsWith("}")) block = block + "}";

                    PlanStep step = new PlanStep();
                    step.setStepIndex(i);
                    step.setTopic(extractField(block, "topic"));
                    step.setGoal(extractField(block, "goal"));
                    step.setDifficulty(extractField(block, "difficulty"));
                    if (step.getDifficulty().isEmpty()) step.setDifficulty("BEGINNER");
                    plan.getSteps().add(step);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse plan, using fallback. Response: {}", llmResponse);
            PlanStep fallback = new PlanStep();
            fallback.setStepIndex(0);
            fallback.setTopic("学习内容");
            fallback.setGoal("掌握相关知识点");
            fallback.setDifficulty("BEGINNER");
            plan.getSteps().add(fallback);
            plan.setSummary("学习计划");
        }

        return plan;
    }

    private String formatPlanSteps(LearningPlan plan) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < plan.getSteps().size(); i++) {
            PlanStep step = plan.getSteps().get(i);
            sb.append("**Step ").append(i + 1).append("**：").append(step.getTopic())
                    .append("（").append(step.getGoal()).append("）")
                    .append(" [").append(step.getDifficulty()).append("]\n");
        }
        return sb.toString();
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) return text.substring(start, end + 1);
        return "{}";
    }

    private String extractField(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "";

        int valueStart = json.indexOf('"', idx + key.length() + 1);
        if (valueStart < 0) return "";

        valueStart++;
        int valueEnd = json.indexOf('"', valueStart);
        return valueEnd > valueStart ? json.substring(valueStart, valueEnd) : "";
    }
}
