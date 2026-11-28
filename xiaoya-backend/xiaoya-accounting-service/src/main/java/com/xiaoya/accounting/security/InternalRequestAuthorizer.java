package com.xiaoya.accounting.security;

import com.xiaoya.accounting.exception.InternalAccessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 校验内部服务令牌和用户身份请求头。
 */
@Component
public class InternalRequestAuthorizer {

    /** 配置中的正确内部令牌。 */
    private final byte[] expectedToken;

    public InternalRequestAuthorizer(
            @Value("${xiaoya.internal-service.token}")
            String expectedToken) {
        this.expectedToken =
                expectedToken.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 验证内部调用身份，并解析当前用户 ID。
     *
     * @param userIdHeader Gateway 传入的用户 ID
     * @param actualToken 调用方传入的内部令牌
     * @return 合法用户 ID
     */
    public Long authorize(
            String userIdHeader,
            String actualToken) {

        if (!StringUtils.hasText(actualToken)
                || !MessageDigest.isEqual(
                expectedToken,
                actualToken.getBytes(StandardCharsets.UTF_8))) {
            throw InternalAccessException.forbidden();
        }

        try {
            long userId = Long.parseLong(userIdHeader);

            if (userId <= 0) {
                throw InternalAccessException.unauthorized();
            }

            return userId;
        } catch (NumberFormatException | NullPointerException exception) {
            throw InternalAccessException.unauthorized();
        }
    }
}