package com.example.taskmaster.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ResponseEntityExceptionHandler を継承すると、Spring MVC が投げる例外
 * （405 や 415 など）の応答にも RFC 9457 形式の本文が付く。
 * 継承しない場合はステータスだけが返り、Content-Type も本文も空になる。
 * ただし type は入らないため、RFC 9457 の既定である about:blank として扱われる。
 * この挙動は GlobalExceptionHandlerTest の 405 / 415 の 2 本で固定している。
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TRACE_HEADER = "X-Request-Id";

    @ExceptionHandler(TaskNotFoundException.class)
    public ProblemDetail handleTaskNotFound(TaskNotFoundException ex,
                                            HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND, ex.getMessage()
        );
        problem.setTitle("タスクが見つかりません");
        problem.setType(
            URI.create("https://example.com/problems/task-not-found")
        );
        problem.setProperty("errorCode", "TASK_NOT_FOUND");
        problem.setProperty("traceId", traceId(request.getHeader(TRACE_HEADER)));
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("入力値が不正です");
        problem.setType(
            URI.create("https://example.com/problems/validation-error")
        );
        problem.setProperty("errorCode", "VALIDATION_FAILED");
        problem.setProperty("traceId", traceId(request.getHeader(TRACE_HEADER)));

        // 違反ごとに 1 要素を持つ配列にする。pointer が場所を示すので、
        // 同じフィールドに 2 件あっても片方が消えない。
        List<Map<String, String>> errors = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(error -> Map.of(
                "detail", String.valueOf(error.getDefaultMessage()),
                "pointer", "#/" + error.getField()
            ))
            .toList();
        problem.setProperty("errors", errors);

        return ResponseEntity.badRequest().body(problem);
    }

    private static String traceId(String fromHeader) {
        return (fromHeader != null && !fromHeader.isBlank())
            ? fromHeader
            : UUID.randomUUID().toString();
    }
}
