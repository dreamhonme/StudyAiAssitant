package org.self.studyaiassitant.agent.core;

import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.PlanStep;
import org.self.studyaiassitant.agent.model.StepRecord;
import org.self.studyaiassitant.agent.tool.AgentTool;
import org.self.studyaiassitant.agent.tool.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 单个教学步内的 ReAct 循环执行器。
 *
 * 每个教学步内，LLM 自主决策：检索知识 → 讲解 → 出题 → 判分 → 推进，
 * 直到本步完成或需要等待用户回答。
 */
public class StepExecutor {

    private static final Logger log = LoggerFactory.getLogger(StepExecutor.class);

    private static final String REACT_PROMPT = """
            你是Java导师"小智"，正在执行一个教学步骤。

            【当前教学步骤】
            主题：%s
            目标：%s
            难度：%s

            【可用工具】
            %s

            【本轮对话历史】
            %s

            【本步执行记录】
            %s

            请根据教学进度决定下一步做什么。严格按照以下JSON格式返回：
            {
              "action": "CALL_TOOL | OUTPUT_TEXT | WAIT_ANSWER | COMPLETE_STEP | FINISH",
              "tool": "工具名（仅CALL_TOOL时需要）",
              "input": "工具输入或题目答案或输出内容",
              "reasoning": "决策理由"
            }

            决策原则：
            - 刚开始 → 先用 knowledge_retrieval 获取资料
            - 有资料后 → OUTPUT_TEXT 进行讲解
            - 讲解完 → 用 quiz_generator 出题验证理解
            - WAIT_ANSWER 表示出题后等待用户回答
            - 用户答对 → 继续下一步或 COMPLETE_STEP
            - 用户答错 → 重新讲解或换角度，再出题
            - COMPLETE_STEP 表示本步教学目标已达成
            """;

    private final Map<String, AgentTool> toolMap;
    private final AgentThinkClient thinkClient;

    public StepExecutor(List<AgentTool> tools, AgentThinkClient thinkClient) {
        this.toolMap = tools.stream().collect(Collectors.toMap(AgentTool::getName, t -> t));
        this.thinkClient = thinkClient;
    }

    /**
     * 在当前教学步上执行 ReAct 循环（一个 turn）。
     * 返回需要展示给用户的内容，或 null 表示本步已完成。
     */
    public String executeTurn(AgentContext context, PlanStep step) {
        String userInput = context.getConversationLog().isEmpty()
                ? "" : context.getConversationLog().get(context.getConversationLog().size() - 1);

        // 如果正在等用户答题，先判分
        if (context.isWaitingForAnswer()) {
            String gradingResult = gradeAnswer(userInput, context);
            context.setPhase("EXECUTING");
            context.setPendingQuestion(null);
            context.setPendingCorrectAnswer(null);
            context.addRecord(new StepRecord("OBSERVE", "user_answer", userInput, gradingResult));

            if (gradingResult.contains("正确") || gradingResult.contains("得分.*100")) {
                context.logMessage("[系统] 用户答对了本题");
            } else {
                context.logMessage("[系统] 用户答错了，需要重新讲解");
            }
        }

        // 最多允许多次内部 ReAct（防止死循环）
        for (int i = 0; i < 10; i++) {
            AgentDecision decision = think(context, step);
            context.addRecord(new StepRecord("THINK", null, null, decision.getReasoning()));

            switch (decision.getActionType()) {
                case CALL_TOOL:
                    handleCallTool(decision, context);
                    continue;

                case OUTPUT_TEXT:
                    context.logMessage("[导师] " + decision.getOutputText());
                    return decision.getOutputText();

                case WAIT_ANSWER:
                    context.setPhase("WAITING_ANSWER");
                    context.setPendingQuestion(decision.getOutputText());
                    context.setPendingCorrectAnswer(decision.getToolInput());
                    context.logMessage("[出题] " + decision.getOutputText());
                    return decision.getOutputText();

                case COMPLETE_STEP:
                    step.setStatus("COMPLETED");
                    context.addRecord(new StepRecord("ACT", "system", "", "步骤" + step.getStepIndex() + "完成"));
                    return null;

                case FINISH:
                    return null;
            }
        }

        // 安全阀：超过10次内部循环，强制完成
        log.warn("Step {} exceeded max internal ReAct cycles, forcing complete", step.getStepIndex());
        step.setStatus("COMPLETED");
        return null;
    }

