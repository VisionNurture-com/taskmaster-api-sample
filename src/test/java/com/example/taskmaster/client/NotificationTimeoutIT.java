package com.example.taskmaster.client;

import com.example.taskmaster.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.net.SocketTimeoutException;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 読み取りタイムアウトと接続タイムアウトは、別々の待ち時間である。
// WireMock が再現できるのは読み取り側だけで、接続側は到達不能アドレスを使う。
// 🔴 SimpleClientHttpRequestFactory では両方 SocketTimeoutException になり、
//    型では区別できない。違いはメッセージにしか出ない。
@EnableWireMock({@ConfigureWireMock(name = "slow-api")})
class NotificationTimeoutIT extends AbstractIntegrationTest {

    // RFC 5737 が文書用に予約したアドレス。経路が無いので接続確立の段階で待たされる。
    private static final String UNROUTABLE = "http://192.0.2.1:8080";

    @InjectWireMock("slow-api")
    private WireMockServer slowApi;

    private RestClient clientFor(String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(2));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Test
    @DisplayName("応答が返らないと読み取りタイムアウトになる")
    void should_throwReadTimeout_when_responseIsDelayedBeyondReadTimeout() {
        slowApi.stubFor(get(urlEqualTo("/slow")).willReturn(ok().withFixedDelay(5000)));
        RestClient client = clientFor(slowApi.baseUrl());

        assertThatThrownBy(() -> client.get().uri("/slow").retrieve().body(String.class))
            .isInstanceOf(ResourceAccessException.class)
            .cause()
            .isInstanceOf(SocketTimeoutException.class)
            .hasMessage("Read timed out");
    }

    @Test
    @DisplayName("接続できないと接続タイムアウトになる")
    void should_throwConnectTimeout_when_hostIsUnroutable() {
        RestClient client = clientFor(UNROUTABLE);

        assertThatThrownBy(() -> client.get().uri("/anything").retrieve().body(String.class))
            .isInstanceOf(ResourceAccessException.class)
            .cause()
            .isInstanceOf(SocketTimeoutException.class)
            .hasMessage("Connect timed out");
    }

    @Test
    @DisplayName("接続と読み取りは例外の型では区別できない")
    void should_shareSameExceptionType_when_comparingConnectAndReadTimeout() {
        slowApi.stubFor(get(urlEqualTo("/slow")).willReturn(ok().withFixedDelay(5000)));

        Throwable read = catchCause(() ->
            clientFor(slowApi.baseUrl()).get().uri("/slow").retrieve().body(String.class));
        Throwable connect = catchCause(() ->
            clientFor(UNROUTABLE).get().uri("/anything").retrieve().body(String.class));

        // 型は同じ。分けたいならメッセージを見るしかない
        assertThat(read.getClass()).isEqualTo(connect.getClass());
        assertThat(read.getMessage()).isNotEqualTo(connect.getMessage());
    }

    private Throwable catchCause(Runnable call) {
        try {
            call.run();
            throw new AssertionError("例外が発生しませんでした");
        } catch (ResourceAccessException e) {
            return e.getCause();
        }
    }
}
