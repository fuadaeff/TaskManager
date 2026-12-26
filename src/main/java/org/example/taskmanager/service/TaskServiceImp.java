package org.example.taskmanager.service;

import org.example.taskmanager.domain.Task;
import org.example.taskmanager.dto.*;
import org.example.taskmanager.exception.ResourceNotFoundException;
import org.example.taskmanager.mapper.TaskMapper;
import org.example.taskmanager.repository.TaskRepository;
import org.example.taskmanager.repository.TaskSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class TaskServiceImp implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImp(TaskRepository taskRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional
    public TaskResponse create(TaskCreateRequest request) {
        Task saved = taskRepository.save(taskMapper.toEntity(request));
        return taskMapper.toResponse(saved);
    }

    @Override
    public TaskResponse getById(Long id) {
        return taskMapper.toResponse(findTaskOrThrow(id));
    }

    @Override
    public PageResponse<TaskResponse> findAll(TaskFilter filter, Pageable pageable) {
        TaskFilter safeFilter = filter != null ? filter : TaskFilter.empty();
        return PageResponse.from(
                taskRepository.findAll(TaskSpecifications.fromFilter(safeFilter), pageable),
                taskMapper::toResponse
        );
    }

    @Override
    @Transactional
    public TaskResponse update(Long id, TaskUpdateRequest request) {
        Task task = findTaskOrThrow(id);
        if (!Objects.equals(task.getVersion(), request.version())) {
            throw new ObjectOptimisticLockingFailureException(Task.class, id);
        }
        task.updateDetails(request.title().trim(), request.description(), request.priority(), request.dueDate());
        taskRepository.flush();
        return taskMapper.toResponse(task);
    }

    @Override
    @Transactional
    public TaskResponse changeStatus(Long id, TaskStatusUpdateRequest request) {
        Task task = findTaskOrThrow(id);
        task.changeStatus(request.status());
        taskRepository.flush();
        return taskMapper.toResponse(task);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Task task = findTaskOrThrow(id);
        taskRepository.delete(task);
    }

    private Task findTaskOrThrow(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }
}