    //让AI思考是否调用工具
    private AgentDecision think(AgentContext context, PlanStep step) {
        String toolDescriptions = toolMap.values().stream()
                .map(t -> "- " + t.getName() + ": " + t.getDescription())
                .collect(Collectors.joining("\n"));

        String history = context.getRecentHistoryForAI();

        String recordSummary = context.getWeightedHistorySummary();

        String prompt = REACT_PROMPT.formatted(
                step.getTopic(), step.getGoal(), step.getDifficulty(),
                toolDescriptions, history, recordSummary
        );

        String response = thinkClient.think(prompt);
        return parseDecision(response);
    }
    //把 AI 返回的文本（JSON 格式）解析成代码能理解的结构。
    private AgentDecision parseDecision(String llmResponse) {
        AgentDecision decision = new AgentDecision();

        try {
            String json = extractJson(llmResponse);
            if (json.contains("\"CALL_TOOL\"")) {
                decision.setActionType(AgentDecision.ActionType.CALL_TOOL);
            } else if (json.contains("\"OUTPUT_TEXT\"")) {
                decision.setActionType(AgentDecision.ActionType.OUTPUT_TEXT);
            } else if (json.contains("\"WAIT_ANSWER\"")) {
                decision.setActionType(AgentDecision.ActionType.WAIT_ANSWER);
            } else if (json.contains("\"COMPLETE_STEP\"")) {
                decision.setActionType(AgentDecision.ActionType.COMPLETE_STEP);
            } else if (json.contains("\"FINISH\"")) {
                decision.setActionType(AgentDecision.ActionType.FINISH);
            } else {
                decision.setActionType(AgentDecision.ActionType.OUTPUT_TEXT);
            }

            // extract tool name
            String tool = extractField(json, "tool");
            decision.setToolName(tool);

            // extract input/output text
            String input = extractField(json, "input");
            if (decision.getActionType() == AgentDecision.ActionType.WAIT_ANSWER) {
                decision.setOutputText(input);
                decision.setToolInput(extractField(json, "answer")); // correct answer
            } else {
                decision.setToolInput(input);
                decision.setOutputText(input);
            }

            String reasoning = extractField(json, "reasoning");
            decision.setReasoning(reasoning);

        } catch (Exception e) {
            log.warn("Failed to parse LLM decision, falling back to OUTPUT_TEXT. Response: {}", llmResponse);
            decision.setActionType(AgentDecision.ActionType.OUTPUT_TEXT);
            decision.setOutputText(llmResponse);
        }

        return decision;
    }
    // 调用工具
    private void handleCallTool(AgentDecision decision, AgentContext context) {
        //这个时候已经返回的是实例了
        AgentTool tool = toolMap.get(decision.getToolName());
        if (tool == null) {
            log.warn("Unknown tool: {}", decision.getToolName());
            context.addRecord(new StepRecord("ACT", decision.getToolName(), decision.getToolInput(), "未知工具"));
            return;
        }

        log.info("Executing tool: {} with input: {}", decision.getToolName(), decision.getToolInput());
        ToolResult result = tool.execute(decision.getToolInput());
        context.addRecord(new StepRecord("ACT", decision.getToolName(), decision.getToolInput(), result.getOutput()));

        if (result.isSuccess()) {
            context.logMessage("[系统] 使用" + decision.getToolName() + "工具：" + result.getSummary());
        } else {
            context.logMessage("[系统] 工具执行失败：" + result.getOutput());
        }
    }

    private String gradeAnswer(String answer, AgentContext context) {
        String gradingPrompt = """
                用户答案：%s
                题目：%s
                标准答案：%s

                请严格判分，输出格式：
                得分：xx/100
                解析：xxx
                是否正确：是/否
                """.formatted(answer, context.getPendingQuestion(), context.getPendingCorrectAnswer());

        return thinkClient.think(gradingPrompt);
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return "{}";
    }

    private String extractField(String json, String field) {
        String key = "\"" + field + "\"";
        int idx = json.indexOf(key);
        if (idx < 0) return "";

        int valueStart = json.indexOf('"', idx + key.length() + 1);
        if (valueStart < 0) return "";

        // check if value is a quoted string
        if (json.charAt(valueStart) == '"') {
            valueStart++;
            int valueEnd = json.indexOf('"', valueStart);
            return valueEnd > valueStart ? json.substring(valueStart, valueEnd) : "";
        }

        // unquoted value (number, etc.)
        int valueEnd = json.indexOf(',', valueStart);
        if (valueEnd < 0) valueEnd = json.indexOf('}', valueStart);
        return valueEnd > valueStart ? json.substring(valueStart, valueEnd).trim() : "";
    }
}
