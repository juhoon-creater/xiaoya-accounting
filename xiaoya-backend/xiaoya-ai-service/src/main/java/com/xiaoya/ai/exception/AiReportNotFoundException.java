package com.xiaoya.ai.exception;

/**
 * 报告不存在或不属于当前用户时抛出。
 */
public class AiReportNotFoundException
        extends RuntimeException {

    public AiReportNotFoundException() {
        super("AI分析报告不存在或无权访问");
    }
}