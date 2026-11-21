package com.xiaoya.user.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 头像文件存储服务。
 * 当前使用本地磁盘实现，部署后可以替换为 ECS 磁盘或 OSS 实现。
 */
public interface AvatarStorageService {

    /**
     * 保存用户上传的头像。
     *
     * @param userId 当前登录用户 ID
     * @param file 上传的图片文件
     * @return 前端能够访问的头像地址
     */
    String storeAvatar(Long userId, MultipartFile file);
}