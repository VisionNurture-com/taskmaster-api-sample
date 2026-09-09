package com.example.taskmaster.client;

import com.example.taskmaster.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import static org.assertj.core.api.Assertions.assertThat;

// WireMock には SSE の専用機能が無い。text/event-stream の本文をそのまま返すスタブなら作れる。
// RestClient は同期なので、受け取れるのは「完成した 1 つの文字列」であって、
// イベントが 1 件ずつ届く様子ではない。その境界をテストで固定する。
@EnableWireMock({@ConfigureWireMock(name = "sse-api", filesUnderClasspath = "wiremock/sse-api")})
class NotificationSseIT extends AbstractIntegrationTest {

    @InjectWireMock("sse-api")
    private WireMockServer sseApi;

    @Test
    @DisplayName("text/event-stream の本文を RestClient でまとめて受け取れる")
    void should_receiveWholeEventStream_when_usingSyncRestClient() {
        RestClient client = RestClient.builder().baseUrl(sseApi.baseUrl()).build();

        String body = client.get().uri("/events").retrieve().body(String.class);

        assertThat(body).isNotNull();
        // 2 件のイベントが 1 回の応答に含まれる（逐次ではなくまとめて届く）
        assertThat(body).contains("id:1").contains("id:2");
        assertThat(body).contains("event:task-created");
    }
}
