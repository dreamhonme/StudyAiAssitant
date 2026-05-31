package org.self.studyaiassitant.agent.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
public class LearningProfile {

    // 掌握程度
    public enum MasteryLevel {
        UNTOUCHED, LEARNING, BASIC, PROFICIENT, MASTERED
    }

    // 学习等级
    public enum Level {
        UNKNOWN, BEGINNER, INTERMEDIATE, ADVANCED
    }

    private String userId;
    private Level level = Level.UNKNOWN;
    private Map<String, MasteryLevel> knowledgeMap = new ConcurrentHashMap<>();
    private int totalQuizzes = 0;
    private double averageScore = 0.0;
    private int correctCount = 0;
    private int totalQuestions = 0;
    private LocalDateTime lastStudyTime;

    public void recordQuiz(boolean correct, double score) {
        totalQuizzes++;
        totalQuestions++;
        if (correct) correctCount++;
        averageScore = ((averageScore * (totalQuestions - 1)) + score) / totalQuestions;
        lastStudyTime = LocalDateTime.now();
    }

    public void updateKnowledge(String topic, MasteryLevel level) {
        knowledgeMap.put(topic, level);
    }
}
