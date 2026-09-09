package com.example.taskmaster;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.web.server.LocalServerPort;

// REST Assured の共通設定（AbstractIntegrationTest を継承）。
public abstract class AbstractE2ETest extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUpRestAssured() {
        RestAssured.port = port;
        RestAssured.basePath = "/api";
        // セキュリティ導入後、E2E は認証済みクライアントとして動かす。
        // CRUD を行うため ADMIN で preemptive basic 認証する。
        RestAssured.authentication = RestAssured.preemptive().basic("admin", "password");
    }
}
