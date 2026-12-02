package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.MonthlyTrendQueryResult;
import com.xiaoya.accounting.dto.MonthlyTrendResponse;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.mapper.StatisticsMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 月度统计业务单元测试。
 *
 * 使用 Mockito 模拟数据库 Mapper，只验证业务计算逻辑，
 * 因此运行测试时不需要启动 MySQL、Eureka、Gateway。
 */
@ExtendWith(MockitoExtension.class)
class StatisticsServiceImplTest {

    /**
     * 模拟数据访问层。
     *
     * 测试过程中不会真正访问数据库。
     */
    @Mock
    private StatisticsMapper statisticsMapper;

    /**
     * 创建被测试的业务实现类，并自动注入模拟的 Mapper。
     */
    @InjectMocks
    private StatisticsServiceImpl statisticsService;

    /**
     * 验证趋势查询会把没有账单的月份补成零。
     */
    @Test
    void shouldFillMissingMonthsWithZero() {
        Long userId = 1L;

        MonthlyTrendQueryResult octoberResult =
                new MonthlyTrendQueryResult();

        octoberResult.setMonth("2026-10");
        octoberResult.setIncome(new BigDecimal("5000.00"));
        octoberResult.setExpense(new BigDecimal("1800.50"));
        octoberResult.setBillCount(12L);

        when(statisticsMapper.selectMonthlyTrend(
                userId,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 12, 1)
        )).thenReturn(List.of(octoberResult));

        List<MonthlyTrendResponse> result =
                statisticsService.getMonthlyTrend(
                        userId,
                        "2026-09",
                        "2026-11"
                );

        assertEquals(3, result.size());

        MonthlyTrendResponse september = result.get(0);
        MonthlyTrendResponse october = result.get(1);
        MonthlyTrendResponse november = result.get(2);

        assertAll(
                () -> assertEquals("2026-09", september.getMonth()),
                () -> assertEquals("0.00", september.getIncome()),
                () -> assertEquals("0.00", september.getExpense()),
                () -> assertEquals("0.00", september.getBalance()),
                () -> assertEquals(0L, september.getBillCount()),

                () -> assertEquals("2026-10", october.getMonth()),
                () -> assertEquals("5000.00", october.getIncome()),
                () -> assertEquals("1800.50", october.getExpense()),
                () -> assertEquals("3199.50", october.getBalance()),
                () -> assertEquals(12L, october.getBillCount()),

                () -> assertEquals("2026-11", november.getMonth()),
                () -> assertEquals("0.00", november.getIncome()),
                () -> assertEquals("0.00", november.getExpense()),
                () -> assertEquals("0.00", november.getBalance()),
                () -> assertEquals(0L, november.getBillCount())
        );

        verify(statisticsMapper).selectMonthlyTrend(
                userId,
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 12, 1)
        );
    }

    /**
     * 验证趋势查询最多只能查询十二个月。
     */
    @Test
    void shouldRejectTrendRangeLongerThanTwelveMonths() {
        Long userId = 1L;

        InvalidParameterException exception =
                assertThrows(
                        InvalidParameterException.class,
                        () -> statisticsService.getMonthlyTrend(
                                userId,
                                "2025-01",
                                "2026-01"
                        )
                );

        assertEquals(
                "趋势查询范围最多为12个月",
                exception.getMessage()
        );

        verify(
                statisticsMapper,
                never()
        ).selectMonthlyTrend(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any()
        );
    }
}