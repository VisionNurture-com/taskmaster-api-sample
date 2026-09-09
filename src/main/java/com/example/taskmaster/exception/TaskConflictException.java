package com.example.taskmaster.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.net.URI;

/**
 * ErrorResponseException を継承する例外。
 * 例外そのものが応答の本文を持つため、@ExceptionHandler を書かなくても
 * RFC 9457 形式の応答が返る。
 */
public class TaskConflictException extends ErrorResponseException {

    public TaskConflictException(String title) {
        super(HttpStatus.CONFLICT, buildProblem(title), null);
    }

    private static ProblemDetail buildProblem(String title) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT, "同じタイトルのタスクがすでにあります: " + title
        );
        problem.setTitle("タスクが重複しています");
        problem.setType(
            URI.create("https://example.com/problems/task-conflict")
        );
        problem.setProperty("errorCode", "TASK_CONFLICT");
        return problem;
    }
}
