package com.xiaoya.ai.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.ai.client.AccountingInternalClient;
import com.xiaoya.ai.client.LargeLanguageModelClient;
import com.xiaoya.ai.config.AiModelProperties;
import com.xiaoya.ai.dto.*;
import com.xiaoya.ai.entity.AiAnalysisReport;
import com.xiaoya.ai.enums.AnalysisReportType;
import com.xiaoya.ai.exception.AiModelException;
import com.xiaoya.ai.exception.AiReportNotFoundException;
import com.xiaoya.ai.exception.AiRequestException;
import com.xiaoya.ai.mapper.AiAnalysisReportMapper;
import com.xiaoya.ai.service.AnalysisReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * AI分析报告业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisReportServiceImpl
        implements AnalysisReportService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    /** 当前报告提示词版本。 */
    private static final String PROMPT_VERSION = "v1";

    /** 模型允许返回的风险等级。 */
    private static final Set<String> RISK_LEVELS =
            Set.of("LOW", "MEDIUM", "HIGH");

    /** 模型允许返回的建议优先级。 */
    private static final Set<String> PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH");

    private final AiAnalysisReportMapper reportMapper;
    private final AccountingInternalClient accountingInternalClient;
    private final LargeLanguageModelClient largeLanguageModelClient;
    private final AiModelProperties modelProperties;
    private final ObjectMapper objectMapper;

    /**
     * 读取财务快照、调用模型并保存报告。
     */
    @Override
    public AnalysisReportResponse createReport(
            Long userId,
            AnalysisReportCreateRequest request) {

        String requestId =
                validateRequestId(request.getRequestId());

        /*
         * 首先检查幂等记录。
         * 已存在时不再取数，也不再调用大模型。
         */
        AiAnalysisReport existing =
                reportMapper.selectByRequestIdAndUserId(
                        requestId,
                        userId
                );

        if (existing != null) {
            log.info(
                    "重复生成请求返回已有报告，userId={}, reportId={}",
                    userId,
                    existing.getId()
            );
            return toResponse(existing);
        }

        AnalysisReportType reportType =
                parseReportType(request.getReportType());

        LocalDate periodMonth =
                validateAndParseMonth(
                        reportType,
                        request.getMonth()
                );

        Long savingsGoalId =
                validateSavingsGoalId(
                        reportType,
                        request.getSavingsGoalId()
                );

        InternalAnalysisContextResponse context =
                accountingInternalClient.getAnalysisContext(
                        userId,
                        reportType.name(),
                        periodMonth == null
                                ? null
                                : periodMonth
                                .withDayOfMonth(1)
                                .toString()
                                .substring(0, 7),
                        savingsGoalId
                );

        String dataSnapshot = writeJson(context);

        String modelContent =
                largeLanguageModelClient.generate(
                        buildSystemPrompt(),
                        dataSnapshot
                );

        ModelAnalysisResult modelResult =
                validateModelResult(
                        parseModelResult(modelContent)
                );

        AiAnalysisReport report = new AiAnalysisReport();
        report.setUserId(userId);
        report.setReportType(reportType.name());
        report.setPeriodMonth(periodMonth);
        report.setSavingsGoalId(savingsGoalId);
        report.setDataSnapshot(dataSnapshot);
        report.setAnalysisContent(
                modelResult.analysisContent().trim()
        );
        report.setSuggestions(
                writeJson(modelResult.suggestions())
        );
        report.setRiskLevel(modelResult.riskLevel());
        report.setModelName(modelProperties.getModelName());
        report.setPromptVersion(PROMPT_VERSION);
        report.setRequestId(requestId);

        if (reportMapper.insert(report) != 1) {
            throw new IllegalStateException(
                    "保存AI分析报告失败"
            );
        }

        /*
         * 重新查询是为了取得数据库生成的createdAt等字段。
         */
        AiAnalysisReport saved =
                reportMapper.selectByIdAndUserId(
                        report.getId(),
                        userId
                );

        if (saved == null) {
            throw new IllegalStateException(
                    "报告已保存但无法读取"
            );
        }

        log.info(
                "AI分析报告生成成功，userId={}, reportId={}, reportType={}",
                userId,
                saved.getId(),
                saved.getReportType()
        );

        return toResponse(saved);
    }

    /**
     * 构造严格的财务分析提示词。
     */
    private String buildSystemPrompt() {
        return """
                你是小芽记账的财务分析报告生成助手。
                用户输入是记账服务计算完成的JSON数据快照。

                必须遵守：
                1. 只能依据快照分析，不能编造金额、比例、趋势或目标进度。
                2. 不重新计算历史财务数据。
                3. 建议要具体、简洁、可执行。
                4. riskLevel只能是LOW、MEDIUM或HIGH。
                5. priority只能是LOW、MEDIUM或HIGH。
                6. 只返回JSON，不使用Markdown，不附加解释。

                JSON结构：
                {
                  "analysisContent": "分析正文",
                  "suggestions": [
                    {
                      "type": "SPENDING_CONTROL",
                      "priority": "HIGH",
                      "content": "具体建议"
                    }
                  ],
                  "riskLevel": "MEDIUM"
                }
                """;
    }

    /**
     * 解析模型返回的JSON。
     */
    private ModelAnalysisResult parseModelResult(
            String content) {

        if (!StringUtils.hasText(content)) {
            throw AiModelException.responseInvalid(
                    "AI分析结果为空"
            );
        }

        String json = removeMarkdownCodeBlock(
                content.trim()
        );

        try {
            return objectMapper.readValue(
                    json,
                    ModelAnalysisResult.class
            );
        } catch (JsonProcessingException exception) {
            log.warn("AI分析结果不是合法JSON");

            throw AiModelException.responseInvalid(
                    "AI分析结果格式不正确"
            );
        }
    }

    /**
     * 不信任模型输出，保存前进行完整校验。
     */
    private ModelAnalysisResult validateModelResult(
            ModelAnalysisResult result) {

        if (result == null
                || !StringUtils.hasText(
                result.analysisContent())) {
            throw AiModelException.responseInvalid(
                    "AI分析正文为空"
            );
        }

        if (!RISK_LEVELS.contains(
                result.riskLevel())) {
            throw AiModelException.responseInvalid(
                    "AI风险等级不合法"
            );
        }

        List<AnalysisSuggestionResponse> suggestions =
                result.suggestions() == null
                        ? List.of()
                        : result.suggestions();

        for (AnalysisSuggestionResponse suggestion
                : suggestions) {

            if (suggestion == null
                    || !StringUtils.hasText(
                    suggestion.type())
                    || !StringUtils.hasText(
                    suggestion.content())
                    || !PRIORITIES.contains(
                    suggestion.priority())) {

                throw AiModelException.responseInvalid(
                        "AI建议内容不合法"
                );
            }
        }

        return new ModelAnalysisResult(
                result.analysisContent().trim(),
                List.copyOf(suggestions),
                result.riskLevel()
        );
    }

    private String validateRequestId(String value) {
        if (!StringUtils.hasText(value)) {
            throw AiRequestException.invalidParameter(
                    "requestId不能为空"
            );
        }

        String requestId = value.trim();

        try {
            UUID uuid = UUID.fromString(requestId);

            if (!uuid.toString()
                    .equalsIgnoreCase(requestId)) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw AiRequestException.invalidParameter(
                    "requestId必须是标准UUID"
            );
        }

        return requestId;
    }

    private AnalysisReportType parseReportType(
            String value) {

        try {
            return AnalysisReportType.valueOf(
                    value.trim()
            );
        } catch (RuntimeException exception) {
            throw AiRequestException.invalidParameter(
                    "reportType不合法"
            );
        }
    }

    private LocalDate validateAndParseMonth(
            AnalysisReportType type,
            String month) {

        boolean required =
                type == AnalysisReportType
                        .MONTHLY_CONSUMPTION
                        || type == AnalysisReportType
                        .COMPREHENSIVE;

        if (!required) {
            return null;
        }

        try {
            return java.time.YearMonth
                    .parse(month)
                    .atDay(1);
        } catch (DateTimeParseException
                 | NullPointerException exception) {
            throw AiRequestException.invalidParameter(
                    "该报告类型必须提供格式为YYYY-MM的month"
            );
        }
    }

    private Long validateSavingsGoalId(
            AnalysisReportType type,
            Long savingsGoalId) {

        boolean required =
                type == AnalysisReportType.SAVINGS_GOAL
                        || type == AnalysisReportType.COMPREHENSIVE;

        if (required
                && (savingsGoalId == null
                || savingsGoalId <= 0)) {
            throw AiRequestException.invalidParameter(
                    "该报告类型必须提供合法的savingsGoalId"
            );
        }

        return required ? savingsGoalId : null;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "无法序列化AI报告数据",
                    exception
            );
        }
    }

    /**
     * 将数据库实体转换为列表或生成接口响应。
     */
    private AnalysisReportResponse toResponse(
            AiAnalysisReport report) {

        return new AnalysisReportResponse(
                report.getId(),
                report.getReportType(),
                formatPeriodMonth(report.getPeriodMonth()),
                report.getSavingsGoalId(),
                report.getAnalysisContent(),
                readSuggestions(report.getSuggestions()),
                report.getRiskLevel(),
                report.getModelName(),
                report.getPromptVersion(),
                report.getCreatedAt()
                        .atZone(ZONE_ID)
                        .toOffsetDateTime()
        );
    }

    /**
     * 将数据库实体转换为包含数据快照的详情响应。
     */
    private AnalysisReportDetailResponse toDetailResponse(
            AiAnalysisReport report) {

        try {
            return new AnalysisReportDetailResponse(
                    report.getId(),
                    report.getReportType(),
                    formatPeriodMonth(report.getPeriodMonth()),
                    report.getSavingsGoalId(),
                    report.getAnalysisContent(),
                    readSuggestions(report.getSuggestions()),
                    report.getRiskLevel(),
                    report.getModelName(),
                    report.getPromptVersion(),
                    report.getCreatedAt()
                            .atZone(ZONE_ID)
                            .toOffsetDateTime(),
                    objectMapper.readTree(
                            report.getDataSnapshot()
                    )
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "数据库中的AI数据快照格式不正确",
                    exception
            );
        }
    }

    private List<AnalysisSuggestionResponse> readSuggestions(
            String suggestionsJson) {

        if (!StringUtils.hasText(suggestionsJson)) {
            return List.of();
        }

        try {
            return objectMapper.readValue(
                    suggestionsJson,
                    new TypeReference<>() {
                    }
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "数据库中的AI建议格式不正确",
                    exception
            );
        }
    }

    private String formatPeriodMonth(
            LocalDate periodMonth) {

        return periodMonth == null
                ? null
                : YearMonth.from(periodMonth).toString();
    }

    /**
     * 兼容模型偶尔返回的Markdown代码块。
     */
    private String removeMarkdownCodeBlock(
            String content) {

        if (!content.startsWith("```")) {
            return content;
        }

        int firstLineEnd = content.indexOf('\n');
        int closingFence =
                content.lastIndexOf("```");

        if (firstLineEnd < 0
                || closingFence <= firstLineEnd) {
            return content;
        }

        return content.substring(
                firstLineEnd + 1,
                closingFence
        ).trim();
    }
    /**
     * 分页查询当前用户的报告。
     */
    @Override
    public AnalysisReportPageResponse listReports(
            Long userId,
            AnalysisReportPageQueryRequest request) {

        String reportType = null;

        if (StringUtils.hasText(request.getReportType())) {
            reportType = parseReportType(
                    request.getReportType()
            ).name();
        }

        LocalDate periodMonth = null;

        if (StringUtils.hasText(request.getMonth())) {
            try {
                periodMonth = YearMonth
                        .parse(request.getMonth())
                        .atDay(1);
            } catch (DateTimeParseException exception) {
                throw AiRequestException.invalidParameter(
                        "month格式必须为YYYY-MM"
                );
            }
        }

        /*
         * startPage必须紧挨着需要分页的Mapper查询。
         */
        PageHelper.startPage(
                request.getPage(),
                request.getPageSize()
        );

        List<AiAnalysisReport> reports =
                reportMapper.selectPage(
                        userId,
                        reportType,
                        periodMonth
                );

        PageInfo<AiAnalysisReport> pageInfo =
                new PageInfo<>(reports);

        List<AnalysisReportResponse> rows =
                reports.stream()
                        .map(this::toResponse)
                        .toList();

        log.debug(
                "AI报告分页查询完成，userId={}, page={}, pageSize={}, total={}",
                userId,
                request.getPage(),
                request.getPageSize(),
                pageInfo.getTotal()
        );

        return new AnalysisReportPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 查询当前用户的一份报告详情。
     */
    @Override
    public AnalysisReportDetailResponse getReport(
            Long userId,
            Long reportId) {

        validateReportId(reportId);

        AiAnalysisReport report =
                reportMapper.selectByIdAndUserId(
                        reportId,
                        userId
                );

        if (report == null) {
            log.warn(
                    "查询AI报告失败，报告不存在或无权访问，userId={}, reportId={}",
                    userId,
                    reportId
            );
            throw new AiReportNotFoundException();
        }

        return toDetailResponse(report);
    }

    /**
     * 物理删除当前用户的一份报告。
     */
    @Override
    public void deleteReport(
            Long userId,
            Long reportId) {

        validateReportId(reportId);

        if (reportMapper.deleteByIdAndUserId(
                reportId,
                userId
        ) != 1) {

            log.warn(
                    "删除AI报告失败，报告不存在或无权访问，userId={}, reportId={}",
                    userId,
                    reportId
            );
            throw new AiReportNotFoundException();
        }

        log.info(
                "AI分析报告删除成功，userId={}, reportId={}",
                userId,
                reportId
        );
    }

    private void validateReportId(Long reportId) {
        if (reportId == null || reportId <= 0) {
            throw AiRequestException.invalidParameter(
                    "reportId必须大于0"
            );
        }
    }
}