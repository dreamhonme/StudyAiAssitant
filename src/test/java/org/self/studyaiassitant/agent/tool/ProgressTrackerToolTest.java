package org.self.studyaiassitant.agent.tool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.LearningProfile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressTrackerToolTest {

    @Mock
    private LearningProgressStore progressStore;

    private ProgressTrackerTool tool;

    @BeforeEach
    void setUp() {
        tool = new ProgressTrackerTool(progressStore);
    }

    @Test
    void testToolMetadata() {
        assertEquals("progress_tracker", tool.getName());
        assertTrue(tool.getDescription().contains("学习进度"));
    }

    @Test
    void testQueryNewUser() {
        when(progressStore.load(anyString())).thenReturn(null);

        ToolResult result = tool.execute("QUERY user123");

        assertTrue(result.isSuccess());
        assertEquals("新用户", result.getSummary());
    }

    @Test
    void testQueryExistingUser() {
        LearningProfile profile = new LearningProfile();
        profile.setUserId("user123");
        profile.setLevel(LearningProfile.Level.INTERMEDIATE);
        profile.recordQuiz(true, 80.0);
        profile.recordQuiz(true, 100.0);
        profile.updateKnowledge("RAG", LearningProfile.MasteryLevel.LEARNING);

        when(progressStore.load("user123")).thenReturn(profile);

        ToolResult result = tool.execute("QUERY user123");

        assertTrue(result.isSuccess());
        assertTrue(result.getOutput().contains("INTERMEDIATE"));
    }

    @Test
    void testUpdateKnowledge() {
        LearningProfile profile = new LearningProfile();
        profile.setUserId("user123");
        when(progressStore.load("user123")).thenReturn(profile);

        ToolResult result = tool.execute("UPDATE user123|RAG|PROFICIENT");

        assertTrue(result.isSuccess());
        assertEquals("更新完成", result.getSummary());
        verify(progressStore).save(profile);
        assertEquals(LearningProfile.MasteryLevel.PROFICIENT, profile.getKnowledgeMap().get("RAG"));
    }

    @Test
    void testDefaultQueryReturnsHelp() {
        ToolResult result = tool.execute("");

        assertTrue(result.isSuccess());
        assertTrue(result.getOutput().contains("QUERY"));
        assertTrue(result.getOutput().contains("UPDATE"));
    }
}
