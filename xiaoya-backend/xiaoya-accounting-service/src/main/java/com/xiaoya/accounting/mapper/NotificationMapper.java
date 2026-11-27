package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用内通知数据访问接口。
 */
@Mapper
public interface NotificationMapper {

    /**
     * 根据已读状态和通知类型查询当前用户的通知。
     *
     * read 和 type 都允许为空，分页由 PageHelper 完成。
     */
    List<Notification> selectPageByCondition(
            @Param("userId") Long userId,
            @Param("read") Boolean read,
            @Param("type") String type
    );

    /** 查询当前用户的一条通知。 */
    Notification selectByIdAndUserId(
            @Param("notificationId") Long notificationId,
            @Param("userId") Long userId
    );

    /** 查询当前用户的未读通知数量。 */
    long countUnread(@Param("userId") Long userId);

    /**
     * 将一条未读通知标记为已读。
     *
     * 已经是已读状态时不会重复更新时间。
     */
    int markReadByIdAndUserId(
            @Param("notificationId") Long notificationId,
            @Param("userId") Long userId,
            @Param("readAt") LocalDateTime readAt
    );

    /**
     * 将当前用户的全部未读通知标记为已读。
     *
     * @return 本次实际更新的数量
     */
    int markAllReadByUserId(
            @Param("userId") Long userId,
            @Param("readAt") LocalDateTime readAt
    );
    /**
     * 保存一条默认未读的应用内通知。
     *
     * 相同用户和 businessKey 已存在时不重复插入。
     *
     * @param notification 待保存的通知
     * @return 新增成功时为 1，重复通知未新增时为 0
     */
    int insertIfAbsent(Notification notification);
}