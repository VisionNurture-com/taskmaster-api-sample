package com.example.taskmaster.controller;

import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.config.SecurityConfig;
import com.example.taskmaster.dto.TaskResponse;
import com.example.taskmaster.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Spring Boot 4 の新パッケージ
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest スライスでセキュリティを効かせるには @Import(SecurityConfig.class) が要る。
// さらに Spring Boot 4 は @WebMvcTest の MockMvc に springSecurity() を自動適用しない
// （Spring Boot 3.x の MockMvcSecurityConfiguration が廃止された）ため、
// WebApplicationContext から springSecurity() 付きで MockMvc を手動構築する。
@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskSecurityTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    // 004: TaskCreateRequest の @UniqueTitle が UniqueTitleValidator を組み立てるため、
    // その依存を @WebMvcTest のコンテキストへ用意する（既定の false = 重複なし）。
    @MockitoBean
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    @DisplayName("未認証のGETリクエストは401を返す")
    void should_return401_when_notAuthenticated() throws Exception {
        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("未認証のPOSTリクエストは401を返す")
    void should_return401_when_notAuthenticatedPost() throws Exception {
        mockMvc.perform(post("/api/tasks"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USERロールはGET /api/tasksにアクセスできる")
    void should_returnTasks_when_userRole() throws Exception {
        given(taskService.getAllTasks()).willReturn(List.of());

        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USERロールはPOST /api/tasksにアクセスできない（403）")
    void should_return403_when_userRolePosts() throws Exception {
        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title": "テスト", "description": "テスト"}
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USERロールはPUT /api/tasks/{id}にアクセスできない（403）")
    void should_return403_when_userRolePuts() throws Exception {
        mockMvc.perform(put("/api/tasks/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title": "更新", "description": "テスト"}
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USERロールはDELETE /api/tasks/{id}にアクセスできない（403）")
    void should_return403_when_userRoleDeletes() throws Exception {
        mockMvc.perform(delete("/api/tasks/1"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMINロールはGET /api/tasksにアクセスできる")
    void should_returnTasks_when_adminRole() throws Exception {
        given(taskService.getAllTasks()).willReturn(List.of());

        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMINロールはPOST /api/tasksでタスクを作成できる")
    void should_createTask_when_adminRole() throws Exception {
        TaskResponse response = new TaskResponse(
            1L, "新タスク", "テスト", "TODO",
            "MEDIUM", LocalDate.now(), // TaskResponse の status / priority は String
            LocalDateTime.now(), LocalDateTime.now()
        );
        given(taskService.createTask(any())).willReturn(response);

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title": "新タスク", "description": "テスト"}
                    """))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMINロールはPUT /api/tasks/{id}でタスクを更新できる")
    void should_updateTask_when_adminRole() throws Exception {
        TaskResponse response = new TaskResponse(
            1L, "更新タスク", "更新テスト", "IN_PROGRESS",
            "HIGH", LocalDate.now(), // TaskResponse の status / priority は String
            LocalDateTime.now(), LocalDateTime.now()
        );
        given(taskService.updateTask(eq(1L), any())).willReturn(response);

        mockMvc.perform(put("/api/tasks/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title": "更新タスク", "description": "更新テスト",
                     "status": "IN_PROGRESS", "priority": "HIGH", "dueDate": "2099-12-31"}
                    """))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMINロールはDELETE /api/tasks/{id}でタスクを削除できる")
    void should_deleteTask_when_adminRole() throws Exception {
        willDoNothing().given(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/tasks/1"))
            .andExpect(status().isNoContent());
    }
}
