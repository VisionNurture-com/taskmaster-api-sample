package com.example.taskmaster.client;

import com.example.taskmaster.AbstractIntegrationTest;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

// filesUnderClasspath が「WireMock のファイルルート」を指すのか「mappings ディレクトリ」を指すのかで
// スタブが読み込まれるかどうかが変わることを固定する。
// 指定を誤ってもサーバーは起動し、ログにも失敗は出ない（Serving ... とだけ出る）。
// 気づけるのは「リクエストが 404 で返る」ことだけなので、その 404 をテストで固定しておく。
@EnableWireMock({
    @ConfigureWireMock(name = "root-api", filesUnderClasspath = "wiremock/stubfile-api"),
    @ConfigureWireMock(name = "mappings-api", filesUnderClasspath = "wiremock/stubfile-api/mappings"),
    @ConfigureWireMock(name = "absent-api", filesUnderClasspath = "wiremock/does-not-exist")
})
class StubFileLookupIT extends AbstractIntegrationTest {

    @InjectWireMock("root-api")
    private WireMockServer rootApi;

    @InjectWireMock("mappings-api")
    private WireMockServer mappingsApi;

    @InjectWireMock("absent-api")
    private WireMockServer absentApi;

    @Test
    @DisplayName("ファイルルートを指すとスタブが読み込まれる")
    void should_serveStub_when_pathPointsAtFileRoot() throws Exception {
        assertThat(statusOf(rootApi, "/ping")).isEqualTo(200);
    }

    @Test
    @DisplayName("mappings ディレクトリを直接指すと読み込まれず 404 になる")
    void should_return404_when_pathPointsAtMappingsDirectory() throws Exception {
        assertThat(statusOf(mappingsApi, "/ping")).isEqualTo(404);
    }

    @Test
    @DisplayName("クラスパスに無いパスを指しても起動はするが 404 になる")
    void should_return404_when_pathIsAbsentFromClasspath() throws Exception {
        assertThat(statusOf(absentApi, "/ping")).isEqualTo(404);
    }

    private int statusOf(WireMockServer server, String path) throws Exception {
        HttpResponse<String> res = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create(server.baseUrl() + path)).GET().build(),
            HttpResponse.BodyHandlers.ofString());
        return res.statusCode();
    }
}
