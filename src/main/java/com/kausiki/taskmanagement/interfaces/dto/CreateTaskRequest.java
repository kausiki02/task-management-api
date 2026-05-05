package com.kausiki.taskmanagement.interfaces.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class CreateTaskRequest {

    @NotBlank(message = "title is required")
    private String title;

    private String description;

    private TaskStatus status;

    @NotNull(message = "due_date is required")
    @Future(message = "due_date must be a future date")
    @JsonProperty("due_date")
    private LocalDate dueDate;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
}
