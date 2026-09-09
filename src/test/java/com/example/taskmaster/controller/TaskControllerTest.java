package com.example.taskmaster.controller;

import com.example.taskmaster.dto.TaskCreateRequest;
import com.example.taskmaster.dto.TaskResponse;
import com.example.taskmaster.dto.TaskUpdateRequest;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.exception.TaskNotFoundException;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.service.TaskService;
import tools.jackson.databind.ObjectMapper; // Jackson 3 の新しい名前空間
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Spring Boot 4 の新パッケージ
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 002（GET 3）+ 004（POST/カスタム 6）+ 005（PUT 3 + DELETE 2）= 14
@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    // 004: TaskCreateRequest の @UniqueTitle が UniqueTitleValidator を組み立てるため、
    // その依存を @WebMvcTest のコンテキストへ用意する（既定の false = 重複なし）。
    @MockitoBean
    private TaskRepository taskRepository;

    // --- 002: GET ---
    @Test
    @DisplayName("タスク一覧を取得すると、空のリストが返される")
    void should_returnEmptyList_when_noTasksExist() throws Exception {
        given(taskService.getAllTasks()).willReturn(List.of());

        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/json"))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("タスク一覧を取得すると、タスクのリストが返される")
    void should_returnTaskList_when_tasksExist() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse task1 = new TaskResponse(
            1L, "タスク1", "説明1", "TODO", "MEDIUM",
            LocalDate.of(2026, 4, 30), now, now
        );
        TaskResponse task2 = new TaskResponse(
            2L, "タスク2", "説明2", "IN_PROGRESS", "HIGH",
            LocalDate.of(2026, 5, 15), now, now
        );
        given(taskService.getAllTasks()).willReturn(List.of(task1, task2));

        mockMvc.perform(get("/api/tasks"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].title").value("タスク1"))
            .andExpect(jsonPath("$[0].status").value("TODO"))
            .andExpect(jsonPath("$[1].id").value(2))
            .andExpect(jsonPath("$[1].title").value("タスク2"));
    }

    @Test
    @DisplayName("存在するIDでタスクを取得すると、タスクが返される")
    void should_returnTask_when_taskExists() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse task = new TaskResponse(
            1L, "タスク1", "説明1", "TODO", "MEDIUM",
            LocalDate.of(2026, 4, 30), now, now
        );
        given(taskService.getTask(1L)).willReturn(task);

        mockMvc.perform(get("/api/tasks/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("タスク1"))
            .andExpect(jsonPath("$.description").value("説明1"))
            .andExpect(jsonPath("$.status").value("TODO"))
            .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    // --- POST バリデーション ---
    @Test
    @DisplayName("有効なリクエストでタスクを作成すると、201 Createdが返される")
    void should_return201_when_validRequest() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(
            "新しいタスク", "タスクの説明", TaskPriority.HIGH,
            LocalDate.of(2026, 5, 1)
        );
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse response = new TaskResponse(
            1L, "新しいタスク", "タスクの説明", "TODO", "HIGH",
            LocalDate.of(2026, 5, 1), now, now
        );
        given(taskService.createTask(any(TaskCreateRequest.class)))
            .willReturn(response);

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("新しいタスク"))
            .andExpect(jsonPath("$.status").value("TODO"))
            .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    @DisplayName("タイトルが空の場合、400 Bad Requestが返される")
    void should_return400_when_titleIsBlank() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(
            "", "説明あり", null, null
        );

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("タイトルが101文字の場合、400 Bad Requestが返される")
    void should_return400_when_titleExceeds100Chars() throws Exception {
        String longTitle = "あ".repeat(101);
        TaskCreateRequest request = new TaskCreateRequest(
            longTitle, null, null, null
        );

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("タイトルのみ（必須項目のみ）でタスクを作成できる")
    void should_return201_when_onlyTitleProvided() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(
            "最小限のタスク", null, null, null
        );
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse response = new TaskResponse(
            2L, "最小限のタスク", null, "TODO", "MEDIUM",
            null, now, now
        );
        given(taskService.createTask(any(TaskCreateRequest.class)))
            .willReturn(response);

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("最小限のタスク"))
            .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    // --- カスタムバリデータ ---
    @Test
    @DisplayName("優先度HIGHで期限が未設定の場合、400 Bad Requestが返される")
    void should_return400_when_highPriorityWithoutDueDate() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(
            "緊急タスク", "説明", TaskPriority.HIGH, null
        );

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("優先度LOWで期限が未設定の場合、201 Createdが返される")
    void should_return201_when_lowPriorityWithoutDueDate() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(
            "低優先タスク", null, TaskPriority.LOW, null
        );
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse response = new TaskResponse(
            3L, "低優先タスク", null, "TODO", "LOW", null, now, now
        );
        given(taskService.createTask(any(TaskCreateRequest.class)))
            .willReturn(response);

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());
    }

    // --- PUT ---
    @Test
    @DisplayName("存在するタスクを更新すると、200 OKが返される")
    void should_return200_when_updatingExistingTask() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest(
            "更新後のタスク", "更新後の説明",
            TaskStatus.IN_PROGRESS, TaskPriority.HIGH,
            LocalDate.of(2026, 6, 1)
        );
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse response = new TaskResponse(
            1L, "更新後のタスク", "更新後の説明", "IN_PROGRESS", "HIGH",
            LocalDate.of(2026, 6, 1), now, now
        );
        given(taskService.updateTask(eq(1L), any(TaskUpdateRequest.class)))
            .willReturn(response);

        mockMvc.perform(put("/api/tasks/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("更新後のタスク"))
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("存在しないタスクを更新すると、404 Not Foundが返される")
    void should_return404_when_updatingNonExistentTask() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest(
            "更新", null, null, null, null
        );
        willThrow(new TaskNotFoundException(999L))
            .given(taskService).updateTask(eq(999L), any(TaskUpdateRequest.class));

        mockMvc.perform(put("/api/tasks/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("更新リクエストのタイトルが空の場合、400 Bad Requestが返される")
    void should_return400_when_updateTitleIsBlank() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest(
            "", null, null, null, null
        );

        mockMvc.perform(put("/api/tasks/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    // --- DELETE ---
    @Test
    @DisplayName("存在するタスクを削除すると、204 No Contentが返される")
    void should_return204_when_deletingExistingTask() throws Exception {
        willDoNothing().given(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/tasks/1"))
            .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("存在しないタスクを削除すると、404 Not Foundが返される")
    void should_return404_when_deletingNonExistentTask() throws Exception {
        willThrow(new TaskNotFoundException(999L))
            .given(taskService).deleteTask(999L);

        mockMvc.perform(delete("/api/tasks/999"))
            .andExpect(status().isNotFound());
    }
}
