package org.example.taskmanager.mapper;

import org.example.taskmanager.domain.Task;
import org.example.taskmanager.dto.TaskCreateRequest;
import org.example.taskmanager.dto.TaskResponse;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class TaskMapper {
    public final Clock clock;

    public TaskMapper(Clock clock) {
        this.clock = clock;
    }

    public Task toEntity(TaskCreateRequest request) {
        return Task.builder()
                .title(request.title().trim())
                .description(request.description())
                .priority(request.priority())
                .dueDate(request.dueDate())
                .build();
    }

    public TaskResponse toResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDueDate(),
                isOverdue(task),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                task.getVersion()
        );
    }

    private boolean isOverdue(Task task) {
        return task.getDueDate() != null
                && !task.getStatus().isFinal()
                && task.getDueDate().isBefore(LocalDate.now(clock));
    }
}
