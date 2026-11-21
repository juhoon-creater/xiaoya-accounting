package com.xiaoya.user.service.impl;


import com.xiaoya.user.dto.*;
import com.xiaoya.user.entity.User;
import com.xiaoya.user.exception.InvalidCredentialsException;
import com.xiaoya.user.exception.PasswordChangeException;
import com.xiaoya.user.exception.UserNotFoundException;
import com.xiaoya.user.exception.UsernameAlreadyExistsException;
import com.xiaoya.user.mapper.UserMapper;
import com.xiaoya.user.security.JwtTokenProvider;
import com.xiaoya.user.security.TokenRevocationService;
import com.xiaoya.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 用户业务层实现，负责协调用户校验、密码处理和数据库操作。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationService tokenRevocationService;

    /**
     * 创建用户账号。数据库唯一索引是用户名不重复的最终保障。
     *
     * @param request 前端提交的用户名和密码
     * @return 不包含密码信息的注册结果
     */
    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();

        String nickname = request.getNickname();
        if (nickname == null || nickname.isBlank()) {
            nickname = username;
        } else {
            nickname = nickname.trim();
        }

        long existingUsers = userMapper.countByUsername(username);
        if (existingUsers > 0) {
            throw new UsernameAlreadyExistsException();
        }

        LocalDateTime now = LocalDateTime.now();

        User user = new User();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setAvatarUrl(null);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPasswordUpdatedAt(now);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        try {
            userMapper.insertUser(user);
        } catch (DuplicateKeyException exception) {
            throw new UsernameAlreadyExistsException();
        }

        log.info("用户注册成功，userId={}", user.getId());

        return new RegisterResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getCreatedAt()
        );
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 根据用户名查询用户；不存在时与密码错误使用相同的异常。
        User user = userMapper.selectByUsername(request.getUsername());

        if (user == null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        // 密码验证通过后签发 JWT，并返回与令牌配置一致的有效期。
        String accessToken = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        log.info("用户登录成功，userId={}", user.getId());
        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtTokenProvider.getExpirationSeconds(),
                new LoginResponse.UserInfo(
                        user.getId(),
                        user.getUsername(),
                        user.getNickname(),
                        user.getAvatarUrl()
                )
        );
    }
    /**
     * 查询当前登录用户的公开资料。
     */
    @Override
    public CurrentUserResponse getCurrentUser(Long userId) {
        // userId 来自 Gateway 验证 Token 后设置的请求头。
        User user = userMapper.selectById(userId);

        // Token 有效但用户记录已不存在时，按公共约定返回 404。
        if (user == null) {
            throw new UserNotFoundException();
        }

        log.debug("当前用户资料查询完成，userId={}", userId);

        // 只组装接口允许公开的字段，不直接返回数据库实体。
        return new CurrentUserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getPasswordUpdatedAt(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
    /**
     * 撤销当前访问令牌。
     *
     * @param accessToken 当前请求携带的 Token，不含 Bearer 前缀
     */
    @Override
    public void logout(String accessToken) {
        // 由安全组件计算摘要并写入 Redis，原始 Token 不会被保存或记录到日志。
        tokenRevocationService.revoke(accessToken);
    }
    /**
     * 修改当前用户的昵称和头像地址。
     *
     * @param userId 当前登录用户 ID
     * @param request 待修改的个人资料
     * @return 修改后的完整用户资料
     */
    @Override
    @Transactional
    public CurrentUserResponse updateProfile(
            Long userId,
            UpdateProfileRequest request) {

        // 先确认当前身份对应的用户仍然存在。
        User existingUser = userMapper.selectById(userId);
        if (existingUser == null) {
            log.warn("修改个人资料失败：用户不存在，userId={}", userId);
            throw new UserNotFoundException();
        }

        // 昵称去除首尾空格；头像为 null 时表示恢复默认头像。
        userMapper.updateProfile(
                userId,
                request.getNickname().trim(),
                request.getAvatarUrl(),
                LocalDateTime.now()
        );

        log.info("用户个人资料修改成功，userId={}", userId);

        // 重新读取数据库，确保返回的是最终保存结果。
        return getCurrentUser(userId);
    }
    /**
     * 验证当前密码后，使用 BCrypt 保存新密码哈希。
     */
    @Override
    @Transactional
    public void changePassword(
            Long userId,
            ChangePasswordRequest request) {

        // 只查询修改密码所需的用户 ID 和密码哈希。
        User user = userMapper.selectPasswordById(userId);
        if (user == null) {
            log.warn("修改密码失败：用户不存在，userId={}", userId);
            throw new UserNotFoundException();
        }

        // 原密码不正确时拒绝修改，不记录任何密码内容。
        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPasswordHash())) {

            log.warn("修改密码失败：当前密码错误，userId={}", userId);
            throw new PasswordChangeException(
                    PasswordChangeException.Reason.CURRENT_PASSWORD_INCORRECT,
                    "当前密码不正确"
            );
        }

        // BCrypt每次生成的哈希不同，因此必须使用 matches 判断密码是否相同。
        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPasswordHash())) {

            log.warn("修改密码失败：新密码与当前密码相同，userId={}", userId);
            throw new PasswordChangeException(
                    PasswordChangeException.Reason.SAME_AS_CURRENT,
                    "新密码不能与当前密码相同"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        int affectedRows = userMapper.updatePassword(
                userId,
                passwordEncoder.encode(request.getNewPassword()),
                now,
                now
        );

        if (affectedRows != 1) {
            log.warn("修改密码失败：用户记录未更新，userId={}", userId);
            throw new UserNotFoundException();
        }

        log.info("用户密码修改成功，userId={}", userId);
    }
}
