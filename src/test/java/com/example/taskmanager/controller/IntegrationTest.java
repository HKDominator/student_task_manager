package com.example.taskmanager.controller;

import com.example.taskmanager.dto.LoginRequest;
import com.example.taskmanager.dto.RegisterRequest;
import com.example.taskmanager.entity.Role;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * INTEGRATION TESTS for the REST API endpoints.
 *
 * ═══════════════════════════════════════════════
 * WHAT MAKES THIS AN INTEGRATION TEST:
 * ═══════════════════════════════════════════════
 *
 * @SpringBootTest:
 *   Boots the ENTIRE Spring application context — all beans, configs,
 *   security filters, database (H2 in-memory), everything.
 *   This is as close to running the real app as possible.
 *
 * @AutoConfigureMockMvc:
 *   Creates a MockMvc instance that simulates HTTP requests without
 *   starting a real HTTP server. Requests go through the full Spring
 *   Security filter chain, so authentication/authorization is tested for real.
 *
 * MockMvc vs. Real HTTP:
 *   MockMvc is faster (no TCP overhead) but tests the same request pipeline.
 *   The alternative is @SpringBootTest(webEnvironment = RANDOM_PORT) + TestRestTemplate,
 *   which actually starts a server.
 *
 * FLOW OF A MockMvc TEST:
 *   mockMvc.perform(get("/tasks/my"))      // Build the request
 *       .andExpect(status().isForbidden()); // Assert the response
 *
 *   This sends a GET to /tasks/my through the full filter chain.
 *   Since no JWT is provided, the JwtAuthFilter doesn't authenticate,
 *   and Spring Security returns 403 Forbidden.
 *
 * ObjectMapper:
 *   Jackson's class for converting Java objects ↔ JSON.
 *   writeValueAsString(object) → JSON string
 *   readTree(jsonString) → JsonNode (for parsing responses)
 */
@SpringBootTest
@AutoConfigureMockMvc
class IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Clean the DB before each test to ensure test isolation.
     * Without this, data from one test could affect another.
     */
    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ══════════════════════════════════════════════
    // HELPER: Login and get JWT token
    // ══════════════════════════════════════════════

    /**
     * Helper method that registers a user directly in the DB,
     * then logs in via the API and returns the JWT token.
     */
    private String getToken(String username, String password, Role role) throws Exception {
        // Create user directly in DB (bypassing /auth/register for control)
        User user = new User(username, passwordEncoder.encode(password), role);
        userRepository.save(user);

        // Login via the API
        LoginRequest loginReq = new LoginRequest(username, password);
        MvcResult result = mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
            .andExpect(status().isOk())
            .andReturn();

        // Parse the JWT from the response
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    // ══════════════════════════════════════════════
    // TEST: Registration endpoint
    // ══════════════════════════════════════════════

    @Test
    @DisplayName("POST /auth/register should return 201 Created")
    void register_ShouldReturn201() throws Exception {
        RegisterRequest req = new RegisterRequest("testuser", "password123");

        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.message").value("User registered successfully"));
    }

    @Test
    @DisplayName("POST /auth/register with duplicate username should return 400")
    void register_DuplicateUsername_ShouldReturn400() throws Exception {
        // First registration
        RegisterRequest req = new RegisterRequest("testuser", "pass");
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated());

        // Second registration with same username
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest());
    }

    // ══════════════════════════════════════════════
    // TEST: Unauthenticated access → 403
    // ══════════════════════════════════════════════

    @Test
    @DisplayName("GET /tasks/my without auth should return 403 Forbidden")
    void accessProtectedEndpoint_WithoutAuth_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/tasks/my"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /tasks (admin) without auth should return 403 Forbidden")
    void accessAdminEndpoint_WithoutAuth_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/tasks"))
            .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════
    // TEST: ROLE_USER trying to access admin routes → 403
    // ══════════════════════════════════════════════

    @Test
    @DisplayName("ROLE_USER accessing GET /tasks (admin) should return 403")
    void userAccessingAdminRoute_ShouldReturn403() throws Exception {
        String userToken = getToken("regular", "pass", Role.ROLE_USER);

        mockMvc.perform(get("/tasks")
                .header("Authorization", "Bearer " + userToken))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ROLE_USER accessing DELETE /tasks/1 (admin) should return 403")
    void userDeletingTask_ShouldReturn403() throws Exception {
        String userToken = getToken("regular", "pass", Role.ROLE_USER);

        mockMvc.perform(delete("/tasks/1")
                .header("Authorization", "Bearer " + userToken))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ROLE_USER accessing POST /admin/users should return 403")
    void userCreatingUser_ShouldReturn403() throws Exception {
        String userToken = getToken("regular", "pass", Role.ROLE_USER);

        mockMvc.perform(post("/admin/users")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"x\",\"password\":\"y\",\"role\":\"USER\"}"))
            .andExpect(status().isForbidden());
    }

    // ══════════════════════════════════════════════
    // TEST: Authenticated task operations
    // ══════════════════════════════════════════════

    @Test
    @DisplayName("Authenticated user can create and retrieve their tasks")
    void authenticatedUser_CanCreateAndGetTasks() throws Exception {
        String token = getToken("alice", "pass", Role.ROLE_USER);

        // Create a task
        mockMvc.perform(post("/tasks")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Learn Spring\",\"description\":\"Study Security\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Learn Spring"))
            .andExpect(jsonPath("$.ownerUsername").value("alice"));

        // Get my tasks
        mockMvc.perform(get("/tasks/my")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Learn Spring"));
    }

    // ══════════════════════════════════════════════
    // TEST: Admin operations
    // ══════════════════════════════════════════════

    @Test
    @DisplayName("Admin can view all tasks and delete tasks")
    void admin_CanViewAllAndDelete() throws Exception {
        // Create a regular user with a task
        String userToken = getToken("bob", "pass", Role.ROLE_USER);
        mockMvc.perform(post("/tasks")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Bob's task\",\"description\":\"desc\"}"))
            .andExpect(status().isCreated());

        // Create an admin
        String adminToken = getToken("admin", "adminpass", Role.ROLE_ADMIN);

        // Admin gets ALL tasks
        MvcResult result = mockMvc.perform(get("/tasks")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Bob's task"))
            .andReturn();

        // Parse task ID for deletion
        JsonNode tasks = objectMapper.readTree(result.getResponse().getContentAsString());
        long taskId = tasks.get(0).get("id").asLong();

        // Admin deletes the task
        mockMvc.perform(delete("/tasks/" + taskId)
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());

        // Verify task is gone
        mockMvc.perform(get("/tasks")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("Admin can create new users")
    void admin_CanCreateUsers() throws Exception {
        String adminToken = getToken("admin", "adminpass", Role.ROLE_ADMIN);

        mockMvc.perform(post("/admin/users")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"newguy\",\"password\":\"pass\",\"role\":\"USER\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.message").value("User created successfully"));

        // Verify the new user can log in
        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"newguy\",\"password\":\"pass\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").exists());
    }
}
