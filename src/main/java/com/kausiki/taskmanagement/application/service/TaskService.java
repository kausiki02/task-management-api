package com.kausiki.taskmanagement.application.service;

import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import com.kausiki.taskmanagement.interfaces.dto.CreateTaskRequest;
import com.kausiki.taskmanagement.interfaces.dto.UpdateTaskRequest;

import java.util.List;

public interface TaskService {
    Task createTask(CreateTaskRequest request);
    Task getTaskById(String id);
    Task updateTask(String id, UpdateTaskRequest request);
    void deleteTask(String id);
    List<Task> getAllTasks(TaskStatus status, int page, int size);
}
