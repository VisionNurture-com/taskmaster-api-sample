package com.example.taskmaster.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Component
public class NotificationClient {

    private final RestClient restClient;

    public NotificationClient(RestClient.Builder builder,
                              @Value("${notification.api.base-url}") String baseUrl) {
        // 外部 API 呼び出しは必ずタイムアウトを設定する。未設定だと相手が無応答のときスレッドが
        // 待ち続けてハングし得る（接続・読み取りの両方を設定するのが定石）。
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = builder
            .baseUrl(baseUrl)
            .requestFactory(requestFactory)
            .build();
    }

    public void sendNotification(String message) {
        restClient.post()
            .uri("/notifications")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("message", message))
            .retrieve()
            .toBodilessEntity();
    }

    // 応答を読む版。相手が壊れた JSON を返す / フィールドを欠く場合に何が起きるかを
    // 呼び出し側で固定できるようにするため、本文を型へ変換して返す。
    public NotificationReceipt sendAndReadReceipt(String message) {
        return restClient.post()
            .uri("/notifications")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("message", message))
            .retrieve()
            .body(NotificationReceipt.class);
    }
}
