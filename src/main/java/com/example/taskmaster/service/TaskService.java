package com.example.taskmaster.service;

import com.example.taskmaster.dto.TaskCreateRequest;
import com.example.taskmaster.dto.TaskResponse;
import com.example.taskmaster.dto.TaskUpdateRequest;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.exception.TaskNotFoundException;
import com.example.taskmaster.repository.TaskRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

// 004: Controller を通さず内部から呼ばれたときも前提条件を守るため、
// クラスに @Validated を付けてメソッド引数の検証を有効にする。
@Service
@Validated
public class TaskService {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    public TaskService(TaskRepository taskRepository,
                       NotificationService notificationService) {
        this.taskRepository = taskRepository;
        this.notificationService = notificationService;
    }

    public List<TaskResponse> getAllTasks() {
        return taskRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    public TaskResponse getTask(Long id) {
        Task task = taskRepository.findById(id)
            .orElseThrow(() -> new TaskNotFoundException(id)); // 見つからなければドメイン例外を投げる
        return toResponse(task);
    }

    public TaskResponse createTask(@Valid TaskCreateRequest request) {
        Task task = new Task();
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(
            request.priority() != null ? request.priority() : TaskPriority.MEDIUM
        );
        task.setDueDate(request.dueDate());
        Task saved = taskRepository.save(task);
        notificationService.notifyTaskCreated(saved.getTitle());
        return toResponse(saved);
    }

    public TaskResponse updateTask(Long id, TaskUpdateRequest request) {
        Task task = taskRepository.findById(id)
            .orElseThrow(() -> new TaskNotFoundException(id));
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(
            request.status() != null ? request.status() : task.getStatus()
        );
        task.setPriority(
            request.priority() != null ? request.priority() : task.getPriority()
        );
        task.setDueDate(request.dueDate());
        Task updated = taskRepository.save(task);
        return toResponse(updated);
    }

    public void deleteTask(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(
            task.getId(),
            task.getTitle(),
            task.getDescription(),
            task.getStatus().name(),
            task.getPriority().name(),
            task.getDueDate(),
            task.getCreatedAt(),
            task.getUpdatedAt()
        );
    }
}
