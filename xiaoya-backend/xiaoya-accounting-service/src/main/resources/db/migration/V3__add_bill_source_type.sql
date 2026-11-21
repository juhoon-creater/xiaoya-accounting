-- 记录账单由哪种方式生成。
ALTER TABLE bills
    ADD COLUMN source_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL'
    COMMENT '账单来源：MANUAL、AI_TEXT、AI_VOICE、AI_RECEIPT'
        AFTER mood,
    ADD CONSTRAINT chk_bills_source_type
        CHECK (
            source_type IN (
                'MANUAL',
                'AI_TEXT',
                'AI_VOICE',
                'AI_RECEIPT'
            )
        );