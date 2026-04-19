package com.example.taskmanager.controller;

import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.dto.TaskResponse;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * TaskController handles task CRUD operations.
 *
 * ENDPOINT SECURITY (enforced by SecurityConfig):
 *   GET  /tasks/my  → authenticated users (ROLE_USER or ROLE_ADMIN)
 *   POST /tasks     → authenticated users
 *   GET  /tasks     → ROLE_ADMIN only
 *   DELETE /tasks/{id} → ROLE_ADMIN only
 *
 * @AuthenticationPrincipal:
 * This annotation injects the currently authenticated user directly into
 * the method parameter. Spring Security extracts it from the SecurityContext
 * (which was set by JwtAuthFilter).
 *
 * It's equivalent to:
 *   User user = (User) SecurityContextHolder.getContext()
 *                .getAuthentication().getPrincipal();
 */
@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /**
     * @AuthenticationPrincipal User user : Spring injects the logged-in User entity.
     */
    @GetMapping("/my")
    public ResponseEntity<List<TaskResponse>> getMyTasks(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(taskService.getTasksByUser(user.getId()));
    }

    /**
     * POST /tasks → Create a new task for the current user.
     */
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @RequestBody TaskRequest request,
            @AuthenticationPrincipal User user) {
        TaskResponse task = taskService.createTask(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(task);
    }

    /**
     * GET /tasks → Get ALL tasks (admin only).
     *
     * SecurityConfig restricts this to ROLE_ADMIN.
     * If a ROLE_USER tries to access this, they get 403 Forbidden
     */
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAllTasks() {
        return ResponseEntity.ok(taskService.getAllTasks());
    }

    /**
     * DELETE /tasks/{id} → Delete a task by ID (admin only).
     *
     * @PathVariable extracts {id} from the URL.
     *
     * 204 No Content = "successfully deleted, nothing to return".
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
