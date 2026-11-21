-- 系统分类使用 owner_user_id = 0；
-- 用户自定义分类使用实际用户 ID。
ALTER TABLE categories
    ADD COLUMN owner_user_id BIGINT NOT NULL DEFAULT 0
    COMMENT '所属用户 ID；0 表示系统分类'
        AFTER id;

-- 第一版分类均为系统分类，因此保留默认值 0。
-- 唯一规则由“类型 + 名称”调整为“所属用户 + 类型 + 名称”。
ALTER TABLE categories
DROP INDEX uk_categories_type_name,
    ADD UNIQUE KEY uk_categories_owner_type_name
        (owner_user_id, `type`, name),
    ADD KEY idx_categories_owner_type_active
        (owner_user_id, `type`, active, sort_order);

-- 支持按分类查询历史预算。
ALTER TABLE category_budgets
    ADD KEY idx_category_budgets_category_id (category_id);