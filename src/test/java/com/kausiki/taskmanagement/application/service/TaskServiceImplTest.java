package com.kausiki.taskmanagement.application.service;

import com.kausiki.taskmanagement.domain.model.Task;
import com.kausiki.taskmanagement.domain.model.TaskStatus;
import com.kausiki.taskmanagement.domain.repository.TaskRepository;
import com.kausiki.taskmanagement.interfaces.dto.CreateTaskRequest;
import com.kausiki.taskmanagement.interfaces.dto.UpdateTaskRequest;
import com.kausiki.taskmanagement.interfaces.exception.TaskNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskServiceImpl taskService;

    private Task sampleTask;
    private final LocalDate futureDate = LocalDate.now().plusDays(7);

    @BeforeEach
    void setUp() {
        sampleTask = new Task("Fix bug", "Critical fix", TaskStatus.PENDING, futureDate);
    }

    @Test
    void createTask_defaultsStatusToPending_whenStatusIsNull() {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("New Task");
        request.setDueDate(futureDate);

        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task created = taskService.createTask(request);

        assertThat(created.getStatus()).isEqualTo(TaskStatus.PENDING);
        assertThat(created.getTitle()).isEqualTo("New Task");
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void createTask_usesProvidedStatus() {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("In Progress Task");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setDueDate(futureDate);

        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task created = taskService.createTask(request);

        assertThat(created.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void getTaskById_returnsTask_whenFound() {
        when(taskRepository.findById(sampleTask.getId())).thenReturn(Optional.of(sampleTask));

        Task found = taskService.getTaskById(sampleTask.getId());

        assertThat(found).isEqualTo(sampleTask);
    }

    @Test
    void getTaskById_throwsTaskNotFoundException_whenNotFound() {
        when(taskRepository.findById("unknown-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById("unknown-id"))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("unknown-id");
    }

    @Test
    void updateTask_updatesAndSavesTask() {
        UpdateTaskRequest request = new UpdateTaskRequest();
        request.setTitle("Updated Title");
        request.setStatus(TaskStatus.IN_PROGRESS);

        when(taskRepository.findById(sampleTask.getId())).thenReturn(Optional.of(sampleTask));
        when(taskRepository.save(sampleTask)).thenReturn(sampleTask);

        Task updated = taskService.updateTask(sampleTask.getId(), request);

        assertThat(updated.getTitle()).isEqualTo("Updated Title");
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(taskRepository).save(sampleTask);
    }

    @Test
    void updateTask_throwsTaskNotFoundException_whenTaskDoesNotExist() {
        when(taskRepository.findById("missing")).thenReturn(Optional.empty());

        UpdateTaskRequest request = new UpdateTaskRequest();
        request.setTitle("X");

        assertThatThrownBy(() -> taskService.updateTask("missing", request))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void deleteTask_deletesSuccessfully_whenTaskExists() {
        when(taskRepository.existsById(sampleTask.getId())).thenReturn(true);

        taskService.deleteTask(sampleTask.getId());

        verify(taskRepository).deleteById(sampleTask.getId());
    }

    @Test
    void deleteTask_throwsTaskNotFoundException_whenTaskDoesNotExist() {
        when(taskRepository.existsById("ghost")).thenReturn(false);

        assertThatThrownBy(() -> taskService.deleteTask("ghost"))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("ghost");
    }

    @Test
    void getAllTasks_returnsSortedByDueDate_withNullStatusFilter() {
        Task taskA = new Task("Task A", null, TaskStatus.PENDING, LocalDate.now().plusDays(10));
        Task taskB = new Task("Task B", null, TaskStatus.DONE, LocalDate.now().plusDays(2));
        Task taskC = new Task("Task C", null, TaskStatus.IN_PROGRESS, LocalDate.now().plusDays(5));

        when(taskRepository.findAll()).thenReturn(List.of(taskA, taskB, taskC));

        List<Task> result = taskService.getAllTasks(null, 0, 10);

        assertThat(result).extracting(Task::getTitle)
                .containsExactly("Task B", "Task C", "Task A");
    }

    @Test
    void getAllTasks_filtersAndSortsByDueDate_whenStatusProvided() {
        Task pending1 = new Task("Pending A", null, TaskStatus.PENDING, LocalDate.now().plusDays(8));
        Task pending2 = new Task("Pending B", null, TaskStatus.PENDING, LocalDate.now().plusDays(3));
        Task done = new Task("Done", null, TaskStatus.DONE, LocalDate.now().plusDays(1));

        when(taskRepository.findByStatus(TaskStatus.PENDING)).thenReturn(List.of(pending1, pending2));

        List<Task> result = taskService.getAllTasks(TaskStatus.PENDING, 0, 10);

        assertThat(result).extracting(Task::getTitle)
                .containsExactly("Pending B", "Pending A");
        assertThat(result).noneMatch(t -> t.getStatus() == TaskStatus.DONE);
    }

    @Test
    void getAllTasks_returnsPaginatedResults() {
        Task taskA = new Task("Task A", null, TaskStatus.PENDING, LocalDate.now().plusDays(1));
        Task taskB = new Task("Task B", null, TaskStatus.PENDING, LocalDate.now().plusDays(2));
        Task taskC = new Task("Task C", null, TaskStatus.PENDING, LocalDate.now().plusDays(3));

        when(taskRepository.findAll()).thenReturn(List.of(taskA, taskB, taskC));

        List<Task> page0 = taskService.getAllTasks(null, 0, 2);
        List<Task> page1 = taskService.getAllTasks(null, 1, 2);

        assertThat(page0).hasSize(2);
        assertThat(page1).hasSize(1);
    }
}
