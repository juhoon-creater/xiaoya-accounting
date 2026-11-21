-- 第二版为用户表增加个人资料和密码安全字段。
ALTER TABLE users
    ADD COLUMN nickname VARCHAR(50) NULL COMMENT '用户昵称'
        AFTER username,
    ADD COLUMN avatar_url VARCHAR(500) NULL COMMENT '头像访问地址'
        AFTER nickname,
    ADD COLUMN password_updated_at DATETIME(3) NULL COMMENT '最近修改密码时间'
        AFTER password_hash;

-- 为第一版已有用户补齐第二版必填数据。
UPDATE users
SET nickname = username,
    password_updated_at = created_at
WHERE nickname IS NULL
   OR password_updated_at IS NULL;

-- 数据补齐后再设置非空约束。
ALTER TABLE users
    MODIFY COLUMN nickname VARCHAR(50) NOT NULL COMMENT '用户昵称',
    MODIFY COLUMN password_updated_at DATETIME(3) NOT NULL
    COMMENT '最近修改密码时间';