package com.example.taskmaster;

import com.example.taskmaster.repository.TaskRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate; // Spring Boot 4 の新パッケージ
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

// 統合テストの共通ベース。
// ・@ActiveProfiles("test") を付けないと application-test.yml が効かず、実 PostgreSQL のスキーマが作られない。
// ・Spring Boot 4 では @AutoConfigureTestRestTemplate がないと TestRestTemplate Bean が登録されない。
// ・セキュリティ導入後（httpBasic・GET=USER/ADMIN, 書き込み=ADMIN）、統合/E2E テストは認証済み
//   クライアントとして動かす。CRUD を一通り行うため ADMIN で認証する（認可境界 401/403 の検証は
//   @WebMvcTest の TaskSecurityTest が担当）。
// ・Testcontainers の Singleton パターン: @Container/@Testcontainers は各テストクラス終了時に
//   コンテナを停止するため、複数の IT クラスで共有すると次のクラスが停止済みコンテナを参照して
//   Connection refused になる（Testcontainers 公式が警告）。static 初期化子で 1 度だけ起動して全 IT で
//   共有し、停止は Ryuk に委ねる。datasource は @DynamicPropertySource で singleton から配線する。
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureTestRestTemplate
public abstract class AbstractIntegrationTest {

    // Singleton: JVM 寿命中に 1 個だけ。@Container を付けない（付けるとクラスごとに停止される）。
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    static {
        POSTGRES.start(); // 手動 stop しない。Ryuk が JVM 終了時に掃除する。
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        // application-test.yml は H2 をフォールバックに driver-class-name: org.h2.Driver を明示している。
        // url だけ postgres へ上書きすると H2 ドライバで postgres URL に接続して失敗するため、driver も上書きする
        // （旧 @ServiceConnection はドライバ込みで ConnectionDetails を供給していた）。
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private TestRestTemplate template;

    @Autowired
    protected TaskRepository taskRepository;

    // ADMIN 認証済みの TestRestTemplate。各統合テストはこれを使う。
    protected TestRestTemplate restTemplate;

    @BeforeEach
    void authenticateAsAdmin() {
        restTemplate = template.withBasicAuth("admin", "password");
    }

    @AfterEach
    void cleanUp() {
        // @Sql の明示 id(1,2,3) は IDENTITY シーケンスを進めないため、クリーンアップしないと
        // 残存行と後続テストの自動採番 INSERT が id=1 で衝突する。テスト分離のため各テスト後に掃除する
        // （@Sql は BEFORE_TEST_METHOD で走るため、掃除は @AfterEach に置く）。
        taskRepository.deleteAll();
    }
}
