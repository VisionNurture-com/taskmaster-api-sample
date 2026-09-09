-- 共通テストデータ（@Sql で投入する）
-- テストデータ投入前にテーブルをクリーンアップ
DELETE FROM tasks;

INSERT INTO tasks (id, title, description, status, priority, due_date, created_at, updated_at)
VALUES
    (1, 'テストタスク1', 'テスト用の説明1', 'TODO', 'HIGH', '2026-12-31', NOW(), NOW()),
    (2, 'テストタスク2', 'テスト用の説明2', 'IN_PROGRESS', 'MEDIUM', '2026-11-30', NOW(), NOW()),
    (3, 'テストタスク3', NULL, 'DONE', 'LOW', NULL, NOW(), NOW());
