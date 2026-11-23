package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.MonthlyStatisticsResponse;
import com.xiaoya.accounting.dto.MonthlyTrendResponse;

import java.util.List;

/**
 * 统计业务接口，声明统计相关的业务操作。
 */
public interface StatisticsService {

    /**
     * 查询当前登录用户指定月份的收支统计。
     *
     * @param userId 当前登录用户 ID，由已验证的身份信息取得
     * @param month 统计月份，格式为 YYYY-MM
     * @return 月收入、月支出、结余和分类支出统计
     */
    MonthlyStatisticsResponse getMonthlyStatistics(Long userId, String month);
    /**
     * 查询指定月份范围内的月度收支趋势。
     *
     * @param userId 当前登录用户ID
     * @param startMonth 开始月份，格式为YYYY-MM
     * @param endMonth 结束月份，格式为YYYY-MM
     * @return 连续月份趋势，最多12个月
     */
    List<MonthlyTrendResponse> getMonthlyTrend(
            Long userId,
            String startMonth,
            String endMonth
    );
}