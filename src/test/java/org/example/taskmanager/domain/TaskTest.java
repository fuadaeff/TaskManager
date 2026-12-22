package org.example.taskmanager.domain;

import org.example.taskmanager.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    @Test
    void builder_appliesDefaults() {
        Task task = Task.builder().title("Write tests").build();

        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(task.getPriority()).isEqualTo(TaskPriority.MEDIUM);
    }

    @Test
    void builder_requiresTitle() {
        assertThatThrownBy(() -> Task.builder().title("  ").build())
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "TODO, IN_PROGRESS",
            "TODO, CANCELLED",
            "IN_PROGRESS, DONE",
            "IN_PROGRESS, TODO",
            "IN_PROGRESS, CANCELLED"
    })
    void changeStatus_allowedTransitions(TaskStatus from, TaskStatus to) {
        Task task = Task.builder().title("t").status(from).build();

        task.changeStatus(to);

        assertThat(task.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @CsvSource({
            "TODO, DONE",
            "DONE, TODO",
            "DONE, IN_PROGRESS",
            "CANCELLED, TODO",
            "CANCELLED, DONE"
    })
    void changeStatus_forbiddenTransitions(TaskStatus from, TaskStatus to) {
        Task task = Task.builder().title("t").status(from).build();

        assertThatThrownBy(() -> task.changeStatus(to))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining(from.name());
        assertThat(task.getStatus()).isEqualTo(from);
    }

    @Test
    void changeStatus_toSameStatus_isNoOp() {
        Task task = Task.builder().title("t").status(TaskStatus.DONE).build();

        task.changeStatus(TaskStatus.DONE);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.DONE);
    }
}
