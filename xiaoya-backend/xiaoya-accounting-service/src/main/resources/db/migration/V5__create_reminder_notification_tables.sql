-- 用户设置的续费和固定支出提醒。
CREATE TABLE reminders (
                           id BIGINT NOT NULL AUTO_INCREMENT COMMENT '提醒 ID',
                           user_id BIGINT NOT NULL COMMENT '所属用户 ID',
                           reminder_type VARCHAR(24) NOT NULL
                               COMMENT '提醒类型：RENEWAL、FIXED_EXPENSE',
                           title VARCHAR(100) NOT NULL COMMENT '提醒标题',
                           amount DECIMAL(12, 2) NULL COMMENT '预计支出金额',
                           next_due_date DATE NOT NULL COMMENT '下一次到期或扣费日期',
                           remind_days_before INT NOT NULL DEFAULT 0 COMMENT '提前提醒天数',
                           remind_time TIME NOT NULL DEFAULT '09:00:00' COMMENT '提醒时间',
                           repeat_type VARCHAR(16) NOT NULL DEFAULT 'NONE'
                               COMMENT '重复周期：NONE、WEEKLY、MONTHLY、YEARLY',
                           status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
                               COMMENT '状态：ACTIVE、PAUSED、COMPLETED',
                           remark VARCHAR(500) NULL COMMENT '备注',
                           last_triggered_at DATETIME(3) NULL COMMENT '最近触发时间',
                           deleted_at DATETIME(3) NULL COMMENT '软删除时间',
                           created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
                           updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

                           PRIMARY KEY (id),

                           KEY idx_reminders_user_status
                               (user_id, status, deleted_at),

                           KEY idx_reminders_due
                               (status, next_due_date, deleted_at),

                           CONSTRAINT chk_reminders_type
                               CHECK (reminder_type IN ('RENEWAL', 'FIXED_EXPENSE')),

                           CONSTRAINT chk_reminders_repeat_type
                               CHECK (repeat_type IN ('NONE', 'WEEKLY', 'MONTHLY', 'YEARLY')),

                           CONSTRAINT chk_reminders_status
                               CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED')),

                           CONSTRAINT chk_reminders_amount
                               CHECK (amount IS NULL OR amount > 0),

                           CONSTRAINT chk_reminders_days_before
                               CHECK (remind_days_before >= 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='续费和固定支出提醒';


-- 系统向用户展示的应用内通知。
CREATE TABLE notifications (
                               id BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知 ID',
                               user_id BIGINT NOT NULL COMMENT '接收用户 ID',
                               notification_type VARCHAR(32) NOT NULL COMMENT '通知类型',
                               title VARCHAR(100) NOT NULL COMMENT '通知标题',
                               content VARCHAR(1000) NOT NULL COMMENT '通知内容',
                               related_type VARCHAR(32) NULL COMMENT '关联业务类型',
                               related_id BIGINT NULL COMMENT '关联业务 ID',
                               business_key VARCHAR(128) NOT NULL COMMENT '通知防重复标识',
                               is_read BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已读',
                               read_at DATETIME(3) NULL COMMENT '阅读时间',
                               created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
                               updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

                               PRIMARY KEY (id),

                               UNIQUE KEY uk_notifications_user_business_key
                                   (user_id, business_key),

                               KEY idx_notifications_user_read
                                   (user_id, is_read, created_at, id),

                               CONSTRAINT chk_notifications_type
                                   CHECK (
                                       notification_type IN (
                                                             'REMINDER',
                                                             'BUDGET_WARNING',
                                                             'BUDGET_EXCEEDED',
                                                             'SAVINGS_DUE',
                                                             'SAVINGS_BEHIND',
                                                             'CONSUMPTION_ANOMALY',
                                                             'AI_SUGGESTION'
                                           )
                                       )
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='用户应用内通知';