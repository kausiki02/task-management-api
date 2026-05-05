package com.kausiki.taskmanagement.interfaces.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;

import java.time.LocalDate;

public class TaskResponse {

    private String id;
    private String title;
    private String description;
    private TaskStatus status;

    @JsonProperty("due_date")
    private LocalDate dueDate;

    public static TaskResponse from(Task task) {
        TaskResponse response = new TaskResponse();
        response.id = task.getId();
        response.title = task.getTitle();
        response.description = task.getDescription();
        response.status = task.getStatus();
        response.dueDate = task.getDueDate();
        return response;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getDueDate() { return dueDate; }
}
