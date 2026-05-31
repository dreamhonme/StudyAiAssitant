package org.self.studyaiassitant.agent.tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DiagnoseToolTest {

    @Mock
    private ChatModel chatModel;

    @Test
    void testToolMetadata() {
        DiagnoseTool tool = new DiagnoseTool(chatModel);
        assertEquals("diagnose", tool.getName());
        assertTrue(tool.getDescription().contains("诊断"));
    }
}
