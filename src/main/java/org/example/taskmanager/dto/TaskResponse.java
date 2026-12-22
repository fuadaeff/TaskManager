package org.example.taskmanager.dto;

import org.example.taskmanager.domain.TaskPriority;
import org.example.taskmanager.domain.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;

public record TaskResponse(
    Long id,
    String title,
    String desctription,
    TaskStatus status,
    TaskPriority priority,
    LocalDate dueDate,
    boolean overdue,
    Instant createdAt,
    Instant updatedAt
) {}
