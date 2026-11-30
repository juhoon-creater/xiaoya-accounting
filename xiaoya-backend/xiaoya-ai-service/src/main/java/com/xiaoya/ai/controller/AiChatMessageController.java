package com.xiaoya.ai.controller;

import com.xiaoya.ai.common.ApiResponse;
import com.xiaoya.ai.dto.ChatMessagePageQueryRequest;
import com.xiaoya.ai.dto.ChatMessagePageResponse;
import com.xiaoya.ai.dto.ChatMessageRoundResponse;
import com.xiaoya.ai.dto.ChatMessageSendRequest;
import com.xiaoya.ai.service.AiChatMessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AI财务助手聊天消息接口。
 */
@RestController
@RequestMapping(
        "/ai/chat/sessions/{sessionId}/messages"
)
@RequiredArgsConstructor
public class AiChatMessageController {

    /** AI聊天消息业务服务。 */
    private final AiChatMessageService chatMessageService;

    /**
     * 分页查询指定会话中的历史消息。
     */
    @GetMapping
    public ApiResponse<ChatMessagePageResponse>
    listMessages(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long sessionId,
            @Valid
            @ModelAttribute
            ChatMessagePageQueryRequest request) {

        return ApiResponse.success(
                chatMessageService.listMessages(
                        userId,
                        sessionId,
                        request
                )
        );
    }

    /**
     * 发送用户问题并生成AI回复。
     */
    @PostMapping
    public ResponseEntity<
            ApiResponse<ChatMessageRoundResponse>>
    sendMessage(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long sessionId,
            @Valid
            @RequestBody ChatMessageSendRequest request) {

        ChatMessageRoundResponse response =
                chatMessageService.sendMessage(
                        userId,
                        sessionId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }
}