package org.self.studyaiassitant.agent.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AgentDecisionTest {

    @Test
    void testCallToolDecision() {
        AgentDecision decision = new AgentDecision();
        decision.setActionType(AgentDecision.ActionType.CALL_TOOL);
        decision.setToolName("knowledge_retrieval");
        decision.setToolInput("RAG查询增强");
        decision.setReasoning("需要检索知识库");

        assertEquals(AgentDecision.ActionType.CALL_TOOL, decision.getActionType());
        assertEquals("knowledge_retrieval", decision.getToolName());
        assertEquals("RAG查询增强", decision.getToolInput());
        assertEquals("需要检索知识库", decision.getReasoning());
    }

    @Test
    void testWaitAnswerDecision() {
        AgentDecision decision = new AgentDecision();
        decision.setActionType(AgentDecision.ActionType.WAIT_ANSWER);
        decision.setOutputText("RAG的核心组件？");
        decision.setToolInput("C");

        assertEquals(AgentDecision.ActionType.WAIT_ANSWER, decision.getActionType());
        assertEquals("RAG的核心组件？", decision.getOutputText());
        assertEquals("C", decision.getToolInput());
    }

    @Test
    void testAllActionTypes() {
        for (AgentDecision.ActionType type : AgentDecision.ActionType.values()) {
            AgentDecision d = new AgentDecision();
            d.setActionType(type);
            assertEquals(type, d.getActionType());
        }
    }
}
