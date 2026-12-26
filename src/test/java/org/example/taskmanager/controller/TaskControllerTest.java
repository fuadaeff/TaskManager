package org.example.taskmanager.controller;

import org.example.taskmanager.domain.TaskPriority;
import org.example.taskmanager.domain.TaskStatus;
import org.example.taskmanager.dto.PageResponse;
import org.example.taskmanager.dto.TaskResponse;
import org.example.taskmanager.exception.InvalidStatusTransitionException;
import org.example.taskmanager.exception.ResourceNotFoundException;
import org.example.taskmanager.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    private static TaskResponse sampleResponse(TaskStatus status) {
        Instant now = Instant.parse("2026-01-10T10:00:00Z");
        return new TaskResponse(1L, "Learn Spring", null, status, TaskPriority.HIGH, null, false, now, now, 0L);
    }

    @Test
    void create_returns201WithLocation() throws Exception {
        when(taskService.create(any())).thenReturn(sampleResponse(TaskStatus.TODO));

        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Learn Spring", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/tasks/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void create_withBlankTitle_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"));

        verifyNoInteractions(taskService);
    }

    @Test
    void create_withUnknownEnum_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "x", "priority": "URGENT"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_missing_returns404() throws Exception {
        when(taskService.getById(42L)).thenThrow(new ResourceNotFoundException("Task", 42L));

        mockMvc.perform(get("/api/v1/tasks/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task with id 42 not found"))
                .andExpect(jsonPath("$.path").value("/api/v1/tasks/42"));
    }

    @Test
    void findAll_passesFiltersToService() throws Exception {
        when(taskService.findAll(any(), any()))
                .thenReturn(new PageResponse<>(List.of(sampleResponse(TaskStatus.TODO)), 0, 20, 1, 1, true));

        mockMvc.perform(get("/api/v1/tasks").param("status", "TODO").param("search", "spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Learn Spring"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(taskService).findAll(
                argThat(f -> f.status() == TaskStatus.TODO && "spring".equals(f.search())), any());
    }

    @Test
    void changeStatus_invalidTransition_returns409() throws Exception {
        when(taskService.changeStatus(eq(1L), any()))
                .thenThrow(new InvalidStatusTransitionException(TaskStatus.DONE, TaskStatus.TODO));

        mockMvc.perform(patch("/api/v1/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "TODO"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/tasks/1"))
                .andExpect(status().isNoContent());

        verify(taskService).delete(1L);
    }

    @Test
    void delete_missing_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Task", 7L)).when(taskService).delete(7L);

        mockMvc.perform(delete("/api/v1/tasks/7"))
                .andExpect(status().isNotFound());
    }
}
