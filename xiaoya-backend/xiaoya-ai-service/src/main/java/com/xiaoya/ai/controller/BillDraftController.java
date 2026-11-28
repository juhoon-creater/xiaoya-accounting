package com.xiaoya.ai.controller;

import com.xiaoya.ai.common.ApiResponse;
import com.xiaoya.ai.dto.BillDraftResponse;
import com.xiaoya.ai.dto.TextBillDraftRequest;
import com.xiaoya.ai.exception.AiRequestException;
import com.xiaoya.ai.service.BillDraftService;
import com.xiaoya.ai.validation.AudioUploadValidator;
import java.io.IOException;

import com.xiaoya.ai.validation.ReceiptImageValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * AI 账单草稿接口。
 */
@RestController
@RequestMapping("/ai/bill-drafts")
@RequiredArgsConstructor
public class BillDraftController {

    /** 账单草稿业务服务。 */
    private final BillDraftService billDraftService;
    private final AudioUploadValidator audioUploadValidator;
    /** 小票图片上传校验器。 */
    private final ReceiptImageValidator receiptImageValidator;

    /**
     * 根据用户输入的自然语言生成文字账单草稿。
     *
     * 该接口只返回草稿，不会创建正式账单。
     *
     * @param userId Gateway 验证 Token 后写入的用户 ID
     * @param request 用户输入的文字和日期基准
     * @return 经过后端校验的账单草稿
     */
    @PostMapping("/text")
    public ApiResponse<BillDraftResponse> generateTextDraft(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody TextBillDraftRequest request) {

        BillDraftResponse response =
                billDraftService.generateTextDraft(
                        userId,
                        request
                );

        return ApiResponse.success(response);
    }
    /**
     * 上传语音并生成账单草稿。
     */
    @PostMapping(
            value = "/voice",
            consumes = "multipart/form-data"
    )
    public ApiResponse<BillDraftResponse> generateVoiceDraft(
            @RequestHeader("X-User-Id") Long userId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(
                    value = "referenceDate",
                    required = false
            )
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate referenceDate) {

        audioUploadValidator.validate(file);

        try {
            BillDraftResponse response =
                    billDraftService.generateVoiceDraft(
                            userId,
                            file.getBytes(),
                            file.getOriginalFilename(),
                            file.getContentType(),
                            referenceDate
                    );

            return ApiResponse.success(response);
        } catch (IOException exception) {
            throw AiRequestException.invalidParameter(
                    "无法读取音频文件"
            );
        }
    }
    /**
     * 上传小票图片并生成账单草稿。
     */
    @PostMapping(
            value = "/receipt",
            consumes = "multipart/form-data"
    )
    public ApiResponse<BillDraftResponse> generateReceiptDraft(
            @RequestHeader("X-User-Id") Long userId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(
                    value = "defaultMood",
                    required = false
            )
            String defaultMood) {

        receiptImageValidator.validate(file);

        try {
            BillDraftResponse response =
                    billDraftService.generateReceiptDraft(
                            userId,
                            file.getBytes(),
                            file.getOriginalFilename(),
                            file.getContentType(),
                            defaultMood
                    );

            return ApiResponse.success(response);
        } catch (IOException exception) {
            throw AiRequestException.invalidParameter(
                    "无法读取小票图片"
            );
        }
    }
}