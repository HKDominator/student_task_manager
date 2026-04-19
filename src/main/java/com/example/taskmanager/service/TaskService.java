package com.example.taskmanager.service;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * TaskService handles the business logic for task operations.
 *
 * SEPARATION OF CONCERNS:
 * - Controller → handles HTTP request/response, input validation, routing
 * - Service    → business logic, data transformation, rules enforcement
 * - Repository → raw database access (SQL queries)
 *
 * This 3-layer architecture (Controller → Service → Repository) is the
 * standard Spring Boot pattern. Each layer only talks to the one below it.
 *
 * WHY convert to TaskResponse?
 * The Task entity has a full User object (with password hash!).
 * We must NEVER send that to the client. TaskResponse only includes
 * safe fields: id, title, description, createdAt, ownerUsername.
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    /**
     * Create a new task owned by the given user.
     * The controller extracts the current user from the JWT/session
     * and passes it here — the service doesn't care about authentication.
     */
    public TaskResponse createTask(TaskRequest request, User owner) {
        Task task = new Task(request.title(), request.description(), owner);
        Task saved = taskRepository.save(task);
        return toResponse(saved);
    }

    /**
     * Get tasks for a specific user.
     * Called when ROLE_USER accesses GET /tasks/my.
     */
    public List<TaskResponse> getTasksByUser(Long userId) {
        return taskRepository.findByOwnerId(userId)
            .stream()                    // Convert List<Task> to a Stream
            .map(this::toResponse)       // Transform each Task → TaskResponse
            .toList();                   // Collect back to List<TaskResponse>
    }

    /**
     * Get ALL tasks (admin only).
     * The authorization check happens in the controller/security config,
     * not here — the service trusts that it's called correctly.
     */
    public List<TaskResponse> getAllTasks() {
        return taskRepository.findAll()
            .stream()
            .map(this::toResponse)
            .toList();
    }

    /**
     * Delete a task by ID (admin only).
     * Throws if the task doesn't exist.
     */
    public void deleteTask(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new RuntimeException("Task not found with id: " + id);
        }
        taskRepository.deleteById(id);
    }

    /**
     * Converts a Task entity to a TaskResponse DTO.
     * This is where we strip sensitive data and format dates.
     *
     * HELPER PATTERN: private method used by multiple public methods
     * to keep the conversion logic in one place (DRY principle).
     */
    private TaskResponse toResponse(Task task) {
        return new TaskResponse(
            task.getId(),
            task.getTitle(),
            task.getDescription(),
            task.getCreatedAt() != null ? task.getCreatedAt().toString() : null,
            task.getOwner().getUsername()
        );
    }
}
