-- AI财务助手聊天会话。
CREATE TABLE ai_chat_sessions (
                                  id BIGINT NOT NULL AUTO_INCREMENT
        COMMENT '聊天会话ID',

                                  user_id BIGINT NOT NULL
                                      COMMENT '所属用户ID',

                                  title VARCHAR(100) NOT NULL DEFAULT '新对话'
                                      COMMENT '会话标题',

                                  last_message_at DATETIME(3) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '最近一条消息时间',

                                  created_at DATETIME(3) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',

                                  updated_at DATETIME(3) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3)
        COMMENT '更新时间',

                                  PRIMARY KEY (id),

                                  KEY idx_ai_chat_sessions_user_last_message (
        user_id,
        last_message_at,
        id
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'AI财务助手聊天会话';


-- AI财务助手聊天消息。
CREATE TABLE ai_chat_messages (
                                  id BIGINT NOT NULL AUTO_INCREMENT
        COMMENT '聊天消息ID',

                                  session_id BIGINT NOT NULL
                                      COMMENT '所属聊天会话ID',

                                  user_id BIGINT NOT NULL
                                      COMMENT '所属用户ID',

                                  role VARCHAR(16) NOT NULL
                                      COMMENT '消息角色：USER或ASSISTANT',

                                  content TEXT NOT NULL
                                      COMMENT '用户问题或AI回复',

                                  request_id VARCHAR(64) NOT NULL
                                      COMMENT '本轮请求UUID，用于防止重复调用',

                                  context_month DATE NULL
        COMMENT '本轮分析月份，保存该月第一天',

                                  savings_goal_id BIGINT NULL
        COMMENT '本轮关联的存钱目标ID',

                                  data_snapshot JSON NULL
        COMMENT 'AI回复所依据的财务数据快照',

                                  model_name VARCHAR(100) NULL
        COMMENT '生成AI回复使用的模型名称',

                                  prompt_version VARCHAR(32) NULL
        COMMENT '生成AI回复使用的提示词版本',

                                  created_at DATETIME(3) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '消息创建时间',

                                  PRIMARY KEY (id),

                                  UNIQUE KEY uk_ai_chat_messages_request_role (
                                      user_id,
                                      request_id,
                                      role
                                      ),

                                  KEY idx_ai_chat_messages_session_id (
        session_id,
        id
    ),

                                  KEY idx_ai_chat_messages_user_created (
        user_id,
        created_at,
        id
    ),

                                  CONSTRAINT fk_ai_chat_messages_session
                                      FOREIGN KEY (session_id)
                                          REFERENCES ai_chat_sessions (id)
                                          ON DELETE CASCADE,

                                  CONSTRAINT chk_ai_chat_messages_role
                                      CHECK (role IN ('USER', 'ASSISTANT')),

                                  CONSTRAINT chk_ai_chat_messages_role_fields
                                      CHECK (
                                          (
                                              role = 'USER'
                                                  AND data_snapshot IS NULL
                                                  AND model_name IS NULL
                                                  AND prompt_version IS NULL
                                              )
                                              OR
                                          (
                                              role = 'ASSISTANT'
                                                  AND data_snapshot IS NOT NULL
                                                  AND model_name IS NOT NULL
                                                  AND prompt_version IS NOT NULL
                                              )
                                          )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'AI财务助手聊天消息';