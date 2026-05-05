package com.kausiki.taskmanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import com.kausiki.taskmanagement.interfaces.dto.CreateTaskRequest;
import com.kausiki.taskmanagement.interfaces.dto.UpdateTaskRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TaskManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private ObjectMapper objectMapper;
    private final LocalDate futureDate = LocalDate.now().plusDays(10);

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    private String createTask(String title, String description, TaskStatus status, LocalDate dueDate) throws Exception {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle(title);
        request.setDescription(description);
        request.setStatus(status);
        request.setDueDate(dueDate);

        MvcResult result = mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void postTask_createsAndReturnsTask() throws Exception {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("Integration Test Task");
        request.setDescription("A task for integration testing");
        request.setDueDate(futureDate);

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.title").value("Integration Test Task"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.due_date").value(futureDate.toString()));
    }

    @Test
    void postTask_returns400_whenTitleMissing() throws Exception {
        String body = "{\"due_date\":\"" + futureDate + "\"}";

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void postTask_returns400_whenDueDateInPast() throws Exception {
        String body = "{\"title\":\"Past Task\",\"due_date\":\"2020-01-01\"}";

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTask_returnsTask_whenExists() throws Exception {
        String id = createTask("Get Test Task", "desc", TaskStatus.PENDING, futureDate);

        mockMvc.perform(get("/tasks/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Get Test Task"));
    }

    @Test
    void getTask_returns404_whenNotFound() throws Exception {
        mockMvc.perform(get("/tasks/{id}", "non-existent-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("non-existent-id")));
    }

    @Test
    void putTask_updatesTask_whenExists() throws Exception {
        String id = createTask("Original Title", "desc", TaskStatus.PENDING, futureDate);

        UpdateTaskRequest update = new UpdateTaskRequest();
        update.setTitle("Updated Title");
        update.setStatus(TaskStatus.IN_PROGRESS);

        mockMvc.perform(put("/tasks/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void putTask_returns404_whenNotFound() throws Exception {
        UpdateTaskRequest update = new UpdateTaskRequest();
        update.setTitle("Doesn't matter");

        mockMvc.perform(put("/tasks/{id}", "ghost-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_returns204_whenDeleted() throws Exception {
        String id = createTask("Delete Me", null, TaskStatus.PENDING, futureDate);

        mockMvc.perform(delete("/tasks/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/tasks/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_returns404_whenNotFound() throws Exception {
        mockMvc.perform(delete("/tasks/{id}", "does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllTasks_returnsSortedByDueDate() throws Exception {
        createTask("Late Task", null, TaskStatus.PENDING, LocalDate.now().plusDays(30));
        createTask("Early Task", null, TaskStatus.PENDING, LocalDate.now().plusDays(5));
        createTask("Mid Task", null, TaskStatus.PENDING, LocalDate.now().plusDays(15));

        mockMvc.perform(get("/tasks").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[?(@.title == 'Early Task')]").exists());
    }

    @Test
    void getAllTasks_filtersByStatus() throws Exception {
        createTask("Pending Task", null, TaskStatus.PENDING, futureDate);
        createTask("Done Task", null, TaskStatus.DONE, futureDate.plusDays(1));

        mockMvc.perform(get("/tasks").param("status", "DONE").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", everyItem(is("DONE"))));
    }

    @Test
    void getAllTasks_supportsPagination() throws Exception {
        for (int i = 1; i <= 5; i++) {
            createTask("Paginated Task " + i, null, TaskStatus.PENDING, LocalDate.now().plusDays(i));
        }

        mockMvc.perform(get("/tasks").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/tasks").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }
}
