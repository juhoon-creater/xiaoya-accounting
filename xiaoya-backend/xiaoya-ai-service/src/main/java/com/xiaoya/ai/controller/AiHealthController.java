package com.xiaoya.ai.controller;

import com.xiaoya.ai.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 服务健康检查接口。
 */
@RestController
@RequestMapping("/ai")
public class AiHealthController {

    /**
     * 检查 AI 服务是否可以正常接收请求。
     *
     * @return 服务名称和运行状态
     */
    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.success(Map.of(
                "service", "xiaoya-ai-service",
                "status", "UP"
        ));
    }
}