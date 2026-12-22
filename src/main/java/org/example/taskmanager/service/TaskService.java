package org.example.taskmanager.service;

import org.example.taskmanager.dto.*;
import org.springframework.data.domain.Pageable;

public interface TaskService {

    TaskResponse create(TaskCreateRequest request);

    TaskResponse getById(Long id);

    PageResponse<TaskResponse> findAll(TaskFilter filter, Pageable pageable);

    TaskResponse update(Long id, TaskUpdateRequest request);

    TaskResponse changeStatus(Long id, TaskStatusUpdateRequest request);

    void delete(Long id);
}
