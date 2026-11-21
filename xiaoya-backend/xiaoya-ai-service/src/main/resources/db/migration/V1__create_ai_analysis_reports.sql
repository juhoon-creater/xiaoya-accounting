CREATE TABLE ai_analysis_reports (
                                     id BIGINT NOT NULL AUTO_INCREMENT COMMENT '报告 ID',
                                     user_id BIGINT NOT NULL COMMENT '所属用户 ID',
                                     report_type VARCHAR(32) NOT NULL COMMENT '报告类型',
                                     period_month DATE NULL COMMENT '分析月份，保存该月第一天',
                                     savings_goal_id BIGINT NULL COMMENT '关联的存钱目标 ID',
                                     data_snapshot JSON NOT NULL COMMENT '后端计算的分析数据快照',
                                     analysis_content TEXT NOT NULL COMMENT '大模型生成的分析正文',
                                     suggestions JSON NULL COMMENT '结构化建议列表',
                                     risk_level VARCHAR(16) NOT NULL DEFAULT 'LOW' COMMENT '风险等级',
                                     model_name VARCHAR(100) NOT NULL COMMENT '模型名称',
                                     prompt_version VARCHAR(32) NOT NULL COMMENT '提示词版本',
                                     request_id VARCHAR(64) NOT NULL COMMENT 'AI 请求唯一编号',
                                     created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
                                     updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

                                     PRIMARY KEY (id),

                                     UNIQUE KEY uk_ai_reports_request_id (request_id),

                                     KEY idx_ai_reports_user_created
                                         (user_id, created_at, id),

                                     KEY idx_ai_reports_user_type_month
                                         (user_id, report_type, period_month),

                                     CONSTRAINT chk_ai_reports_type
                                         CHECK (
                                             report_type IN (
                                                             'MONTHLY_CONSUMPTION',
                                                             'SAVINGS_GOAL',
                                                             'COMPREHENSIVE'
                                                 )
                                             ),

                                     CONSTRAINT chk_ai_reports_risk_level
                                         CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),

                                     CONSTRAINT chk_ai_reports_monthly_period
                                         CHECK (
                                             report_type <> 'MONTHLY_CONSUMPTION'
                                                 OR period_month IS NOT NULL
                                             ),

                                     CONSTRAINT chk_ai_reports_savings_goal
                                         CHECK (
                                             report_type <> 'SAVINGS_GOAL'
                                                 OR savings_goal_id IS NOT NULL
                                             )
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COMMENT='AI 分析报告';