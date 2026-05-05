package com.kausiki.taskmanagement.domain.repository;

import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(String id);
    List<Task> findAll();
    List<Task> findByStatus(TaskStatus status);
    void deleteById(String id);
    boolean existsById(String id);
}
