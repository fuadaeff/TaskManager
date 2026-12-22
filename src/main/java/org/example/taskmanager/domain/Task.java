package org.example.taskmanager.domain;
import jakarta.persistence.*;
import org.example.taskmanager.exception.InvalidStatusTransitionException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name ="tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 100)
    private String title;

    @Column(nullable = false,length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 20)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 20)
    private TaskPriority priority;

    private LocalDate dueDate;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Task() {}

    private Task(Builder builder) {
        this.title = builder.title;
        this.description = builder.description;
        this.status = builder.status != null ? builder.status : TaskStatus.TODO;
        this.priority = builder.priority != null ? builder.priority : TaskPriority.MEDIUM;
        this.dueDate = builder.dueDate;
    }

    public static Builder builder() {
        return new Builder();
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String title,String description,TaskPriority priority,LocalDate dueDate) {
        this.title = Objects.requireNonNull(title,"title must not be null");
        this.description = description;
        this.priority = Objects.requireNonNull(priority,"priority must not be null");
        this.dueDate = dueDate;
    }

    public void changeStatus(TaskStatus newStatus) {
        Objects.requireNonNull(newStatus,"status must not be null");
        if(this.status == newStatus) {
            return;
        }
        if(!this.status.canTransitionTo(newStatus)){
            throw new InvalidStatusTransitionException(this.status,newStatus);
        }
        this.status = newStatus;
    }

    public Long getId() {
        return id;
    }
    public String getTitle() {
        return title;
    }
    public String getDescription() {
        return description;
    }
    public TaskStatus getStatus() {
        return status;
    }
    public TaskPriority getPriority() {
        return priority;
    }
    public LocalDate getDueDate() {
        return dueDate;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if(this == o) return true;
        if(!(o instanceof Task other)) return false;
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Task{id=" + id + ", title='" + title + "', status=" + status + ", priority=" + priority + '}';
    }

    public static final class Builder {
        private String title;
        private String description;
        private TaskStatus status;
        private TaskPriority priority;
        private LocalDate dueDate;

        private Builder() {}

        public Builder title(String title) {
            this.title = title;
            return this;
        }
        public Builder description(String description) {
            this.description = description;
            return this;
        }
        public Builder status(TaskStatus status) {
            this.status = status;
            return this;
        }
        public Builder priority(TaskPriority priority) {
            this.priority = priority;
            return this;
        }
        public Builder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }
        public Task build() {
            if (title == null || title.isBlank()) {
                throw new IllegalStateException("Task title is required");
            }
            return new Task(this);
        }

    }

}
