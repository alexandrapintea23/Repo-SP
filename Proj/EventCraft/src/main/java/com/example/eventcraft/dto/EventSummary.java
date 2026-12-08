package com.example.eventcraft.dto;

import java.math.BigDecimal;
import java.util.List;

public record EventSummary(BigDecimal totalCost, long totalMinutes, int categoryCount, int activityCount,
                           int taskCount, int completedTasks, int pendingTasks, BigDecimal completionPercentage,
                           List<CategoryCost> categoryCosts) {
    public record CategoryCost(Long categoryId, String name, BigDecimal cost) {
    }
}
