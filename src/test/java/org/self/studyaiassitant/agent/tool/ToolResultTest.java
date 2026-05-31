package org.self.studyaiassitant.agent.tool;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ToolResultTest {

    @Test
    void testOkResult() {
        ToolResult result = ToolResult.ok("检索到3条资料", "检索成功");

        assertTrue(result.isSuccess());
        assertEquals("检索到3条资料", result.getOutput());
        assertEquals("检索成功", result.getSummary());
    }

    @Test
    void testFailResult() {
        ToolResult result = ToolResult.fail("API调用超时");

        assertFalse(result.isSuccess());
        assertEquals("API调用超时", result.getOutput());
        assertEquals("API调用超时", result.getSummary());
    }

    @Test
    void testDefaultConstructor() {
        ToolResult result = new ToolResult();
        result.setSuccess(true);
        result.setOutput("输出");
        result.setSummary("摘要");

        assertTrue(result.isSuccess());
        assertEquals("输出", result.getOutput());
        assertEquals("摘要", result.getSummary());
    }
}
