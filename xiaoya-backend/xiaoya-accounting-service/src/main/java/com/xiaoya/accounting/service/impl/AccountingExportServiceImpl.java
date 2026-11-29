package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.mapper.AccountingExportMapper;
import com.xiaoya.accounting.service.AccountingExportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 当前用户记账数据导出业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountingExportServiceImpl
        implements AccountingExportService {

    /** 业务日期统一使用上海时区。 */
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    /** ZIP文件名中的日期格式。 */
    private static final DateTimeFormatter FILE_DATE_FORMAT =
            DateTimeFormatter.BASIC_ISO_DATE;

    /** CSV时间字段格式。 */
    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "yyyy-MM-dd HH:mm:ss"
            );

    /** UTF-8 BOM，使Windows Excel正确识别中文。 */
    private static final byte[] UTF_8_BOM = {
            (byte) 0xEF,
            (byte) 0xBB,
            (byte) 0xBF
    };

    private final AccountingExportMapper exportMapper;

    /**
     * 查询当前用户数据并生成ZIP压缩包。
     */
    @Override
    public AccountingExportFile exportAccountingData(
            Long userId,
            AccountingExportQueryRequest request) {

        LocalDate startDate =
                request == null
                        ? null
                        : request.getStartDate();

        LocalDate endDate =
                request == null
                        ? null
                        : request.getEndDate();

        validateDateRange(startDate, endDate);

        /*
         * 预算按月份保存，因此转换为对应月份第一天。
         */
        LocalDate startMonth =
                startDate == null
                        ? null
                        : startDate.withDayOfMonth(1);

        LocalDate endMonth =
                endDate == null
                        ? null
                        : endDate.withDayOfMonth(1);

        List<BillExportRow> bills =
                exportMapper.selectBills(
                        userId,
                        startDate,
                        endDate
                );

        List<BudgetExportRow> budgets =
                exportMapper.selectBudgets(
                        userId,
                        startMonth,
                        endMonth
                );

        List<SavingsGoalExportRow> savingsGoals =
                exportMapper.selectSavingsGoals(
                        userId,
                        startDate,
                        endDate
                );

        List<SavingsRecordExportRow> savingsRecords =
                exportMapper.selectSavingsRecords(
                        userId,
                        startDate,
                        endDate
                );

        byte[] zipContent = createZip(
                bills,
                budgets,
                savingsGoals,
                savingsRecords
        );

        String fileName =
                "xiaoya-export-"
                        + LocalDate.now(ZONE_ID)
                        .format(FILE_DATE_FORMAT)
                        + ".zip";

        log.info(
                "记账数据导出完成，userId={}, startDate={}, endDate={}, "
                        + "billCount={}, budgetCount={}, "
                        + "goalCount={}, recordCount={}",
                userId,
                startDate,
                endDate,
                bills.size(),
                budgets.size(),
                savingsGoals.size(),
                savingsRecords.size()
        );

        return new AccountingExportFile(
                fileName,
                zipContent
        );
    }

    /**
     * 校验日期必须同时提供，且结束日期不能早于开始日期。
     */
    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if ((startDate == null) != (endDate == null)) {
            throw new InvalidParameterException(
                    "startDate和endDate必须同时提供"
            );
        }

        if (startDate != null
                && endDate.isBefore(startDate)) {
            throw new InvalidParameterException(
                    "endDate不能早于startDate"
            );
        }
    }

    /**
     * 生成包含四个CSV文件的ZIP。
     */
    private byte[] createZip(
            List<BillExportRow> bills,
            List<BudgetExportRow> budgets,
            List<SavingsGoalExportRow> savingsGoals,
            List<SavingsRecordExportRow> savingsRecords) {

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        try (ZipOutputStream zipOutputStream =
                     new ZipOutputStream(
                             outputStream,
                             StandardCharsets.UTF_8
                     )) {

            writeCsvEntry(
                    zipOutputStream,
                    "bills.csv",
                    buildBillsCsv(bills)
            );

            writeCsvEntry(
                    zipOutputStream,
                    "budgets.csv",
                    buildBudgetsCsv(budgets)
            );

            writeCsvEntry(
                    zipOutputStream,
                    "savings-goals.csv",
                    buildSavingsGoalsCsv(savingsGoals)
            );

            writeCsvEntry(
                    zipOutputStream,
                    "savings-records.csv",
                    buildSavingsRecordsCsv(savingsRecords)
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "生成记账数据ZIP失败",
                    exception
            );
        }

        return outputStream.toByteArray();
    }

    /**
     * 向ZIP中写入一个带UTF-8 BOM的CSV文件。
     */
    private void writeCsvEntry(
            ZipOutputStream zipOutputStream,
            String fileName,
            String csvContent)
            throws IOException {

        zipOutputStream.putNextEntry(
                new ZipEntry(fileName)
        );

        zipOutputStream.write(UTF_8_BOM);
        zipOutputStream.write(
                csvContent.getBytes(
                        StandardCharsets.UTF_8
                )
        );

        zipOutputStream.closeEntry();
    }

    private String buildBillsCsv(
            List<BillExportRow> rows) {

        StringBuilder csv = new StringBuilder();

        appendRow(
                csv,
                "id",
                "transaction_type",
                "category_id",
                "category_name",
                "amount",
                "transaction_date",
                "remark",
                "mood",
                "source_type",
                "created_at",
                "updated_at"
        );

        for (BillExportRow row : rows) {
            appendRow(
                    csv,
                    row.getId(),
                    row.getTransactionType(),
                    row.getCategoryId(),
                    row.getCategoryName(),
                    formatAmount(row.getAmount()),
                    row.getTransactionDate(),
                    row.getRemark(),
                    row.getMood(),
                    row.getSourceType(),
                    formatDateTime(row.getCreatedAt()),
                    formatDateTime(row.getUpdatedAt())
            );
        }

        return csv.toString();
    }

    private String buildBudgetsCsv(
            List<BudgetExportRow> rows) {

        StringBuilder csv = new StringBuilder();

        appendRow(
                csv,
                "budget_month",
                "total_budget_amount",
                "category_id",
                "category_name",
                "category_budget_amount"
        );

        for (BudgetExportRow row : rows) {
            appendRow(
                    csv,
                    row.getBudgetMonth(),
                    formatAmount(
                            row.getTotalBudgetAmount()
                    ),
                    row.getCategoryId(),
                    row.getCategoryName(),
                    formatAmount(
                            row.getCategoryBudgetAmount()
                    )
            );
        }

        return csv.toString();
    }

    private String buildSavingsGoalsCsv(
            List<SavingsGoalExportRow> rows) {

        StringBuilder csv = new StringBuilder();

        appendRow(
                csv,
                "id",
                "name",
                "target_amount",
                "start_date",
                "target_date",
                "status",
                "remark",
                "completed_at",
                "deleted_at",
                "created_at",
                "updated_at"
        );

        for (SavingsGoalExportRow row : rows) {
            appendRow(
                    csv,
                    row.getId(),
                    row.getName(),
                    formatAmount(row.getTargetAmount()),
                    row.getStartDate(),
                    row.getTargetDate(),
                    row.getStatus(),
                    row.getRemark(),
                    formatDateTime(row.getCompletedAt()),
                    formatDateTime(row.getDeletedAt()),
                    formatDateTime(row.getCreatedAt()),
                    formatDateTime(row.getUpdatedAt())
            );
        }

        return csv.toString();
    }

    private String buildSavingsRecordsCsv(
            List<SavingsRecordExportRow> rows) {

        StringBuilder csv = new StringBuilder();

        appendRow(
                csv,
                "id",
                "goal_id",
                "goal_name",
                "record_type",
                "amount",
                "record_date",
                "remark",
                "created_at",
                "updated_at"
        );

        for (SavingsRecordExportRow row : rows) {
            appendRow(
                    csv,
                    row.getId(),
                    row.getGoalId(),
                    row.getGoalName(),
                    row.getRecordType(),
                    formatAmount(row.getAmount()),
                    row.getRecordDate(),
                    row.getRemark(),
                    formatDateTime(row.getCreatedAt()),
                    formatDateTime(row.getUpdatedAt())
            );
        }

        return csv.toString();
    }

    /**
     * 添加一行CSV，并统一使用CRLF换行。
     */
    private void appendRow(
            StringBuilder csv,
            Object... values) {

        for (int index = 0;
             index < values.length;
             index++) {

            if (index > 0) {
                csv.append(',');
            }

            csv.append(toCsvCell(values[index]));
        }

        csv.append("\r\n");
    }

    /**
     * 转义CSV单元格，并防止表格公式注入。
     */
    private String toCsvCell(Object value) {
        if (value == null) {
            return "\"\"";
        }

        String text = String.valueOf(value);

        /*
         * Excel会把=、+、-、@开头的文本当成公式。
         * 用户备注和目标名称必须按普通文本处理。
         */
        if (!text.isEmpty()
                && "=+-@".indexOf(
                text.charAt(0)) >= 0) {
            text = "'" + text;
        }

        return "\""
                + text.replace("\"", "\"\"")
                + "\"";
    }

    private String formatAmount(
            BigDecimal amount) {

        return amount == null
                ? null
                : amount.setScale(
                2,
                RoundingMode.HALF_UP
        ).toPlainString();
    }

    private String formatDateTime(
            java.time.LocalDateTime dateTime) {

        return dateTime == null
                ? null
                : dateTime.format(DATE_TIME_FORMAT);
    }
}