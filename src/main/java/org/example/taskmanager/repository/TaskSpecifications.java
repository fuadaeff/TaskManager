package org.example.taskmanager.repository;

import org.example.taskmanager.domain.Task;
import org.example.taskmanager.domain.TaskPriority;
import org.example.taskmanager.domain.TaskStatus;
import org.example.taskmanager.dto.TaskFilter;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public class TaskSpecifications {
    private TaskSpecifications() {
    }

    public static Specification<Task> fromFilter(TaskFilter filter) {
        return Specification.allOf(
                hasStatus(filter.status()),
                hasPriority(filter.priority()),
                titleContains(filter.search()),
                dueBefore(filter.dueBefore())
        );
    }

    public static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Task> hasPriority(TaskPriority priority) {
        return (root, query, cb) -> priority == null ? null : cb.equal(root.get("priority"), priority);
    }

    public static Specification<Task> titleContains(String text) {
        return (root, query, cb) -> (text == null || text.isBlank())
                ? null
                : cb.like(cb.lower(root.get("title")), "%" + text.trim().toLowerCase() + "%");
    }

    public static Specification<Task> dueBefore(LocalDate date) {
        return (root, query, cb) -> date == null ? null : cb.lessThanOrEqualTo(root.get("dueDate"), date);
    }
}
