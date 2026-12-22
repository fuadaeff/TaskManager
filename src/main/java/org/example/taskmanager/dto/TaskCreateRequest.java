package org.example.taskmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.example.taskmanager.domain.TaskPriority;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskCreateRequest(
        @Schema(example = "Prepare internship CV")
        @NotBlank(message = "Title is required")
        @Size(max = 100, message = "Title must be at most 100 characters")
        String title,

        @Schema(example = "Add Task Manager API to the projects section")
        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @Schema(example = "HIGH", description = "Defaults to MEDIUM")
        TaskPriority priority,

        @Schema(example = "2030-01-15")
        @FutureOrPresent(message = "Due date cannot be in the past")
        LocalDate dueDate
) {
}
