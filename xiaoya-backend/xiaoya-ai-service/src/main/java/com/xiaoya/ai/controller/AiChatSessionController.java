package com.xiaoya.ai.controller;

import com.xiaoya.ai.common.ApiResponse;
import com.xiaoya.ai.dto.ChatSessionCreateRequest;
import com.xiaoya.ai.dto.ChatSessionPageQueryRequest;
import com.xiaoya.ai.dto.ChatSessionPageResponse;
import com.xiaoya.ai.dto.ChatSessionResponse;
import com.xiaoya.ai.service.AiChatSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AI财务助手聊天会话接口。
 */
@RestController
@RequestMapping("/ai/chat/sessions")
@RequiredArgsConstructor
public class AiChatSessionController {

    /** AI聊天会话业务服务。 */
    private final AiChatSessionService chatSessionService;

    /**
     * 创建一个新的聊天会话。
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ChatSessionResponse>>
    createSession(
            @RequestHeader("X-User-Id") Long userId,
            @Valid
            @RequestBody ChatSessionCreateRequest request) {

        ChatSessionResponse response =
                chatSessionService.createSession(
                        userId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    /**
     * 分页查询当前用户的聊天会话。
     */
    @GetMapping
    public ApiResponse<ChatSessionPageResponse> listSessions(
            @RequestHeader("X-User-Id") Long userId,
            @Valid
            @ModelAttribute
            ChatSessionPageQueryRequest request) {

        return ApiResponse.success(
                chatSessionService.listSessions(
                        userId,
                        request
                )
        );
    }

    /**
     * 删除当前用户的一项聊天会话。
     */
    @DeleteMapping("/{sessionId}")
    public ApiResponse<Void> deleteSession(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long sessionId) {

        chatSessionService.deleteSession(
                userId,
                sessionId
        );

        return ApiResponse.success(null);
    }
}