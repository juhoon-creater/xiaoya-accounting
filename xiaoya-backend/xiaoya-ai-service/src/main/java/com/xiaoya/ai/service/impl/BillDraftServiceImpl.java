package com.xiaoya.ai.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoya.ai.client.AccountingInternalClient;
import com.xiaoya.ai.client.LargeLanguageModelClient;
import com.xiaoya.ai.client.ReceiptOcrClient;
import com.xiaoya.ai.client.SpeechRecognitionClient;
import com.xiaoya.ai.dto.BillDraftResponse;
import com.xiaoya.ai.dto.InternalCategoryResponse;
import com.xiaoya.ai.dto.ModelBillDraftResult;
import com.xiaoya.ai.dto.TextBillDraftRequest;
import com.xiaoya.ai.exception.AiModelException;
import com.xiaoya.ai.exception.AiRequestException;
import com.xiaoya.ai.exception.InternalServiceException;
import com.xiaoya.ai.service.BillDraftService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * AI账单草稿业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillDraftServiceImpl implements BillDraftService {

    /** 业务日期统一使用上海时区。 */
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    /** 账单允许的收支类型。 */
    private static final Set<String> TRANSACTION_TYPES =
            Set.of("EXPENSE", "INCOME");

    /** 接口文档允许的心情值。 */
    private static final Set<String> MOODS =
            Set.of(
                    "开心",
                    "平静",
                    "后悔",
                    "焦虑",
                    "压力",
                    "未知"
            );

    /** 与正式新增账单接口一致的金额格式。 */
    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile(
                    "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$"
            );

    /** 低于该置信度时提醒用户重点检查。 */
    private static final BigDecimal LOW_CONFIDENCE =
            new BigDecimal("0.70");

    private final AccountingInternalClient
            accountingInternalClient;

    private final LargeLanguageModelClient
            largeLanguageModelClient;

    private final SpeechRecognitionClient
            speechRecognitionClient;
    /** 小票图片文字识别客户端。 */
    private final ReceiptOcrClient receiptOcrClient;

    private final ObjectMapper objectMapper;

    /**
     * 根据自然语言生成文字账单草稿。
     */
    @Override
    public BillDraftResponse generateTextDraft(
            Long userId,
            TextBillDraftRequest request) {

        LocalDate referenceDate =
                request.getReferenceDate() == null
                        ? LocalDate.now(ZONE_ID)
                        : request.getReferenceDate();

        return generateDraft(
                userId,
                request.getText().trim(),
                referenceDate,
                "AI_TEXT"
        );
    }

    /**
     * 先把音频识别成文字，再复用文字草稿流程。
     */
    @Override
    public BillDraftResponse generateVoiceDraft(
            Long userId,
            byte[] audioData,
            String fileName,
            String contentType,
            LocalDate referenceDate) {

        LocalDate actualReferenceDate =
                referenceDate == null
                        ? LocalDate.now(ZONE_ID)
                        : referenceDate;

        String recognizedText =
                speechRecognitionClient.transcribe(
                        audioData,
                        fileName,
                        contentType
                );

        if (!StringUtils.hasText(recognizedText)) {
            throw AiRequestException.speechNotRecognized();
        }

        return generateDraft(
                userId,
                recognizedText.trim(),
                actualReferenceDate,
                "AI_VOICE"
        );
    }

    /**
     * 查询分类、调用大模型并校验模型结果。
     *
     * 文字和语音入口复用该方法，仅来源类型不同。
     */
    private BillDraftResponse generateDraft(
            Long userId,
            String recognizedText,
            LocalDate referenceDate,
            String sourceType) {

        // 分类必须来自记账服务，不能允许模型自行编造。
        List<InternalCategoryResponse> categories =
                accountingInternalClient.listCategories(
                        userId,
                        null
                );

        log.info(
                "开始生成AI账单草稿，userId={}, "
                        + "sourceType={}, categoryCount={}",
                userId,
                sourceType,
                categories.size()
        );

        String systemPrompt = buildSystemPrompt(
                referenceDate,
                categories
        );

        String modelContent =
                largeLanguageModelClient.generate(
                        systemPrompt,
                        recognizedText
                );

        ModelBillDraftResult modelResult =
                parseModelResult(modelContent);

        BillDraftResponse response =
                validateAndBuildResponse(
                        modelResult,
                        categories,
                        recognizedText,
                        sourceType
                );

        log.info(
                "AI账单草稿生成完成，userId={}, "
                        + "sourceType={}, missingFieldCount={}",
                userId,
                sourceType,
                response.missingFields().size()
        );

        return response;
    }

    /**
     * 构造提示词，并将当前用户可用分类交给模型。
     */
    private String buildSystemPrompt(
            LocalDate referenceDate,
            List<InternalCategoryResponse> categories) {

        final String categoriesJson;

        try {
            categoriesJson =
                    objectMapper.writeValueAsString(categories);
        } catch (JsonProcessingException exception) {
            throw new InternalServiceException(
                    "无法构造分类上下文",
                    exception
            );
        }

        return """
                你是小芽记账的账单解析助手。
                请把用户描述解析为一条账单草稿。

                当前基准日期：%s

                用户可用分类：
                %s

                必须遵守以下规则：
                1. 只能从上述分类中选择categoryId和categoryName。
                2. transactionType只能是EXPENSE或INCOME。
                3. amount只返回数字字符串，最多两位小数。
                4. transactionDate使用YYYY-MM-DD。
                5. mood只能是：开心、平静、后悔、焦虑、压力、未知。
                6. confidence返回0到1之间的数字字符串。
                7. 无法确定的字段必须返回null，不能编造。
                8. 只返回JSON，不要使用Markdown代码块，不要解释。

                JSON结构：
                {
                  "transactionType": "EXPENSE",
                  "categoryId": 1,
                  "categoryName": "餐饮",
                  "amount": "68.00",
                  "transactionDate": "2026-11-26",
                  "remark": "晚饭",
                  "mood": "开心",
                  "confidence": "0.94",
                  "warnings": []
                }
                """.formatted(
                referenceDate,
                categoriesJson
        );
    }

    /**
     * 将模型返回的JSON文字转换为Java对象。
     */
    private ModelBillDraftResult parseModelResult(
            String modelContent) {

        if (!StringUtils.hasText(modelContent)) {
            throw AiModelException.responseInvalid(
                    "AI返回内容为空"
            );
        }

        String json = removeMarkdownCodeBlock(
                modelContent.trim()
        );

        try {
            ModelBillDraftResult result =
                    objectMapper.readValue(
                            json,
                            ModelBillDraftResult.class
                    );

            if (result == null) {
                throw AiModelException.responseInvalid(
                        "AI返回内容为空"
                );
            }

            return result;
        } catch (JsonProcessingException exception) {
            log.warn("AI返回内容无法解析为账单草稿");

            throw AiModelException.responseInvalid(
                    "AI返回内容无法解析为合法账单草稿"
            );
        }
    }

    /**
     * 校验不可信的模型输出，并生成正式草稿响应。
     */
    private BillDraftResponse validateAndBuildResponse(
            ModelBillDraftResult result,
            List<InternalCategoryResponse> categories,
            String recognizedText,
            String sourceType) {

        List<String> missingFields =
                new ArrayList<>();

        List<String> warnings =
                new ArrayList<>();

        if (result.warnings() != null) {
            warnings.addAll(result.warnings());
        }

        String transactionType =
                normalizeTransactionType(
                        result.transactionType(),
                        missingFields,
                        warnings
                );

        InternalCategoryResponse category =
                findValidCategory(
                        result.categoryId(),
                        transactionType,
                        categories,
                        missingFields,
                        warnings
                );

        String amount = normalizeAmount(
                result.amount(),
                missingFields,
                warnings
        );

        LocalDate transactionDate = parseDate(
                result.transactionDate(),
                missingFields,
                warnings
        );

        String mood = normalizeMood(
                result.mood(),
                warnings
        );

        String confidence = normalizeConfidence(
                result.confidence(),
                warnings
        );

        return new BillDraftResponse(
                transactionType,
                category == null ? null : category.id(),
                category == null ? null : category.name(),
                amount,
                transactionDate,
                result.remark(),
                mood,
                sourceType,
                recognizedText,
                confidence,
                List.copyOf(missingFields),
                List.copyOf(warnings)
        );
    }

    /**
     * 校验收支类型。
     */
    private String normalizeTransactionType(
            String value,
            List<String> missingFields,
            List<String> warnings) {

        if (!StringUtils.hasText(value)
                || !TRANSACTION_TYPES.contains(value)) {
            missingFields.add("transactionType");
            warnings.add("无法确定合法的收支类型");
            return null;
        }

        return value;
    }

    /**
     * 校验分类属于当前用户可用分类，
     * 并且分类类型与账单收支类型一致。
     */
    private InternalCategoryResponse findValidCategory(
            Long categoryId,
            String transactionType,
            List<InternalCategoryResponse> categories,
            List<String> missingFields,
            List<String> warnings) {

        InternalCategoryResponse category =
                categories.stream()
                        .filter(item ->
                                item.id().equals(categoryId))
                        .filter(item ->
                                Boolean.TRUE.equals(
                                        item.active()
                                ))
                        .findFirst()
                        .orElse(null);

        if (category == null
                || transactionType == null
                || !transactionType.equals(
                category.type())) {

            missingFields.add("categoryId");
            warnings.add("AI未能匹配合法分类");
            return null;
        }

        return category;
    }

    /**
     * 校验并规范化金额为两位小数。
     */
    private String normalizeAmount(
            String value,
            List<String> missingFields,
            List<String> warnings) {

        if (!StringUtils.hasText(value)
                || !AMOUNT_PATTERN
                .matcher(value)
                .matches()) {

            missingFields.add("amount");
            warnings.add("金额缺失或格式不正确");
            return null;
        }

        BigDecimal amount =
                new BigDecimal(value);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            missingFields.add("amount");
            warnings.add("金额必须大于0");
            return null;
        }

        return amount.setScale(2).toPlainString();
    }

    /**
     * 解析模型返回的账单日期。
     */
    private LocalDate parseDate(
            String value,
            List<String> missingFields,
            List<String> warnings) {

        if (!StringUtils.hasText(value)) {
            missingFields.add("transactionDate");
            warnings.add("未识别到账单日期");
            return null;
        }

        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            missingFields.add("transactionDate");
            warnings.add("账单日期格式不正确");
            return null;
        }
    }

    /**
     * 校验心情枚举。
     *
     * 心情不是账单必填字段，因此不加入missingFields。
     */
    private String normalizeMood(
            String value,
            List<String> warnings) {

        if (!StringUtils.hasText(value)) {
            return null;
        }

        if (!MOODS.contains(value)) {
            warnings.add(
                    "AI识别的心情不合法，已忽略"
            );
            return null;
        }

        return value;
    }

    /**
     * 校验置信度，并对低置信度结果增加提醒。
     */
    private String normalizeConfidence(
            String value,
            List<String> warnings) {

        try {
            BigDecimal confidence =
                    new BigDecimal(value);

            if (confidence.compareTo(
                    BigDecimal.ZERO) < 0
                    || confidence.compareTo(
                    BigDecimal.ONE) > 0) {
                throw new NumberFormatException();
            }

            if (confidence.compareTo(
                    LOW_CONFIDENCE) < 0) {
                warnings.add(
                        "AI识别置信度较低，请仔细核对"
                );
            }

            return confidence
                    .stripTrailingZeros()
                    .toPlainString();
        } catch (RuntimeException exception) {
            warnings.add(
                    "AI未返回合法置信度，请仔细核对"
            );
            return "0";
        }
    }

    /**
     * 兼容模型偶尔返回的Markdown JSON代码块。
     */
    private String removeMarkdownCodeBlock(
            String content) {

        if (!content.startsWith("```")) {
            return content;
        }

        int firstLineEnd =
                content.indexOf('\n');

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
     * 先识别小票文字，再复用统一账单草稿流程。
     */
    @Override
    public BillDraftResponse generateReceiptDraft(
            Long userId,
            byte[] imageData,
            String fileName,
            String contentType,
            String defaultMood) {

        String actualMood =
                validateDefaultMood(defaultMood);

        String recognizedText =
                receiptOcrClient.recognize(
                        imageData,
                        fileName,
                        contentType
                );

        if (!StringUtils.hasText(recognizedText)) {
            throw AiRequestException.invalidParameter(
                    "无法识别小票内容"
            );
        }

        BillDraftResponse draft = generateDraft(
                userId,
                recognizedText.trim(),
                LocalDate.now(ZONE_ID),
                "AI_RECEIPT"
        );

        /*
         * 小票本身不能识别用户心情，
         * 因此必须使用用户预选值，不能采用模型猜测值。
         */
        return new BillDraftResponse(
                draft.transactionType(),
                draft.categoryId(),
                draft.categoryName(),
                draft.amount(),
                draft.transactionDate(),
                draft.remark(),
                actualMood,
                draft.sourceType(),
                draft.recognizedText(),
                draft.confidence(),
                draft.missingFields(),
                draft.warnings()
        );
    }
    /**
     * 校验小票接口中用户预选的心情。
     */
    private String validateDefaultMood(String defaultMood) {
        if (!StringUtils.hasText(defaultMood)) {
            return null;
        }

        String normalizedMood = defaultMood.trim();

        if (!MOODS.contains(normalizedMood)) {
            throw AiRequestException.invalidParameter(
                    "defaultMood必须是合法的心情值"
            );
        }

        return normalizedMood;
    }
}