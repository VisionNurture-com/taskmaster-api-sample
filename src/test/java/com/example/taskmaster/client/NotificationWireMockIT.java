package com.example.taskmaster.client;

import com.example.taskmaster.AbstractIntegrationTest;
import com.example.taskmaster.dto.TaskResponse;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

// WireMock で外部通知 API をスタブする統合テスト（実 PostgreSQL + WireMock）。
@EnableWireMock({
    @ConfigureWireMock(
        name = "notification-api",
        baseUrlProperties = "notification.api.base-url"
    )
})
class NotificationWireMockIT extends AbstractIntegrationTest {

    @InjectWireMock("notification-api")
    private WireMockServer wireMock;

    @Test
    @DisplayName("タスク作成時に通知APIが呼ばれる")
    void should_callNotificationApi_when_taskCreated() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(ok()));

        ResponseEntity<TaskResponse> response = restTemplate
            .withBasicAuth("admin", "password")
            .postForEntity("/api/tasks",
                new TestRequest("WireMockテスト", "通知連携テスト"),
                TaskResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        wireMock.verify(postRequestedFor(urlEqualTo("/notifications"))
            .withRequestBody(containing("WireMockテスト")));
    }

    @Test
    @DisplayName("通知APIが500エラーでもタスク作成は成功する")
    void should_createTask_when_notificationApiFails() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(serverError()));

        ResponseEntity<TaskResponse> response = restTemplate
            .withBasicAuth("admin", "password")
            .postForEntity("/api/tasks",
                new TestRequest("エラーテスト", "通知失敗時のテスト"),
                TaskResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().title()).isEqualTo("エラーテスト");
    }

    @Test
    @DisplayName("通知APIがタイムアウトしてもタスク作成は成功する")
    void should_createTask_when_notificationApiTimesOut() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(ok().withFixedDelay(5000)));

        ResponseEntity<TaskResponse> response = restTemplate
            .withBasicAuth("admin", "password")
            .postForEntity("/api/tasks",
                new TestRequest("タイムアウトテスト", "遅延テスト"),
                TaskResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    record TestRequest(String title, String description) {}
}
