package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.dto.AccountingExportFile;
import com.xiaoya.accounting.dto.AccountingExportQueryRequest;
import com.xiaoya.accounting.service.AccountingExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 当前用户记账数据导出接口。
 */
@RestController
@RequestMapping("/exports")
@RequiredArgsConstructor
public class AccountingExportController {

    private final AccountingExportService accountingExportService;

    /**
     * 将当前用户的记账数据导出为ZIP。
     *
     * 成功响应直接返回文件，不使用统一JSON包装。
     */
    @GetMapping(
            value = "/accounting",
            produces = "application/zip"
    )
    public ResponseEntity<byte[]> exportAccountingData(
            @RequestHeader("X-User-Id") Long userId,
            @ModelAttribute
            AccountingExportQueryRequest request) {

        AccountingExportFile exportFile =
                accountingExportService
                        .exportAccountingData(
                                userId,
                                request
                        );

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                "application/zip"
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\""
                                + exportFile.fileName()
                                + "\""
                )
                /*
                 * 财务数据属于敏感内容，
                 * 浏览器和代理服务器不应缓存。
                 */
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .contentLength(
                        exportFile.content().length
                )
                .body(exportFile.content());
    }
}