package org.self.studyaiassitant.agent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.self.studyaiassitant.agent.core.AgentEngine;
import org.self.studyaiassitant.agent.memory.LearningProgressStore;
import org.self.studyaiassitant.agent.model.AgentContext;
import org.self.studyaiassitant.agent.model.LearningProfile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgentStudyServiceTest {

    @Mock
    private AgentEngine agentEngine;
    @Mock
    private LearningProgressStore progressStore;

    private AgentStudyService service;

    @BeforeEach
    void setUp() {
        service = new AgentStudyService(agentEngine, progressStore);
    }

    @Test
    void testNewUserCreatesProfile() {
        when(progressStore.loadContext(anyString(), anyString())).thenReturn(null);
        when(progressStore.load(anyString())).thenReturn(null);
        when(agentEngine.processTurn(anyString(), any(AgentContext.class)))
                .thenReturn("📋 学习计划...");

        String response = service.chatWithAgent("我想学RAG", "chat1", "user1");

        assertTrue(response.contains("学习计划"));
        verify(progressStore).saveContext(any(AgentContext.class));
    }

    @Test
    void testReturningUserLoadsExistingContext() {
        AgentContext existing = new AgentContext();
        existing.setUserId("user1");
        existing.setChatId("chat1");
        existing.setPhase("EXECUTING");
        existing.setProfile(new LearningProfile());

        when(progressStore.loadContext("user1", "chat1")).thenReturn(existing);
        when(agentEngine.processTurn(anyString(), any(AgentContext.class)))
                .thenReturn("开始教学...");

        String response = service.chatWithAgent("A", "chat1", "user1");

        assertEquals("开始教学...", response);
    }

    @Test
    void testEngineErrorReturnsGracefulMessage() {
        when(progressStore.loadContext(anyString(), anyString())).thenReturn(null);
        when(progressStore.load(anyString())).thenReturn(null);
        when(agentEngine.processTurn(anyString(), any(AgentContext.class)))
                .thenThrow(new RuntimeException("API调用失败"));

        String response = service.chatWithAgent("你好", "chat1", "user1");

        assertTrue(response.contains("抱歉"));
        assertTrue(response.contains("API调用失败"));
    }

    @Test
    void testCompletedPhaseNotPersisted() {
        AgentContext completed = new AgentContext();
        completed.setUserId("user1");
        completed.setChatId("chat1");
        completed.setPhase("COMPLETED");
        completed.setProfile(new LearningProfile());

        when(progressStore.loadContext("user1", "chat1")).thenReturn(completed);
        when(agentEngine.processTurn(anyString(), any(AgentContext.class)))
                .thenReturn("已全部完成");

        service.chatWithAgent("ok", "chat1", "user1");

        verify(progressStore, never()).saveContext(any());
    }
}
