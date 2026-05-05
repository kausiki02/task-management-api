package com.kausiki.taskmanagement.application.service;

import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import com.kausiki.taskmanagement.domain.repository.TaskRepository;
import com.kausiki.taskmanagement.interfaces.dto.CreateTaskRequest;
import com.kausiki.taskmanagement.interfaces.dto.UpdateTaskRequest;
import com.kausiki.taskmanagement.interfaces.exception.TaskNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    public TaskServiceImpl(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Override
    public Task createTask(CreateTaskRequest request) {
        TaskStatus status = (request.getStatus() != null) ? request.getStatus() : TaskStatus.PENDING;
        Task task = new Task(request.getTitle(), request.getDescription(), status, request.getDueDate());
        return taskRepository.save(task);
    }

    @Override
    public Task getTaskById(String id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + id));
    }

    @Override
    public Task updateTask(String id, UpdateTaskRequest request) {
        Task task = getTaskById(id);
        task.update(request.getTitle(), request.getDescription(), request.getStatus(), request.getDueDate());
        return taskRepository.save(task);
    }

    @Override
    public void deleteTask(String id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException("Task not found with id: " + id);
        }
        taskRepository.deleteById(id);
    }

    @Override
    public List<Task> getAllTasks(TaskStatus status, int page, int size) {
        List<Task> tasks = (status != null)
                ? taskRepository.findByStatus(status)
                : taskRepository.findAll();

        return tasks.stream()
                .sorted(Comparator.comparing(Task::getDueDate))
                .skip((long) page * size)
                .limit(size)
                .collect(Collectors.toList());
    }
}
