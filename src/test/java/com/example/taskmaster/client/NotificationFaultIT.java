package com.example.taskmaster.client;

import com.example.taskmaster.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestClientException;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 相手が「エラーを返す」以外の壊れ方をしたときに、呼び出し側で何が起きるかを固定する。
// 壊れ方ごとに例外の型が変わるため、握るなら何を握るのかを決めておく必要がある。
@EnableWireMock({
    @ConfigureWireMock(name = "notification-api", baseUrlProperties = "notification.api.base-url")
})
class NotificationFaultIT extends AbstractIntegrationTest {

    @InjectWireMock("notification-api")
    private WireMockServer wireMock;

    @Autowired
    private NotificationClient notificationClient;

    @Test
    @DisplayName("欠けたフィールドは null になり、例外にはならない")
    void should_returnNullField_when_responseOmitsField() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(okJson("{\"receiptId\":\"r-1\"}")));

        NotificationReceipt receipt = notificationClient.sendAndReadReceipt("テスト");

        assertThat(receipt.receiptId()).isEqualTo("r-1");
        // accepted は応答に無い。欠損は例外ではなく null として現れる
        assertThat(receipt.accepted()).isNull();
    }

    @Test
    @DisplayName("壊れた JSON は変換の失敗になる")
    void should_throwConversionError_when_responseBodyIsMalformedJson() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"receiptId\":\"r-1\",")));

        assertThatThrownBy(() -> notificationClient.sendAndReadReceipt("テスト"))
            .isInstanceOf(RestClientException.class);
    }

    @Test
    @DisplayName("接続を切られても、届くのは変換の失敗になる")
    void should_throwConversionError_when_connectionIsResetByPeer() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        assertThatThrownBy(() -> notificationClient.sendAndReadReceipt("テスト"))
            .isInstanceOf(RestClientException.class)
            // Content-Type が付かないため application/octet-stream として扱われ、型へ変換できない
            .hasMessageContaining("application/octet-stream");
    }

    @Test
    @DisplayName("空の応答も変換の失敗になる")
    void should_throwConversionError_when_responseIsEmpty() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse().withFault(Fault.EMPTY_RESPONSE)));

        assertThatThrownBy(() -> notificationClient.sendAndReadReceipt("テスト"))
            .isInstanceOf(RestClientException.class)
            .hasMessageContaining("application/octet-stream");
    }

    // 🔴 壊れ方によっては RestClient の例外階層の外へ出る。
    // ステータス行ごと壊れると、ステータスコードを読む段階で IllegalArgumentException になり、
    // RestClientException では捕まえられない。握るなら Exception で受ける必要がある。
    @Test
    @DisplayName("ゴミを返して切られると、RestClientException では捕まえられない")
    void should_escapeRestClientException_when_responseIsRandomDataThenClose() {
        wireMock.stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse().withFault(Fault.RANDOM_DATA_THEN_CLOSE)));

        assertThatThrownBy(() -> notificationClient.sendAndReadReceipt("テスト"))
            .isNotInstanceOf(RestClientException.class)
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Status code '-1'");
    }
}
