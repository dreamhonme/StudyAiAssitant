package org.self.studyaiassitant.agent.model;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LearningPlanTest {

    @Test
    void testEmptyPlan() {
        LearningPlan plan = new LearningPlan();
        assertNull(plan.currentStep());
        assertTrue(plan.allCompleted());
    }

    @Test
    void testCurrentStep() {
        LearningPlan plan = new LearningPlan();
        PlanStep step1 = new PlanStep();
        step1.setStepIndex(0);
        step1.setTopic("RAG基础");
        step1.setStatus("IN_PROGRESS");

        PlanStep step2 = new PlanStep();
        step2.setStepIndex(1);
        step2.setTopic("查询重写");
        step2.setStatus("PENDING");

        plan.setSteps(List.of(step1, step2));
        assertNotNull(plan.currentStep());
        assertEquals("RAG基础", plan.currentStep().getTopic());
    }

    @Test
    void testAllCompleted() {
        LearningPlan plan = new LearningPlan();
        PlanStep step1 = new PlanStep();
        step1.setStatus("COMPLETED");
        PlanStep step2 = new PlanStep();
        step2.setStatus("COMPLETED");
        plan.setSteps(List.of(step1, step2));

        assertTrue(plan.allCompleted());
    }

    @Test
    void testNotAllCompleted() {
        LearningPlan plan = new LearningPlan();
        PlanStep step1 = new PlanStep();
        step1.setStatus("COMPLETED");
        PlanStep step2 = new PlanStep();
        step2.setStatus("IN_PROGRESS");
        plan.setSteps(List.of(step1, step2));

        assertFalse(plan.allCompleted());
    }
}
