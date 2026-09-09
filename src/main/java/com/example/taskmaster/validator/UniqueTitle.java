package com.example.taskmaster.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = UniqueTitleValidator.class)   // このアノテーションの判定を担当するクラスを指す
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UniqueTitle {
    String message() default "同じタイトルのタスクがすでに登録されています";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
