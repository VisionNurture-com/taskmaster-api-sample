package com.example.taskmaster.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = HighPriorityDueDateValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidHighPriorityDueDate {
    String message() default "優先度がHIGHの場合、期限の設定は必須です";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
