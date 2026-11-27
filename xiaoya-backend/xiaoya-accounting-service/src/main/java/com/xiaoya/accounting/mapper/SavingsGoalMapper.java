package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.dto.SavingsAlertQueryResult;
import com.xiaoya.accounting.entity.SavingsGoal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 存钱目标数据访问接口。
 */
@Mapper
public interface SavingsGoalMapper {

    /**
     * 新增存钱目标，并将数据库生成的主键回填到 goal.id。
     */
    int insert(SavingsGoal goal);

    /**
     * 查询当前用户的一项未删除目标。
     *
     * 同时使用目标 ID 和用户 ID，防止读取其他用户的数据。
     */
    SavingsGoal selectByIdAndUserId(
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );

    /**
     * 查询并锁定当前用户的一项未删除目标。
     *
     * 修改存钱记录前锁定目标，可以避免并发操作导致余额计算错误。
     * 必须在事务中调用。
     */
    SavingsGoal selectByIdAndUserIdForUpdate(
            @Param("goalId") Long goalId,
            @Param("userId") Long userId
    );

    /**
     * 按状态查询当前用户的未删除目标。
     *
     * status 为 null 时查询全部状态，分页由 PageHelper 完成。
     */
    List<SavingsGoal> selectPageByStatus(
            @Param("userId") Long userId,
            @Param("status") String status
    );

    /**
     * 修改当前用户的存钱目标。
     */
    int updateByIdAndUserId(SavingsGoal goal);

    /**
     * 软删除当前用户的存钱目标。
     *
     * 只填写 deleted_at，不删除相关存钱记录。
     */
    int softDeleteByIdAndUserId(
            @Param("goalId") Long goalId,
            @Param("userId") Long userId,
            @Param("deletedAt") LocalDateTime deletedAt
    );
    /**
     * 查询需要参与存钱通知检查的进行中目标。
     *
     * 只返回 ACTIVE、未删除且尚未存够的目标。
     *
     * @return 存钱通知候选目标
     */
    List<SavingsAlertQueryResult> selectSavingsAlertCandidates();
}