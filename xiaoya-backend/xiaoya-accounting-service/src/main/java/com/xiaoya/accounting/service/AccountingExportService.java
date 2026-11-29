package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.AccountingExportFile;
import com.xiaoya.accounting.dto.AccountingExportQueryRequest;

/**
 * 当前用户记账数据导出业务接口。
 */
public interface AccountingExportService {

    /**
     * 生成包含四个CSV文件的ZIP压缩包。
     *
     * @param userId 当前登录用户ID
     * @param request 可选日期范围
     * @return ZIP文件名和二进制内容
     */
    AccountingExportFile exportAccountingData(
            Long userId,
            AccountingExportQueryRequest request
    );
}