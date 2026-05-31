package org.self.studyaiassitant.agent.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningPlan;
import org.self.studyaiassitant.agent.model.LearningProfile;
import org.self.studyaiassitant.agent.model.PlanStep;
import org.self.studyaiassitant.agent.tool.AgentTool;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgentEngineTest {

    @Mock
    private AgentTool diagnoseTool;
    @Mock
    private AgentThinkClient thinkClient;
    @Mock
    private LearningProgressStore progressStore;

    private AgentEngine engine;

    @BeforeEach
    void setUp() {
        engine = new AgentEngine(List.of(diagnoseTool), thinkClient, progressStore);
    }

    @Test
    void testNewPhaseTriggersDiagnosis() {
        when(thinkClient.think(anyString())).thenReturn("ques1\nques2");

        AgentContext context = createContext("NEW");
        String result = engine.processTurn("study", context);

        assertNotNull(result);
        assertEquals("DIAGNOSING", context.getPhase());
        assertFalse(context.getDiagnosticQuestions().isEmpty());
        assertEquals("ques1", context.getDiagnosticQuestions().get(0));
        verify(progressStore).saveContext(context);
    }

    @Test
    void testDiagnosisContinueThenPlan() {
        AgentContext context = createContext("DIAGNOSING");
        context.setDiagnosticTopic("study topic");
        context.getDiagnosticQuestions().add("question1?");

        when(thinkClient.think(anyString()))
                .thenReturn("{\"level\": \"BEGINNER\", \"reason\": \"test\"}")
                .thenReturn("{\"summary\": \"study plan\", \"steps\": [{\"topic\": \"topic1\", \"goal\": \"goal1\", \"difficulty\": \"BEGINNER\"}]}");

        String result = engine.processTurn("my answer", context);

        assertTrue(result.contains("study plan"));
        assertEquals("PLAN_REVIEW", context.getPhase());
        assertEquals(LearningProfile.Level.BEGINNER, context.getProfile().getLevel());
        assertEquals(1, context.getDiagnosticAnswers().size());
        verify(progressStore).saveContext(context);
    }

    @Test
    void testPlanReviewTransitionsToExecuting() {
        AgentContext context = createContext("PLAN_REVIEW");
        context.setPlan(createPlanWithStep());
        context.logMessage("[plan] test");
        context.logMessage("[user] start");

        lenient().when(thinkClient.think(anyString())).thenReturn("{\"action\": \"OUTPUT_TEXT\", \"input\": \"teaching...\", \"reasoning\": \"teach\"}");

        String result = engine.processTurn("start", context);

        assertNotNull(result);
        assertEquals("EXECUTING", context.getPhase());
    }

    @Test
    void testCompletedPhaseReturnsDoneMessage() {
        AgentContext context = createContext("COMPLETED");

        String result = engine.processTurn("hi", context);

        assertNotNull(result);
        assertTrue(result.length() > 0);
    }

    @Test
    void testReflectOnNoStepsLeft() {
        AgentContext context = createContext("EXECUTING");
        context.logMessage("[user] msg");
        context.getProfile().setUserId("test");

        when(thinkClient.think(anyString())).thenReturn("summary of learning");

        String result = engine.processTurn("done", context);

        assertNotNull(result);
        assertEquals("COMPLETED", context.getPhase());
        verify(progressStore).save(any(LearningProfile.class));
    }

    private AgentContext createContext(String phase) {
        AgentContext ctx = new AgentContext();
        ctx.setUserId("test");
        ctx.setChatId("chat1");
        ctx.setPhase(phase);
        ctx.setProfile(new LearningProfile());
        ctx.getProfile().setUserId("test");
        return ctx;
    }

    private LearningPlan createPlanWithStep() {
        LearningPlan plan = new LearningPlan();
        PlanStep step = new PlanStep();
        step.setStepIndex(0);
        step.setTopic("topic");
        step.setGoal("goal");
        step.setDifficulty("BEGINNER");
        plan.setSteps(List.of(step));
        plan.setSummary("plan");
        return plan;
    }
}
