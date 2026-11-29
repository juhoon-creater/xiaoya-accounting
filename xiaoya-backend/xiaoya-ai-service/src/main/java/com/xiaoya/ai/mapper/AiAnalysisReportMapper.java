package com.xiaoya.ai.mapper;

import com.xiaoya.ai.entity.AiAnalysisReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * AI分析报告数据访问接口。
 */
@Mapper
public interface AiAnalysisReportMapper {

    /** 保存报告并回填自增ID。 */
    int insert(AiAnalysisReport report);

    /** 根据requestId查询当前用户已生成的报告。 */
    AiAnalysisReport selectByRequestIdAndUserId(
            @Param("requestId") String requestId,
            @Param("userId") Long userId
    );

    /** 查询当前用户的一份报告详情。 */
    AiAnalysisReport selectByIdAndUserId(
            @Param("reportId") Long reportId,
            @Param("userId") Long userId
    );

    /** 按条件查询当前用户的报告，分页由PageHelper完成。 */
    List<AiAnalysisReport> selectPage(
            @Param("userId") Long userId,
            @Param("reportType") String reportType,
            @Param("periodMonth") LocalDate periodMonth
    );

    /** 物理删除当前用户的一份报告。 */
    int deleteByIdAndUserId(
            @Param("reportId") Long reportId,
            @Param("userId") Long userId
    );
}