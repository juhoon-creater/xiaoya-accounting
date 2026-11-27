package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.entity.Reminder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 提醒设置数据访问接口。
 */
@Mapper
public interface ReminderMapper {

    /** 新增提醒，并将数据库生成的主键回填到 reminder.id。 */
    int insert(Reminder reminder);

    /** 查询当前用户的一项未删除提醒。 */
    Reminder selectByIdAndUserId(
            @Param("reminderId") Long reminderId,
            @Param("userId") Long userId
    );

    /**
     * 查询并锁定当前用户的一项提醒。
     *
     * 修改或删除时使用，必须在事务中调用。
     */
    Reminder selectByIdAndUserIdForUpdate(
            @Param("reminderId") Long reminderId,
            @Param("userId") Long userId
    );

    /**
     * 根据状态和提醒类型查询当前用户的未删除提醒。
     *
     * 两个筛选条件都允许为空，分页由 PageHelper 完成。
     */
    List<Reminder> selectPageByCondition(
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("reminderType") String reminderType
    );

    /** 修改当前用户的一项未删除提醒。 */
    int updateByIdAndUserId(Reminder reminder);

    /** 软删除当前用户的一项提醒。 */
    int softDeleteByIdAndUserId(
            @Param("reminderId") Long reminderId,
            @Param("userId") Long userId,
            @Param("deletedAt") LocalDateTime deletedAt
    );
    /**
     * 查询已经达到提醒时间的有效提醒 ID。
     *
     * 定时任务会使用这些 ID，逐条锁定并处理提醒。
     *
     * @param now 当前上海时间
     * @return 当前需要触发的提醒 ID，单次最多返回 100 条
     */
    List<Long> selectDueReminderIds(
            @Param("now") LocalDateTime now
    );
    /**
     * 根据提醒 ID 查询并锁定一条提醒。
     *
     * 仅供后端定时任务使用；定时任务的 ID 来自数据库查询，
     * 不是来自用户请求。
     */
    Reminder selectByIdForUpdate(
            @Param("reminderId") Long reminderId
    );
}