package com.example.taskmaster.controller;

import com.example.taskmaster.AbstractIntegrationTest;
import com.example.taskmaster.dto.TaskCreateRequest;
import com.example.taskmaster.dto.TaskResponse;
import com.example.taskmaster.dto.TaskUpdateRequest;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// @SpringBootTest による統合テスト（実 PostgreSQL に対し HTTP 越しに CRUD を検証する）。
class TaskIT extends AbstractIntegrationTest {

    @Test
    @DisplayName("GET /api/tasks — タスク一覧を取得できる")
    @Sql("/test-data/tasks.sql")
    void should_returnAllTasks_when_tasksExist() {
        ResponseEntity<List<TaskResponse>> response = restTemplate.exchange(
            "/api/tasks",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<List<TaskResponse>>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(3);
        assertThat(response.getBody().get(0).title()).isEqualTo("テストタスク1");
    }

    @Test
    @DisplayName("GET /api/tasks/{id} — 指定IDのタスクを取得できる")
    @Sql("/test-data/tasks.sql")
    void should_returnTask_when_taskExists() {
        ResponseEntity<TaskResponse> response = restTemplate.getForEntity(
            "/api/tasks/{id}", TaskResponse.class, 1L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo("テストタスク1");
        assertThat(response.getBody().status()).isNotNull();
    }

    @Test
    @DisplayName("GET /api/tasks/{id} — 存在しないIDで404を返す")
    void should_return404_when_taskNotFound() {
        ResponseEntity<String> response = restTemplate.getForEntity(
            "/api/tasks/{id}", String.class, 999L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("POST /api/tasks — タスクを作成して201を返す")
    void should_createTask_when_validRequest() {
        // HIGH 優先度は @ValidHighPriorityDueDate により期限必須。有効な要求は dueDate を持つ
        TaskCreateRequest request = new TaskCreateRequest(
            "新しいタスク", "統合テストで作成", TaskPriority.HIGH, LocalDate.now().plusDays(7)
        );

        ResponseEntity<TaskResponse> response = restTemplate.postForEntity(
            "/api/tasks", request, TaskResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo("新しいタスク");
        assertThat(response.getBody().description()).isEqualTo("統合テストで作成");
        // TaskResponse.priority() は String（enum でなく .name() 文字列）
        assertThat(response.getBody().priority()).isEqualTo("HIGH");
        assertThat(response.getBody().id()).isNotNull();
        assertThat(response.getBody().createdAt()).isNotNull();
    }

    @Test
    @DisplayName("POST /api/tasks — タイトル未入力で400を返す")
    void should_return400_when_titleIsBlank() {
        TaskCreateRequest request = new TaskCreateRequest(
            "", "タイトルが空", null, null
        );

        ResponseEntity<String> response = restTemplate.postForEntity(
            "/api/tasks", request, String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("タイトルは必須です");
    }

    @Test
    @DisplayName("POST → GET — 作成したタスクをGETで取得できる")
    void should_retrieveCreatedTask_when_createdSuccessfully() {
        TaskCreateRequest request = new TaskCreateRequest(
            "作成確認タスク", "POSTしてGETで確認", TaskPriority.MEDIUM, null
        );
        ResponseEntity<TaskResponse> createResponse = restTemplate.postForEntity(
            "/api/tasks", request, TaskResponse.class
        );
        Long createdId = createResponse.getBody().id();

        ResponseEntity<TaskResponse> getResponse = restTemplate.getForEntity(
            "/api/tasks/{id}", TaskResponse.class, createdId
        );

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().title()).isEqualTo("作成確認タスク");
        assertThat(getResponse.getBody().description()).isEqualTo("POSTしてGETで確認");
    }

    @Test
    @DisplayName("PUT /api/tasks/{id} — タスクを更新できる")
    @Sql("/test-data/tasks.sql")
    void should_updateTask_when_validRequest() {
        // HIGH 優先度は期限必須（@ValidHighPriorityDueDate を update にも適用したため dueDate を設定）
        TaskUpdateRequest request = new TaskUpdateRequest(
            "更新後タイトル", "更新後の説明",
            TaskStatus.IN_PROGRESS, TaskPriority.HIGH, LocalDate.now().plusDays(7)
        );
        HttpEntity<TaskUpdateRequest> entity = new HttpEntity<>(request);

        ResponseEntity<TaskResponse> response = restTemplate.exchange(
            "/api/tasks/{id}", HttpMethod.PUT, entity, TaskResponse.class, 1L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo("更新後タイトル");
        // TaskResponse.status() は String
        assertThat(response.getBody().status()).isEqualTo("IN_PROGRESS");
    }

    @Test
    @DisplayName("PUT /api/tasks/{id} — 存在しないIDで404を返す")
    void should_return404_when_updatingNonExistentTask() {
        TaskUpdateRequest request = new TaskUpdateRequest(
            "存在しないタスク", null, null, null, null
        );
        HttpEntity<TaskUpdateRequest> entity = new HttpEntity<>(request);

        ResponseEntity<String> response = restTemplate.exchange(
            "/api/tasks/{id}", HttpMethod.PUT, entity, String.class, 999L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("DELETE /api/tasks/{id} — タスクを削除して204を返す")
    @Sql("/test-data/tasks.sql")
    void should_deleteTask_when_taskExists() {
        ResponseEntity<Void> response = restTemplate.exchange(
            "/api/tasks/{id}", HttpMethod.DELETE, null, Void.class, 1L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> getResponse = restTemplate.getForEntity(
            "/api/tasks/{id}", String.class, 1L
        );
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("DELETE /api/tasks/{id} — 存在しないIDで404を返す")
    void should_return404_when_deletingNonExistentTask() {
        ResponseEntity<String> response = restTemplate.exchange(
            "/api/tasks/{id}", HttpMethod.DELETE, null, String.class, 999L
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
