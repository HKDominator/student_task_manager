package com.example.taskmanager.service;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.Role;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UNIT TESTS for TaskService.
 *
 * ═══════════════════════════════════════════════
 * UNIT TEST vs INTEGRATION TEST:
 * ═══════════════════════════════════════════════
 *
 * UNIT TEST:
 *   - Tests ONE class in isolation
 *   - All dependencies are MOCKED (fake implementations)
 *   - No Spring context, no database, no HTTP server
 *   - Very fast (milliseconds)
 *   - Tests business logic only
 *
 * INTEGRATION TEST:
 *   - Tests multiple components working together
 *   - Uses real Spring context, real (in-memory) DB, real HTTP
 *   - Slower but catches wiring/config issues
 *
 * ═══════════════════════════════════════════════
 * MOCKITO ANNOTATIONS:
 * ═══════════════════════════════════════════════
 *
 * @ExtendWith(MockitoExtension.class):
 *   Tells JUnit 5 to initialize Mockito annotations before each test.
 *
 * @Mock:
 *   Creates a fake (mock) implementation of the annotated interface/class.
 *   All methods return null/0/false by default unless you configure them.
 *   Example: taskRepository is a fake — calling save() on it does nothing
 *   unless we tell it to with when(...).thenReturn(...).
 *
 * @InjectMocks:
 *   Creates a REAL instance of TaskService and injects all @Mock fields
 *   into its constructor. So TaskService gets the mocked TaskRepository.
 *
 * KEY MOCKITO METHODS:
 *   when(mock.method(args)).thenReturn(value)  → configure what the mock returns
 *   verify(mock).method(args)                   → assert the mock was called
 *   any(Class)                                  → matches any argument of that type
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private User testUser;
    private Task testTask;

    /**
     * @BeforeEach runs before EVERY test method.
     * Sets up fresh test data so tests don't interfere with each other.
     */
    @BeforeEach
    void setUp() {
        testUser = new User("john", "hashedpassword", Role.ROLE_USER);
        testUser.setId(1L);

        testTask = new Task("Study Spring", "Read the docs", testUser);
        testTask.setId(1L);
        testTask.setCreatedAt(LocalDateTime.now());
    }

    // ──────────────────────────────────────────────
    // TEST: Task creation
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("createTask should save and return task response")
    void createTask_ShouldReturnTaskResponse() {
        // ARRANGE: configure what the mock should return
        // when(...).thenReturn(...) says: "when save() is called with ANY Task,
        // return our testTask". This simulates the DB saving and returning the entity.
        when(taskRepository.save(any(Task.class))).thenReturn(testTask);

        TaskRequest request = new TaskRequest("Study Spring", "Read the docs");

        // ACT: call the method under test
        TaskResponse response = taskService.createTask(request, testUser);

        // ASSERT: verify the response is correct
        assertNotNull(response);
        assertEquals("Study Spring", response.title());
        assertEquals("Read the docs", response.description());
        assertEquals("john", response.ownerUsername());

        // VERIFY: ensure save() was actually called exactly once
        verify(taskRepository, times(1)).save(any(Task.class));
    }

    // ──────────────────────────────────────────────
    // TEST: Retrieve tasks by user
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("getTasksByUser should return only that user's tasks")
    void getTasksByUser_ShouldReturnUserTasks() {
        // ARRANGE: mock returns a list with one task
        when(taskRepository.findByOwnerId(1L)).thenReturn(List.of(testTask));

        // ACT
        List<TaskResponse> tasks = taskService.getTasksByUser(1L);

        // ASSERT
        assertEquals(1, tasks.size());
        assertEquals("Study Spring", tasks.get(0).title());
        assertEquals("john", tasks.get(0).ownerUsername());

        // VERIFY the correct repository method was called with the right user ID
        verify(taskRepository).findByOwnerId(1L);
    }

    @Test
    @DisplayName("getTasksByUser should return empty list when user has no tasks")
    void getTasksByUser_NoTasks_ShouldReturnEmptyList() {
        when(taskRepository.findByOwnerId(99L)).thenReturn(List.of());

        List<TaskResponse> tasks = taskService.getTasksByUser(99L);

        assertTrue(tasks.isEmpty());
    }

    // ──────────────────────────────────────────────
    // TEST: Retrieve all tasks (admin)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("getAllTasks should return all tasks")
    void getAllTasks_ShouldReturnAllTasks() {
        User admin = new User("admin", "hash", Role.ROLE_ADMIN);
        admin.setId(2L);
        Task adminTask = new Task("Review PRs", "Check code", admin);
        adminTask.setId(2L);
        adminTask.setCreatedAt(LocalDateTime.now());

        when(taskRepository.findAll()).thenReturn(List.of(testTask, adminTask));

        List<TaskResponse> tasks = taskService.getAllTasks();

        assertEquals(2, tasks.size());
        verify(taskRepository).findAll();
    }

    // ──────────────────────────────────────────────
    // TEST: Delete task
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("deleteTask should delete when task exists")
    void deleteTask_ExistingTask_ShouldDelete() {
        when(taskRepository.existsById(1L)).thenReturn(true);

        // ACT: should not throw
        assertDoesNotThrow(() -> taskService.deleteTask(1L));

        // VERIFY: deleteById was called
        verify(taskRepository).deleteById(1L);
    }

    @Test
    @DisplayName("deleteTask should throw when task not found")
    void deleteTask_NonExistentTask_ShouldThrow() {
        when(taskRepository.existsById(999L)).thenReturn(false);

        // ACT + ASSERT: expect an exception
        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> taskService.deleteTask(999L)
        );

        assertEquals("Task not found with id: 999", exception.getMessage());

        // VERIFY: deleteById was NEVER called (because we threw first)
        verify(taskRepository, never()).deleteById(any());
    }
}
