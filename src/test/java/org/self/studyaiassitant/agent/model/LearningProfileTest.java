package org.self.studyaiassitant.agent.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LearningProfileTest {

    @Test
    void testNewProfileDefaults() {
        LearningProfile profile = new LearningProfile();
        assertEquals(LearningProfile.Level.UNKNOWN, profile.getLevel());
        assertTrue(profile.getKnowledgeMap().isEmpty());
        assertEquals(0, profile.getTotalQuizzes());
    }

    @Test
    void testRecordQuiz() {
        LearningProfile profile = new LearningProfile();
        profile.setUserId("user1");

        profile.recordQuiz(true, 100.0);
        assertEquals(1, profile.getTotalQuizzes());
        assertEquals(1, profile.getTotalQuestions());
        assertEquals(1, profile.getCorrectCount());
        assertEquals(100.0, profile.getAverageScore(), 0.01);

        profile.recordQuiz(false, 0.0);
        assertEquals(2, profile.getTotalQuizzes());
        assertEquals(2, profile.getTotalQuestions());
        assertEquals(1, profile.getCorrectCount());
        assertEquals(50.0, profile.getAverageScore(), 0.01);
    }

    @Test
    void testUpdateKnowledge() {
        LearningProfile profile = new LearningProfile();
        profile.updateKnowledge("RAG", LearningProfile.MasteryLevel.LEARNING);
        assertEquals(LearningProfile.MasteryLevel.LEARNING,
                profile.getKnowledgeMap().get("RAG"));

        profile.updateKnowledge("RAG", LearningProfile.MasteryLevel.PROFICIENT);
        assertEquals(LearningProfile.MasteryLevel.PROFICIENT,
                profile.getKnowledgeMap().get("RAG"));
    }

    @Test
    void testUserId() {
        LearningProfile profile = new LearningProfile();
        profile.setUserId("test123");
        assertEquals("test123", profile.getUserId());
    }
}
