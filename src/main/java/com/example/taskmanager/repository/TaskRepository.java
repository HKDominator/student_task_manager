package com.example.taskmanager.repository;

import com.example.taskmanager.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA Repository for Task entities.
 *
 * findByOwnerId(Long ownerId):
 *   Spring derives this query by parsing the method name:
 *   - "findBy" → SELECT ... WHERE
 *   - "Owner"  → navigate the `owner` field of Task (which is a User)
 *   - "Id"     → navigate to the `id` field of that User
 *   Result: SELECT * FROM tasks WHERE owner_user_id = ?
 *
 * This is called by TaskService to filter tasks by the logged-in user.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Get all tasks belonging to a specific user. */
    List<Task> findByOwnerId(Long ownerId);
}
