package com.kausiki.taskmanagement.interfaces.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kausiki.taskmanagement.application.service.TaskService;
import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import com.kausiki.taskmanagement.interfaces.dto.CreateTaskRequest;
import com.kausiki.taskmanagement.interfaces.dto.UpdateTaskRequest;
import com.kausiki.taskmanagement.interfaces.exception.GlobalExceptionHandler;
import com.kausiki.taskmanagement.interfaces.exception.TaskNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private TaskService taskService;

    @InjectMocks
    private TaskController taskController;

    private Task sampleTask;
    private final LocalDate futureDate = LocalDate.now().plusDays(7);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(taskController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        sampleTask = new Task("Fix bug", "Critical fix", TaskStatus.PENDING, futureDate);
    }

    @Test
    void createTask_returns201_withCreatedTask() throws Exception {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("Fix bug");
        request.setDescription("Critical fix");
        request.setDueDate(futureDate);

        when(taskService.createTask(any(CreateTaskRequest.class))).thenReturn(sampleTask);

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Fix bug"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.id").isNotEmpty());
    }

    @Test
    void createTask_returns400_whenTitleIsMissing() throws Exception {
        String body = "{\"due_date\":\"" + futureDate + "\"}";

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createTask_returns400_whenDueDateIsMissing() throws Exception {
        String body = "{\"title\":\"Test\"}";

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTask_returns200_whenFound() throws Exception {
        when(taskService.getTaskById(sampleTask.getId())).thenReturn(sampleTask);

        mockMvc.perform(get("/tasks/{id}", sampleTask.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sampleTask.getId()))
                .andExpect(jsonPath("$.title").value("Fix bug"));
    }

    @Test
    void getTask_returns404_whenNotFound() throws Exception {
        when(taskService.getTaskById("unknown")).thenThrow(new TaskNotFoundException("Task not found with id: unknown"));

        mockMvc.perform(get("/tasks/{id}", "unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found with id: unknown"));
    }

    @Test
    void updateTask_returns200_withUpdatedTask() throws Exception {
        UpdateTaskRequest request = new UpdateTaskRequest();
        request.setTitle("Updated");
        request.setStatus(TaskStatus.IN_PROGRESS);

        Task updatedTask = new Task("Updated", "Critical fix", TaskStatus.IN_PROGRESS, futureDate);
        when(taskService.updateTask(eq(sampleTask.getId()), any(UpdateTaskRequest.class))).thenReturn(updatedTask);

        mockMvc.perform(put("/tasks/{id}", sampleTask.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void updateTask_returns404_whenTaskNotFound() throws Exception {
        when(taskService.updateTask(eq("missing"), any(UpdateTaskRequest.class)))
                .thenThrow(new TaskNotFoundException("Task not found with id: missing"));

        mockMvc.perform(put("/tasks/{id}", "missing")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_returns204_whenDeleted() throws Exception {
        doNothing().when(taskService).deleteTask(sampleTask.getId());

        mockMvc.perform(delete("/tasks/{id}", sampleTask.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteTask_returns404_whenNotFound() throws Exception {
        doThrow(new TaskNotFoundException("Task not found with id: ghost")).when(taskService).deleteTask("ghost");

        mockMvc.perform(delete("/tasks/{id}", "ghost"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllTasks_returns200_withList() throws Exception {
        Task taskA = new Task("Task A", null, TaskStatus.PENDING, futureDate);
        Task taskB = new Task("Task B", null, TaskStatus.DONE, futureDate.plusDays(1));

        when(taskService.getAllTasks(null, 0, 10)).thenReturn(List.of(taskA, taskB));

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getAllTasks_filtersAndPaginates() throws Exception {
        Task pending = new Task("Pending Task", null, TaskStatus.PENDING, futureDate);
        when(taskService.getAllTasks(TaskStatus.PENDING, 0, 5)).thenReturn(List.of(pending));

        mockMvc.perform(get("/tasks").param("status", "PENDING").param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }
}
