package org.example.taskmanager.dto;

import org.example.taskmanager.domain.TaskPriority;
import org.example.taskmanager.domain.TaskStatus;

import java.time.LocalDate;

public record TaskFilter(
        TaskStatus status,
        TaskPriority priority,
        String search,
        LocalDate dueBefore
) {
    public static TaskFilter empty() {
        return new TaskFilter(null,null,null,null);
    }
}
