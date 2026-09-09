package com.example.taskmaster.validator;

import com.example.taskmaster.entity.TaskPriority;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// PriorityDueDate を実装する全リクエスト（作成・更新）に適用できる共通バリデータ。
public class HighPriorityDueDateValidator
        implements ConstraintValidator<ValidHighPriorityDueDate, PriorityDueDate> {

    @Override
    public boolean isValid(PriorityDueDate request,
                           ConstraintValidatorContext context) {
        if (request == null) {
            return true;  // null チェックは @NotNull の責務
        }
        if (request.priority() != TaskPriority.HIGH || request.dueDate() != null) {
            return true;
        }
        // 既定の違反を止めてから、dueDate に 2 件を紐づける
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                "優先度がHIGHの場合、期限の設定は必須です")
            .addPropertyNode("dueDate")
            .addConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                "期限は本日以降の日付で指定してください")
            .addPropertyNode("dueDate")
            .addConstraintViolation();
        return false;
    }
}
