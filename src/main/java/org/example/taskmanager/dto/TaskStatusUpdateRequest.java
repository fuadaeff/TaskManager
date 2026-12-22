package org.example.taskmanager.dto;

import jakarta.validation.constraints.NotNull;
import org.example.taskmanager.domain.TaskStatus;

public record TaskStatusUpdateRequest (
        @NotNull(message = "Status is required")
        TaskStatus status
){
}
