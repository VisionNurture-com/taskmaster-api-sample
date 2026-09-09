package com.example.taskmaster.controller;

import com.example.taskmaster.AbstractE2ETest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

// REST Assured による E2E テスト（HTTP 越しに CRUD フローを BDD スタイルで検証する）。
class TaskE2EIT extends AbstractE2ETest {

    @Test
    @DisplayName("GET /api/tasks — タスク一覧をBDDスタイルで検証")
    @Sql("/test-data/tasks.sql")
    void should_returnAllTasks_when_tasksExist() {
        given()
            .log().ifValidationFails()
        .when()
            .get("/tasks")
        .then()
            .statusCode(200)
            .body("size()", equalTo(3))
            .body("[0].title", equalTo("テストタスク1"))
            .body("[0].status", equalTo("TODO"))
            .body("[0].priority", equalTo("HIGH"));
    }

    @Test
    @DisplayName("GET /api/tasks/{id} — 指定IDのタスクを検証")
    @Sql("/test-data/tasks.sql")
    void should_returnTask_when_taskExists() {
        given()
            .pathParam("id", 1)
        .when()
            .get("/tasks/{id}")
        .then()
            .statusCode(200)
            .body("id", equalTo(1))
            .body("title", equalTo("テストタスク1"))
            .body("createdAt", notNullValue());
    }

    @Test
    @DisplayName("GET /api/tasks/{id} — 存在しないIDで404を返す")
    void should_return404_when_taskNotFound() {
        given()
            .pathParam("id", 999)
        .when()
            .get("/tasks/{id}")
        .then()
            .statusCode(404)
            .body("title", equalTo("タスクが見つかりません"));
    }

    @Test
    @DisplayName("POST /api/tasks — タスクを作成して201を返す")
    void should_createTask_when_validRequest() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "title": "E2Eテストタスク",
                    "description": "REST Assuredで作成",
                    "priority": "HIGH",
                    "dueDate": "2099-12-31"
                }
                """)
        .when()
            .post("/tasks")
        .then()
            .statusCode(201)
            .body("title", equalTo("E2Eテストタスク"))
            .body("description", equalTo("REST Assuredで作成"))
            .body("priority", equalTo("HIGH"))
            .body("id", notNullValue())
            .body("createdAt", notNullValue());
    }

    @Test
    @DisplayName("CRUDフルフロー — 作成→取得→更新→削除を一連で実行")
    void should_completeCrudFlow() {
        // 1. CREATE
        int taskId =
            given()
                .contentType(ContentType.JSON)
                .body("""
                    {
                        "title": "フローテスト",
                        "description": "CRUD全操作を検証",
                        "priority": "MEDIUM"
                    }
                    """)
            .when()
                .post("/tasks")
            .then()
                .statusCode(201)
                .body("title", equalTo("フローテスト"))
            .extract()
                .path("id");

        // 2. READ
        given()
            .pathParam("id", taskId)
        .when()
            .get("/tasks/{id}")
        .then()
            .statusCode(200)
            .body("title", equalTo("フローテスト"))
            .body("status", equalTo("TODO"));

        // 3. UPDATE
        given()
            .contentType(ContentType.JSON)
            .pathParam("id", taskId)
            .body("""
                {
                    "title": "更新済みタスク",
                    "description": "ステータスも変更",
                    "status": "IN_PROGRESS",
                    "priority": "HIGH",
                    "dueDate": "2099-12-31"
                }
                """)
        .when()
            .put("/tasks/{id}")
        .then()
            .statusCode(200)
            .body("title", equalTo("更新済みタスク"))
            .body("status", equalTo("IN_PROGRESS"));

        // 4. DELETE
        given()
            .pathParam("id", taskId)
        .when()
            .delete("/tasks/{id}")
        .then()
            .statusCode(204);

        // 5. VERIFY
        given()
            .pathParam("id", taskId)
        .when()
            .get("/tasks/{id}")
        .then()
            .statusCode(404);
    }

    @Test
    @DisplayName("POST /api/tasks — タイトル未入力でRFC 9457エラーを返す")
    void should_returnProblemDetail_when_titleIsBlank() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                    "title": "",
                    "description": "タイトルが空"
                }
                """)
        .when()
            .post("/tasks")
        .then()
            .statusCode(400)
            .body("title", equalTo("入力値が不正です"))
            .body("type", equalTo("https://example.com/problems/validation-error"))
            .body("errors[0].pointer", equalTo("#/title"))
            .body("errors[0].detail", equalTo("タイトルは必須です"));
    }

    @Test
    @DisplayName("PUT /api/tasks/{id} — 存在しないIDでRFC 9457エラーを返す")
    void should_returnProblemDetail_when_updatingNonExistent() {
        given()
            .contentType(ContentType.JSON)
            .pathParam("id", 999)
            .body("""
                {
                    "title": "存在しないタスク"
                }
                """)
        .when()
            .put("/tasks/{id}")
        .then()
            .statusCode(404)
            .body("title", equalTo("タスクが見つかりません"))
            .body("type", equalTo("https://example.com/problems/task-not-found"))
            .body("detail", containsString("ID=999"));
    }
}
