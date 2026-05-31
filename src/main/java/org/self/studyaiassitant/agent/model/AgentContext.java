package org.self.studyaiassitant.agent.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class AgentContext {

    private static final int MAX_CONVERSATION_LOG_SIZE = 50;
    private static final double DECAY_HALF_LIFE_HOURS = 24.0;
    private static final double MIN_WEIGHT_THRESHOLD = 0.1;

    private String userId;
    private String chatId;
    private LearningProfile profile;
    private LearningPlan plan;
    private int currentStepIndex = -1;
    private String phase = "NEW";
    private String diagnosticTopic;
    private java.util.List<String> diagnosticQuestions = new java.util.ArrayList<>();
    private java.util.List<String> diagnosticAnswers = new java.util.ArrayList<>();
    private String pendingQuestion;
    private String pendingCorrectAnswer;
    private int internalReActCount;

    private List<StepRecord> history = new ArrayList<>();
    private List<String> conversationLog = new ArrayList<>();
    private String conversationSummary = "";

    public boolean isWaitingForAnswer() {
        return "WAITING_ANSWER".equals(phase);
    }

    public boolean isDiagnosticComplete() {
        return !diagnosticQuestions.isEmpty() && !diagnosticAnswers.isEmpty();
    }

    public void addRecord(StepRecord record) {
        history.add(record);
    }

    public void logMessage(String msg) {
        conversationLog.add(msg);
        if (conversationLog.size() > MAX_CONVERSATION_LOG_SIZE) {
            trimConversationLog();
        }
    }

    private void trimConversationLog() {
        int keepRecent = MAX_CONVERSATION_LOG_SIZE * 3 / 4;
        int summarizeCount = conversationLog.size() - keepRecent;

        StringBuilder summaryBuilder = new StringBuilder();
        summaryBuilder.append(conversationSummary).append("\n");

        List<String> toSummarize = conversationLog.subList(0, summarizeCount);
        for (String msg : toSummarize) {
            if (msg.startsWith("[导师]") || msg.startsWith("[系统]")) {
                summaryBuilder.append(msg).append("\n");
            }
        }

        conversationSummary = summaryBuilder.toString().trim();
        if (conversationSummary.length() > 500) {
            conversationSummary = conversationSummary.substring(conversationSummary.length() - 500);
        }

        List<String> recent = new ArrayList<>(conversationLog.subList(summarizeCount, conversationLog.size()));
        conversationLog.clear();
        conversationLog.addAll(recent);
    }

    public String getRecentHistoryForAI() {
        StringBuilder sb = new StringBuilder();
        if (!conversationSummary.isEmpty()) {
            sb.append("[早期对话摘要]\n").append(conversationSummary).append("\n\n");
        }
        int recentCount = Math.min(20, conversationLog.size());
        for (int i = conversationLog.size() - recentCount; i < conversationLog.size(); i++) {
            sb.append(conversationLog.get(i)).append("\n");
        }
        return sb.toString();
    }

    public double getDecayWeight(LocalDateTime recordTime) {
        LocalDateTime now = LocalDateTime.now();
        double hoursPassed = ChronoUnit.MINUTES.between(recordTime, now) / 60.0;
        double weight = Math.pow(0.5, hoursPassed / DECAY_HALF_LIFE_HOURS);
        return weight;
    }

    public String getWeightedHistorySummary() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours((long)(DECAY_HALF_LIFE_HOURS * 3));
        return history.stream()
                .filter(r -> r.getTimestamp() != null && r.getTimestamp().isAfter(cutoff))
                .map(r -> {
                    double weight = getDecayWeight(r.getTimestamp());
                    return String.format("[%s] %s (权重:%.2f): %s",
                            r.getTimestamp().toLocalDate().toString(),
                            r.getPhase(),
                            weight,
                            truncate(r.getOutput(), 100));
                })
                .collect(Collectors.joining("\n"));
    }

    public List<StepRecord> getRecentHistoryRecords(int maxRecords) {
        return history.stream()
                .filter(r -> r.getTimestamp() != null)
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .limit(maxRecords)
                .collect(Collectors.toList());
    }

    private String truncate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) return text;
        return text.substring(0, maxLen) + "...";
    }

    public int getConversationLogSize() {
        return conversationLog.size();
    }
}
