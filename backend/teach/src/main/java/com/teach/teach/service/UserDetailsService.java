package com.teach.teach.service;

import com.teach.teach.dto.UserDTO.UserRegisterDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.LocalDateTime;
import java.util.Collection;

public interface UserDetailsService extends org.springframework.security.core.userdetails.UserDetailsService {

    //用户认证服务 (UserDetailsService) 及扩展安全服务接口方法定义

    /**
     * 通过用户名加载用户
     * @param username
     * @return
     * @throws UsernameNotFoundException
     */
    UserDetails loadUserByUsername(String username)throws UsernameNotFoundException;

    /**
     * 通过邮箱加载用户
     * @param email
     * @return
     * @throws UsernameNotFoundException
     */
    UserDetails loadUserByEmail(String email)throws UsernameNotFoundException;

    /**
     * 通过短信/手机号登陆
     * @param mobile
     * @return
     * @throws UsernameNotFoundException
     */
    UserDetails loadUserByMobile(String mobile) throws UsernameNotFoundException;

    /**
     * 通过第三方登陆
     * @param openId
     * @param provider
     * @return
     * @throws UsernameNotFoundException
     */
    UserDetails loadUserByOpenId(String openId,String provider) throws UsernameNotFoundException;

    /**
     * 通过主键id加载用户
     * @param userId
     * @return
     * @throws UsernameNotFoundException
     */
    UserDetails loadUserById(Long userId) throws UsernameNotFoundException;

    // 账号安全状态校验 (Security Status Checks)

    /**
     * 检查账号是否被禁用，锁定或过期
     * @param username
     * @throws DisabledException
     * @throws LockedException
     */
    void checkAccountStatus(String username)throws DisabledException, LockedException;

    /**
     * 检查用户密码是否需要强制更新（安全策略）
     * @param username
     * @return
     */
    boolean isPasswordExpired(String username);

    /**
     * 针对双因子认证(MFA),验证动态验证码
     * @param username
     * @param code
     */
    void validateMfaCode(String username,String code);

    /**
     * 通用验证码发送接口
     * @param email
     * @param type
     */
    void sendVerificationCode(String email,String type);

    /**
     * 注册新用户
     * @param userRegisterDTO
     */
    void register(UserRegisterDTO userRegisterDTO);

    /**
     * 更新用户信息
     * @param userUpdateDTO
     */
    void updateUser(UserUpdateDTO userUpdateDTO);

    /**
     * 注销/删除用户
     * @param userId
     */
    void deleteUser(Long userId);

    /**
     * 在线修改密码
     * @param oldPassword
     * @param newPassword
     */
    void changePassword(String oldPassword,String newPassword);

    /**
     * 找回密码
     * @param email
     * @param code
     * @param newPassword
     */
    void resetPassword(String email,String code,String newPassword,String confirmPassword);

    /**
     * 管理员强制重置
     * @param userId
     * @param tempPassword
     */
    void resetPasswordByAdmin(Long userId,String tempPassword);

    //登录保护与锁定逻辑 (Login Protection)

    /**
     * 记录登陆失败次数，触发，锁定阈值
     * @param username
     */
    void recordLoginFailure(String username);

    /**
     * 登陆成功后重置失败计数
     * @param username
     */
    void resetLoginFailures(String username);

    /**
     * 手动或自动锁定用户
     * @param username
     * @param unlockTime
     */
    void lockUser(String username, LocalDateTime unlockTime);

    /**
     * 手动解锁用户
     * @param username
     */
    void unlockUser(String username);


    //权限与角色动态加载 (Dynamic Authorization)

    /**
     * 根据用户 ID 实时查询并返回最新的角色和权限集合
     * @param userId
     * @return
     */
    Collection<? extends GrantedAuthority> loadUserAuthorities(Long userId);
}
