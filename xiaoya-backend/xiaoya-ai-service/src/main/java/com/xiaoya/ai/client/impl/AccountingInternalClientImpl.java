package com.xiaoya.ai.client.impl;

import com.xiaoya.ai.client.AccountingInternalClient;
import com.xiaoya.ai.common.ApiResponse;
import com.xiaoya.ai.config.InternalServiceProperties;
import com.xiaoya.ai.dto.InternalAnalysisContextResponse;
import com.xiaoya.ai.dto.InternalCategoryResponse;
import com.xiaoya.ai.exception.InternalServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Optional;

/**
 * 通过受保护的内部接口查询记账服务数据。
 */
@Slf4j
@Service
public class AccountingInternalClientImpl
        implements AccountingInternalClient {

    private final RestClient restClient;
    private final String internalToken;

    public AccountingInternalClientImpl(
            @LoadBalanced RestClient.Builder restClientBuilder,
            InternalServiceProperties properties) {

        if (!StringUtils.hasText(properties.getToken())) {
            throw new IllegalStateException(
                    "环境变量 XIAOYA_INTERNAL_SERVICE_TOKEN 未配置"
            );
        }

        this.restClient = restClientBuilder
                .baseUrl(properties.getAccountingBaseUrl())
                .build();
        this.internalToken = properties.getToken();
    }

    @Override
    public List<InternalCategoryResponse> listCategories(
            Long userId,
            String type) {

        try {
            ApiResponse<List<InternalCategoryResponse>> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path(
                                            "/internal/ai-support/categories"
                                    )
                                    .queryParamIfPresent(
                                            "type",
                                            Optional.ofNullable(type)
                                                    .filter(
                                                            StringUtils
                                                                    ::hasText
                                                    )
                                    )
                                    .build())
                            .header(
                                    "X-User-Id",
                                    String.valueOf(userId)
                            )
                            .header(
                                    "X-Internal-Token",
                                    internalToken
                            )
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {
                            });

            if (response == null
                    || !Integer.valueOf(1).equals(response.getCode())
                    || response.getData() == null) {
                throw new InternalServiceException(
                        "记账服务返回的分类数据不完整"
                );
            }

            return response.getData();
        } catch (RestClientResponseException exception) {
            log.error(
                    "记账服务内部接口返回错误，status={}",
                    exception.getStatusCode().value()
            );
            throw new InternalServiceException(
                    "获取用户可用分类失败",
                    exception
            );
        } catch (RestClientException exception) {
            log.error(
                    "无法连接记账服务，exceptionType={}",
                    exception.getClass().getSimpleName()
            );
            throw new InternalServiceException(
                    "无法连接记账服务",
                    exception
            );
        }
    }
    /**
     * 调用记账服务内部接口获取AI分析数据。
     */
    @Override
    public InternalAnalysisContextResponse getAnalysisContext(
            Long userId,
            String reportType,
            String month,
            Long savingsGoalId) {

        try {
            ApiResponse<InternalAnalysisContextResponse> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path(
                                            "/internal/ai-support/analysis-context"
                                    )
                                    .queryParam(
                                            "reportType",
                                            reportType
                                    )
                                    .queryParamIfPresent(
                                            "month",
                                            Optional.ofNullable(month)
                                                    .filter(
                                                            StringUtils
                                                                    ::hasText
                                                    )
                                    )
                                    .queryParamIfPresent(
                                            "savingsGoalId",
                                            Optional.ofNullable(
                                                    savingsGoalId
                                            )
                                    )
                                    .build())
                            .header(
                                    "X-User-Id",
                                    String.valueOf(userId)
                            )
                            .header(
                                    "X-Internal-Token",
                                    internalToken
                            )
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<>() {
                                    }
                            );

            if (response == null
                    || !Integer.valueOf(1).equals(
                    response.getCode())
                    || response.getData() == null) {

                throw new InternalServiceException(
                        "记账服务返回的分析数据不完整"
                );
            }

            log.info(
                    "获取分析数据成功，userId={}, reportType={}, month={}, savingsGoalId={}",
                    userId,
                    reportType,
                    month,
                    savingsGoalId
            );

            return response.getData();
        } catch (RestClientResponseException exception) {
            log.error(
                    "获取分析数据失败，status={}",
                    exception.getStatusCode().value()
            );

            throw new InternalServiceException(
                    "获取财务分析数据失败",
                    exception
            );
        } catch (RestClientException exception) {
            log.error(
                    "无法连接记账服务获取分析数据，exceptionType={}",
                    exception.getClass().getSimpleName()
            );

            throw new InternalServiceException(
                    "无法连接记账服务",
                    exception
            );
        }
    }
}