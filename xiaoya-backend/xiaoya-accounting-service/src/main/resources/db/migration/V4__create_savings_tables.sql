-- 存钱目标。
CREATE TABLE savings_goals (
                               id BIGINT NOT NULL AUTO_INCREMENT COMMENT '目标 ID',
                               user_id BIGINT NOT NULL COMMENT '所属用户 ID',
                               name VARCHAR(100) NOT NULL COMMENT '目标名称',
                               target_amount DECIMAL(12, 2) NOT NULL COMMENT '目标金额',
                               start_date DATE NOT NULL COMMENT '开始日期',
                               target_date DATE NOT NULL COMMENT '计划完成日期',
                               status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
                                   COMMENT '状态：ACTIVE、PAUSED、COMPLETED',
                               remark VARCHAR(500) NULL COMMENT '备注',
                               completed_at DATETIME(3) NULL COMMENT '实际完成时间',
                               deleted_at DATETIME(3) NULL COMMENT '软删除时间',
                               created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
                               updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

                               PRIMARY KEY (id),

                               KEY idx_savings_goals_user_status
                                   (user_id, status, deleted_at),

                               KEY idx_savings_goals_user_target_date
                                   (user_id, target_date),

                               CONSTRAINT chk_savings_goals_target_amount
                                   CHECK (target_amount > 0),

                               CONSTRAINT chk_savings_goals_date
                                   CHECK (target_date >= start_date),

                               CONSTRAINT chk_savings_goals_status
                                   CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='用户存钱目标';


-- 每次存入或取出的记录。
CREATE TABLE savings_records (
                                 id BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
                                 goal_id BIGINT NOT NULL COMMENT '所属存钱目标 ID',
                                 user_id BIGINT NOT NULL COMMENT '所属用户 ID',
                                 record_type VARCHAR(16) NOT NULL
                                     COMMENT '记录类型：DEPOSIT 或 WITHDRAWAL',
                                 amount DECIMAL(12, 2) NOT NULL COMMENT '操作金额',
                                 record_date DATE NOT NULL COMMENT '实际操作日期',
                                 remark VARCHAR(300) NULL COMMENT '备注',
                                 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
                                 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

                                 PRIMARY KEY (id),

                                 KEY idx_savings_records_goal_date
                                     (goal_id, record_date, id),

                                 KEY idx_savings_records_user_date
                                     (user_id, record_date),

                                 CONSTRAINT fk_savings_records_goal
                                     FOREIGN KEY (goal_id)
                                         REFERENCES savings_goals (id),

                                 CONSTRAINT chk_savings_records_type
                                     CHECK (record_type IN ('DEPOSIT', 'WITHDRAWAL')),

                                 CONSTRAINT chk_savings_records_amount
                                     CHECK (amount > 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='存钱目标的存入和取出记录';