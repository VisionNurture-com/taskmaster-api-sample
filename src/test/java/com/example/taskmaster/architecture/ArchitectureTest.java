package com.example.taskmaster.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(
    packages = "com.example.taskmaster",
    importOptions = ImportOption.DoNotIncludeTests.class
)
class ArchitectureTest {

    // === レイヤー依存ルール ===

    @ArchTest
    static final ArchRule layer_dependencies_are_respected =
        layeredArchitecture()
            .consideringAllDependencies()
            .layer("Controller").definedBy("..controller..")
            .layer("Service").definedBy("..service..")
            .layer("Repository").definedBy("..repository..")
            .layer("Config").definedBy("..config..")
            .layer("Client").definedBy("..client..")
            // 004: @UniqueTitle が注入を伴うバリデータを指すようになり、
            // validator が Repository を参照する。設計として意図した依存なので層として表す。
            .layer("Validator").definedBy("..validator..")
            .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Config")
            .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service", "Validator")
            .whereLayer("Client").mayOnlyBeAccessedByLayers("Service");

    // === 命名規則 ===

    @ArchTest
    static final ArchRule controllers_should_be_suffixed =
        classes()
            .that().resideInAPackage("..controller..")
            .should().haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule services_should_be_suffixed =
        classes()
            .that().resideInAPackage("..service..")
            .should().haveSimpleNameEndingWith("Service");

    // === アノテーション規則 ===

    @ArchTest
    static final ArchRule services_should_be_annotated =
        classes()
            .that().resideInAPackage("..service..")
            .should().beAnnotatedWith(Service.class);

    @ArchTest
    static final ArchRule controllers_should_be_annotated =
        classes()
            .that().resideInAPackage("..controller..")
            .should().beAnnotatedWith(RestController.class);

    // === 循環依存 ===

    // dto と validator の依存は一方向で、循環しない。
    //   dto.TaskCreateRequest --(@ValidHighPriorityDueDate / implements)--> validator パッケージ
    //   validator.HighPriorityDueDateValidator --(ConstraintValidator<_, PriorityDueDate>)--> validator パッケージ内で完結
    // クロスフィールド検証の対象を dto の具象型ではなく validator 側の PriorityDueDate インターフェースに
    // 取ったため、validator から dto への逆向きの依存が生じない。よって ignoreDependency は要らない。
    @ArchTest
    static final ArchRule no_cycles =
        slices()
            .matching("com.example.taskmaster.(*)..")
            .should().beFreeOfCycles();

    // === カスタムルール ===

    @ArchTest
    static final ArchRule no_transactional_on_controllers =
        noClasses()
            .that().resideInAPackage("..controller..")
            .should().beAnnotatedWith(Transactional.class)
            .because("@Transactional should be on Service layer, not Controller");

    @ArchTest
    static final ArchRule dtos_should_be_records =
        classes()
            .that().resideInAPackage("..dto..")
            .should().beRecords();
}
