package org.example.taskmanager.service;

import org.example.taskmanager.domain.Task;
import org.example.taskmanager.domain.TaskPriority;
import org.example.taskmanager.domain.TaskStatus;
import org.example.taskmanager.dto.PageResponse;
import org.example.taskmanager.dto.TaskCreateRequest;
import org.example.taskmanager.dto.TaskFilter;
import org.example.taskmanager.dto.TaskResponse;
import org.example.taskmanager.dto.TaskStatusUpdateRequest;
import org.example.taskmanager.dto.TaskUpdateRequest;
import org.example.taskmanager.exception.InvalidStatusTransitionException;
import org.example.taskmanager.exception.ResourceNotFoundException;
import org.example.taskmanager.mapper.TaskMapper;
import org.example.taskmanager.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 10);

    @Mock
    private TaskRepository taskRepository;

    private TaskServiceImp taskService;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-01-10T10:00:00Z"), ZoneOffset.UTC);
        taskService = new TaskServiceImp(taskRepository, new TaskMapper(fixedClock));
    }

    private static Task taskWithId(Long id, TaskStatus status) {
        Task task = Task.builder().title("Task " + id).status(status).priority(TaskPriority.HIGH).build();
        ReflectionTestUtils.setField(task, "id", id);
        ReflectionTestUtils.setField(task, "version", 0L);
        return task;
    }

    @Test
    void create_savesEntityAndReturnsResponse() {
        var request = new TaskCreateRequest("  Learn Spring  ", "desc", TaskPriority.HIGH, TODAY.plusDays(3));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 1L);
            return t;
        });

        TaskResponse response = taskService.create(request);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Learn Spring");
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.priority()).isEqualTo(TaskPriority.HIGH);
        assertThat(response.overdue()).isFalse();
    }

    @Test
    void getById_whenMissing_throwsNotFound() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getById_marksPastDueOpenTaskAsOverdue() {
        Task task = Task.builder().title("Old").dueDate(TODAY.minusDays(1)).build();
        ReflectionTestUtils.setField(task, "id", 5L);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        assertThat(taskService.getById(5L).overdue()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_mapsPage() {
        Pageable pageable = PageRequest.of(0, 10);
        when(taskRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(taskWithId(1L, TaskStatus.TODO), taskWithId(2L, TaskStatus.DONE)),
                        pageable, 2));

        PageResponse<TaskResponse> page = taskService.findAll(TaskFilter.empty(), pageable);

        assertThat(page.content()).extracting(TaskResponse::id).containsExactly(1L, 2L);
        assertThat(page.totalElements()).isEqualTo(2);
        assertThat(page.last()).isTrue();
    }

    @Test
    void update_changesDetails() {
        Task task = taskWithId(1L, TaskStatus.TODO);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.update(1L,
                new TaskUpdateRequest("New title", "New desc", TaskPriority.LOW, null, 0L));

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.priority()).isEqualTo(TaskPriority.LOW);
        assertThat(task.getDescription()).isEqualTo("New desc");
    }

    @Test
    void changeStatus_validTransition() {
        Task task = taskWithId(1L, TaskStatus.IN_PROGRESS);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.changeStatus(1L, new TaskStatusUpdateRequest(TaskStatus.DONE));

        assertThat(response.status()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    void changeStatus_invalidTransition_throws() {
        Task task = taskWithId(1L, TaskStatus.DONE);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.changeStatus(1L, new TaskStatusUpdateRequest(TaskStatus.TODO)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void delete_existingTask() {
        Task task = taskWithId(1L, TaskStatus.TODO);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

        taskService.delete(1L);

        verify(taskRepository).delete(task);
    }

    @Test
    void delete_missingTask_throwsAndDoesNotDelete() {
        when(taskRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.delete(1L)).isInstanceOf(ResourceNotFoundException.class);
        verify(taskRepository, never()).delete(any(Task.class));
    }
}
