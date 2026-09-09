package com.example.taskmaster.controller;

import com.example.taskmaster.AbstractIntegrationTest;
import com.example.taskmaster.dto.TaskResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate; // Spring Boot 4 の新パッケージ
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// 認証・認可をフルスタック（実 Basic 認証 → Controller → Service → 実 PostgreSQL）で検証する統合テスト。
// @WithMockUser はモックだが、ここでは InMemoryUserDetailsManager に登録した実ユーザーで認証する。
// 401（未認証）も検証するため、基底の ADMIN 認証済み restTemplate ではなく、未認証の raw クライアントを
// @Autowired で別途注入し、各ロールは withBasicAuth(...) でその都度認証する。
class TaskSecurityIT extends AbstractIntegrationTest {

    // 未認証クライアント（@AutoConfigureTestRestTemplate が登録する素の Bean）。
    // 基底の restTemplate は @BeforeEach で admin 認証済みになるため、401 検証にはこちらを使う。
    @Autowired
    private TestRestTemplate rawRestTemplate;

    @Test
    @DisplayName("未認証のリクエストは401を返す")
    void should_return401_when_notAuthenticated() {
        ResponseEntity<String> response = rawRestTemplate
            .getForEntity("/api/tasks", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Sql("/test-data/tasks.sql")
    @DisplayName("USER認証でGETリクエストが成功する")
    void should_returnTasks_when_authenticatedAsUser() {
        ResponseEntity<List<TaskResponse>> response = rawRestTemplate
            .withBasicAuth("user", "password")
            .exchange("/api/tasks", HttpMethod.GET, null,
                new ParameterizedTypeReference<List<TaskResponse>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    @DisplayName("USERがPOSTすると403を返す")
    void should_return403_when_userCreatesTask() {
        ResponseEntity<String> response = rawRestTemplate
            .withBasicAuth("user", "password")
            .postForEntity("/api/tasks",
                new TaskCreateRequestForTest("テスト", "説明"),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("ADMIN認証でタスクを作成できる")
    void should_createTask_when_authenticatedAsAdmin() {
        ResponseEntity<TaskResponse> response = rawRestTemplate
            .withBasicAuth("admin", "password")
            .postForEntity("/api/tasks",
                new TaskCreateRequestForTest("統合テストタスク", "Security統合テスト"),
                TaskResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo("統合テストタスク");
    }

    // テスト用のリクエストレコード（title / description のみ。本番 DTO と完全一致は不要）。
    record TaskCreateRequestForTest(String title, String description) {}
}
