package com.xiaoya.accounting.dto;

/**
 * 已生成的记账数据导出文件。
 *
 * @param fileName 下载文件名
 * @param content ZIP文件二进制内容
 */
public record AccountingExportFile(
        String fileName,
        byte[] content) {
}