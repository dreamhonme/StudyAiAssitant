package org.self.studyaiassitant.agent.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.self.studyaiassitant.agent.model.PlanStep;
import org.self.studyaiassitant.agent.tool.AgentTool;
import org.self.studyaiassitant.agent.tool.ToolResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StepExecutorTest {

    @Mock
    private AgentTool mockTool;
    @Mock
    private AgentThinkClient thinkClient;

    private StepExecutor executor;
    private AgentContext context;
    private PlanStep step;

    @BeforeEach
    void setUp() {
        when(mockTool.getName()).thenReturn("knowledge_retrieval");
        when(mockTool.getDescription()).thenReturn("检索知识库");

        executor = new StepExecutor(List.of(mockTool), thinkClient);
        context = createContext();
        step = createStep();
    }

    @Test
    void testOutputTextDecision() {
        when(thinkClient.think(anyString())).thenReturn("""
                {
                  "action": "OUTPUT_TEXT",
                  "input": "RAG是检索增强生成的缩写...",
                  "reasoning": "需要先讲解基础概念"
                }
                """);

        String result = executor.executeTurn(context, step);

        assertEquals("RAG是检索增强生成的缩写...", result);
        assertEquals(1, context.getHistory().size());
        assertEquals("PENDING", step.getStatus());
    }

    @Test
    void testWaitAnswerDecision() {
        when(thinkClient.think(anyString())).thenReturn("""
                {
                  "action": "WAIT_ANSWER",
                  "input": "RAG的核心组件有哪些？\\nA.检索器 B.生成器 C.两者都是",
                  "answer": "C",
                  "reasoning": "讲解完需要出题验证"
                }
                """);

        String result = executor.executeTurn(context, step);

        assertTrue(result.contains("RAG的核心组件"));
        assertTrue(context.isWaitingForAnswer());
        assertNotNull(context.getPendingQuestion());
        assertNotNull(context.getPendingCorrectAnswer());
    }

    @Test
    void testCompleteStepDecision() {
        context.setPhase("EXECUTING");
        when(thinkClient.think(anyString())).thenReturn("""
                {
                  "action": "COMPLETE_STEP",
                  "input": "",
                  "reasoning": "本步教学目标已达成"
                }
                """);

        String result = executor.executeTurn(context, step);

        assertNull(result);
        assertEquals("COMPLETED", step.getStatus());
    }

    @Test
    void testFinishDecision() {
        context.setPhase("EXECUTING");
        when(thinkClient.think(anyString())).thenReturn("""
                {
                  "action": "FINISH",
                  "input": "",
                  "reasoning": "所有步骤完成"
                }
                """);

        String result = executor.executeTurn(context, step);

        assertNull(result);
    }

    @Test
    void testCallToolAndContinue() {
        when(thinkClient.think(anyString()))
                .thenReturn("""
                        {
                          "action": "CALL_TOOL",
                          "tool": "knowledge_retrieval",
                          "input": "RAG查询增强",
                          "reasoning": "先检索知识库"
                        }
                        """)
                .thenReturn("""
                        {
                          "action": "OUTPUT_TEXT",
                          "input": "根据检索到的资料...",
                          "reasoning": "基于检索结果进行讲解"
                        }
                        """);

        when(mockTool.execute(anyString())).thenReturn(ToolResult.ok("RAG资料内容...", "检索成功"));

        String result = executor.executeTurn(context, step);

        assertEquals("根据检索到的资料...", result);
        assertEquals(3, context.getHistory().size()); // THINK + ACT + THINK
    }

    @Test
    void testHandleUserAnswerCorrect() {
        context.setPhase("WAITING_ANSWER");
        context.setPendingQuestion("RAG的核心组件？");
        context.setPendingCorrectAnswer("C");
        context.getConversationLog().add("[出题] RAG的核心组件？");

        when(thinkClient.think(anyString())).thenReturn("""
                {
                  "action": "OUTPUT_TEXT",
                  "input": "回答正确！RAG的核心组件包括检索器和生成器。",
                  "reasoning": "用户答对，给予肯定"
                }
                """);

        String result = executor.executeTurn(context, step);

        assertNotNull(result);
        assertFalse(context.isWaitingForAnswer());
    }

    private AgentContext createContext() {
        AgentContext ctx = new AgentContext();
        ctx.setUserId("test");
        ctx.setChatId("chat1");
        ctx.setPhase("EXECUTING");
        ctx.setProfile(new LearningProfile());
        return ctx;
    }

    private PlanStep createStep() {
        PlanStep s = new PlanStep();
        s.setStepIndex(1);
        s.setTopic("RAG基础概念");
        s.setGoal("理解RAG基本原理");
        s.setDifficulty("BEGINNER");
        return s;
    }
}
