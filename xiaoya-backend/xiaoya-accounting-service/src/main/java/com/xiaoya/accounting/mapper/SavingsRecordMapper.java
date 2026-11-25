package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.entity.SavingsRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 存钱记录数据访问接口。
 */
@Mapper
public interface SavingsRecordMapper {

    /**
     * 新增一条存入或取出记录，并回填数据库主键。
     */
    int insert(SavingsRecord record);

    /**
     * 查询指定目标下属于当前用户的一条记录。
     */
    SavingsRecord selectByIdAndGoalAndUser(
            @Param("recordId") Long recordId,
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );

    /**
     * 分页查询指定目标的存钱记录。
     *
     * SQL 按 record_date DESC、id DESC 排序。
     */
    List<SavingsRecord> selectPageByGoalAndUser(
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );

    /**
     * 汇总目标当前已存金额。
     *
     * 计算公式：存入总额减去取出总额。
     */
    BigDecimal sumSavedAmount(
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );

    /**
     * 修改当前用户指定目标下的一条存钱记录。
     */
    int updateByIdAndGoalAndUser(SavingsRecord record);

    /**
     * 删除当前用户指定目标下的一条存钱记录。
     */
    int deleteByIdAndGoalAndUser(
            @Param("recordId") Long recordId,
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );
}