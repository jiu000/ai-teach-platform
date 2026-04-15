package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.teach.teach.common.RC;
import com.teach.teach.config.RabbitMqConfig;
import com.teach.teach.dto.EmailMsgDTO;
import com.teach.teach.dto.UserDTO.UserRegisterDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.entity.Role;
import com.teach.teach.entity.User;
import com.teach.teach.entity.UserRole;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.UserMapper;
import com.teach.teach.mapper.UserRoleMapper;
import com.teach.teach.mapper.RoleMapper;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.UserDetailsService;
import com.teach.teach.utils.VerificationCodeUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service("userDetailsService")
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RedisTemplate<String,Object> redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    /**
     * 通过用户名加载用户
     *
     * @param username
     * @return
     * @throws UsernameNotFoundException
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername,username);
        User user = userMapper.selectOne(queryWrapper);
        if(user==null){
            throw new UsernameNotFoundException("用户不存在" + username);
        }
        return new SecurityUser(user);
    }

    /**
     * 通过邮箱加载用户
     *
     * @param email
     * @return
     * @throws UsernameNotFoundException
     */
    @Override
    public UserDetails loadUserByEmail(String email) throws UsernameNotFoundException {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, email));
        if (user == null) {
            throw new UsernameNotFoundException("邮箱未注册: " + email);
        }
        return new SecurityUser(user);
    }

    /**
     * 通过短信/手机号登陆
     *
     * @param mobile
     * @return
     * @throws UsernameNotFoundException
     */
    @Override
    public UserDetails loadUserByMobile(String mobile) throws UsernameNotFoundException {
        return null;
    }

    /**
     * 通过第三方登陆
     *
     * @param openId
     * @param provider
     * @return
     * @throws UsernameNotFoundException
     */
    @Override
    public UserDetails loadUserByOpenId(String openId, String provider) throws UsernameNotFoundException {
        return null;
    }

    /**
     * 通过主键id加载用户
     *
     * @param userId
     * @return
     * @throws UsernameNotFoundException
     */
    @Override
    public UserDetails loadUserById(Long userId) throws UsernameNotFoundException {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getId, userId));
        if(user==null){
            throw new UsernameNotFoundException(RC.USER_ACCOUNT_NOT_EXIST.getMessage());
        }
        return new SecurityUser(user);
    }

    /**
     * 检查账号是否被禁用，锁定或过期
     *
     * @param username
     * @throws DisabledException
     * @throws LockedException
     */
    @Override
    public void checkAccountStatus(String username) throws DisabledException, LockedException {
        //检查redis锁定记录
        String lockKey = "auth:lock:" + username;
        if(Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))){
            throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
        }
        //2.检查数据库状态
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername,username));
        if(user!=null && UserStatus.SUSPENDED.equals(user.getStatus())){
            throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
        }
    }

    /**
     * 检查用户密码是否需要强制更新（安全策略）
     *
     * @param username
     * @return
     */
    @Override
    public boolean isPasswordExpired(String username) {
        //1.查询用户
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if(user==null){
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        //2.超时90天视为过期
        if(user.getUpdatedAt() == null){
            return true;
        }
        LocalDateTime passwordExpireThreshold = user.getUpdatedAt().plusDays(30);
        return LocalDateTime.now().isAfter(passwordExpireThreshold);
    }

    /**
     * 针对双因子认证(MFA),验证动态验证码
     *
     * @param username
     * @param code
     */
    @Override
    public void validateMfaCode(String username, String code) {
        // 1.验证参数不能为空
        if (username == null || username.isBlank() || code == null || code.isBlank()) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户名或验证码不能为空");
        }
        //2.从redis中获取MFA验证码
        String mfaCacheKey = "auth:mfa:"+username;
        String cacheCode = (String) redisTemplate.opsForValue().get(mfaCacheKey);
        if(cacheCode==null){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"验证码已过期，请重新获取");
        }
        if(!cacheCode.equals(code)){
            //记录验证失败次数，防止暴力攻击
            String failCountKey = "auth:mfa:fail:" + username;
            Long failCount = redisTemplate.opsForValue().increment(failCountKey);

            //失败次数过多，锁定15分钟
            if(failCount!=null&&failCount>=3){
                String mfaLockKey = "auth:mfa:lock:"+username;
                redisTemplate.opsForValue().set(mfaCacheKey,"locked",15,TimeUnit.MINUTES);
                throw new BusinessException(RC.PARAM_ERROR.getCode(),"验证码失败次数过多，请稍后重试");
            }
            redisTemplate.expire(failCountKey,15,TimeUnit.MINUTES);
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"验证码错误");
        }
        redisTemplate.delete(mfaCacheKey);
        String failCountKey = "auth:mfa:fail:" + username;
        redisTemplate.delete(failCountKey);
    }

    /**
     * 通用验证码发送接口
     *
     * @param email
     * @param type
     */
    @Override
    public void sendVerificationCode(String email, String type) {
        //1.频率限制检查
        String limitKey = "auth:code:limit:" + email;
        if(Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))){
            throw new BusinessException(RC.AI_REVIEW_BUSY);
        }
        //2.生成6位随机验证码
        String code = VerificationCodeUtil.generateVerificationCode();
        log.info("验证码为： "+ code);
        //3.存入redis（有效期5分钟）
        String codeKey = "auth:code:"+type+":" + email;
        redisTemplate.opsForValue().set(codeKey,code,5, TimeUnit.MINUTES);

        //4.设置频率限制键
        redisTemplate.opsForValue().set(limitKey,"1",60,TimeUnit.SECONDS);

        //5.通过RabbitMQ异步发送邮件
        EmailMsgDTO emailMsg = EmailMsgDTO.builder()
                .to(email)
                .subject("AI-教学平台 - 验证码")
                .content(code)
                .type(type)
                .build();
        rabbitTemplate.convertAndSend(RabbitMqConfig.AUTH_EXCHANGE,RabbitMqConfig.EMAIL_ROUTING_KEY,emailMsg);
    }

    /**
     * 注册新用户
     *
     * @param dto
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(UserRegisterDTO dto) {
        //1.验证码校验
        String codeKey = "auth:code:REGISTRATION:" + dto.email();
        String cacheCode = (String) redisTemplate.opsForValue().get(codeKey);
        if(cacheCode==null||!cacheCode.equals(dto.verificationCode())){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"验证码错误或验证码已过期");
        }
        
        //2.两次密码一致性校验
        if(!dto.password().equals(dto.confirmPassword())){
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "两次输入的密码不一致");       
        }

        // 3. 账号唯一性检查
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.username())) > 0) {
            throw new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST);
        }

        //4.邮箱唯一性检验
        if(userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail,dto.email()))>0){
            throw new BusinessException(RC.EMAIL_EXIST);
        }
        
        //4.保存用户
        User user = User
                .builder()
                .username(dto.username())
                .email(dto.email())
                .passwordHash(BCrypt.hashpw(dto.password(),BCrypt.gensalt()))
                .status(UserStatus.ACTIVE)
                .userType(UserType.STUDENT)
                .build();
        userMapper.insert(user);
        
        //5.分配角色
        UserRole userRole = UserRole
                .builder()
                .userId(user.getId())
                .roleId(getDefaultRoleId(user.getUserType()))
                .build();
        
        userRoleMapper.insert(userRole);
        redisTemplate.delete(codeKey);
    }

    /**
     * 获取默认角色ID
     * @param userType
     * @return
     */
    private Long getDefaultRoleId(UserType userType) {
        String roleCode = "ROLE_" + userType.name();
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>()
                .eq(Role::getRoleCode, roleCode));
        if (role == null) {
            throw new BusinessException(RC.SYSTEM_ERROR.getCode(), "默认角色不存在: " + roleCode);
        }
        return role.getId();
    }

    /**
     * 更新用户信息
     * @param userUpdateDTO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(UserUpdateDTO userUpdateDTO) {
        if(userUpdateDTO==null||userUpdateDTO.id()==null){
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID不能为空");
        }
        User existingUser = userMapper.selectById(userUpdateDTO.id());
        if(existingUser==null){
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        // 构建更新对象，只更新非空字段
        User updateUser = new User();
        updateUser.setId(userUpdateDTO.id());


        // 更新头像 URL
        if (userUpdateDTO.avatarUrl() != null && !userUpdateDTO.avatarUrl().isBlank()) {
            updateUser.setAvatarUrl(userUpdateDTO.avatarUrl());
        }

        // 更新电话号码
        if (userUpdateDTO.phone() != null && !userUpdateDTO.phone().isBlank()) {
            updateUser.setPhone(userUpdateDTO.phone());
        }

        // 执行数据库更新
        int result = userMapper.updateById(updateUser);
        if (result == 0) {
            throw new BusinessException(RC.ERROR.getCode(), "用户信息更新失败");
        }

        // 更新 Redis 中缓存的用户权限（若存在）
        String permCacheKey = "auth:perms:" + userUpdateDTO.id();
        redisTemplate.delete(permCacheKey);
    }

    /**
     * 注销/删除用户
     *
     * @param userId
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId) {
        // 参数校验
        if (userId == null || userId <= 0) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID无效");
        }

        // 查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 检查用户是否已删除
        if (user.getDeletedAt() != null) {
            throw new BusinessException(RC.ERROR.getCode(), "用户已被删除");
        }

        // 执行逻辑删除（MyBatis-Plus 会自动处理 deletedAt 字段）
        int result = userMapper.deleteById(userId);
        if (result == 0) {
            throw new BusinessException(RC.ERROR.getCode(), "用户删除失败");
        }

        // 清除所有相关的 Redis 缓存
        String permCacheKey = "auth:perms:" + userId;
        String failCountKey = "auth:fail:count:" + user.getUsername();
        String lockKey = "auth:lock:" + user.getUsername();

        redisTemplate.delete(permCacheKey);
        redisTemplate.delete(failCountKey);
        redisTemplate.delete(lockKey);
    }

    /**
     * 在线修改密码
     *
     * @param oldPassword
     * @param newPassword
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(String oldPassword, String newPassword) {
        // 参数非空校验
        if (oldPassword == null || oldPassword.isBlank() ||
                newPassword == null || newPassword.isBlank()) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "旧密码和新密码不能为空");
        }

        // 新旧密码不能相同
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码不能与旧密码相同");
        }

        // 新密码长度校验（8-100 个字符）
        if (newPassword.length() < 8 || newPassword.length() > 100) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码长度必须在8-100个字符之间");
        }

        // 从 Spring Security 上下文获取当前登录用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        // 从数据库查询用户
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 使用 BCrypt 验证旧密码
        if (!BCrypt.checkpw(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "旧密码错误");
        }

        // 对新密码进行加密
        String newPasswordHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());

        // 更新数据库中的密码
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setPasswordHash(newPasswordHash);

        int result = userMapper.updateById(updateUser);
        if (result == 0) {
            throw new BusinessException(RC.ERROR.getCode(), "密码修改失败");
        }

        // 清除该用户的权限缓存，强制重新加载
        String permCacheKey = "auth:perms:" + user.getId();
        redisTemplate.delete(permCacheKey);

        // 记录密码修改时间到 Redis（可选）
        String passwordChangeKey = "auth:pwd:lastchange:" + username;
        redisTemplate.opsForValue().set(passwordChangeKey, System.currentTimeMillis(), 90, TimeUnit.DAYS);
    }

    /**
     * 找回密码
     *
     * @param email
     * @param code
     * @param newPassword
     */
    @Override
    public void resetPassword(String email, String code, String newPassword,String confirmPassword) {
        // 参数非空校验
        if (email == null || email.isBlank() ||
                code == null || code.isBlank() ||
                newPassword == null || newPassword.isBlank()) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "邮箱、验证码和新密码不能为空");
        }

        // 邮箱格式校验
        if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "邮箱格式不正确");
        }

        // 新密码长度校验
        if (newPassword.length() < 8 || newPassword.length() > 100) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码长度必须在8-100个字符之间");
        }

        //2.两次密码一致性校验
        if(!newPassword.equals(confirmPassword)){
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "两次输入的密码不一致");
        }

        // 从 Redis 中获取找回密码验证码
        String resetCodeKey = "auth:code:FORGOT_PASSWORD:" + email;
        String cachedCode = (String) redisTemplate.opsForValue().get(resetCodeKey);

        // 验证码不存在或已过期
        if (cachedCode == null) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码不存在或已过期，请重新发送");
        }

        // 验证码不匹配
        if (!cachedCode.equals(code)) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码错误");
        }

        // 从数据库查询用户
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, email));
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 检查账号是否被禁用
        if (UserStatus.SUSPENDED.equals(user.getStatus())) {
            throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
        }

        // 对新密码进行加密
        String newPasswordHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());

        // 更新数据库中的密码
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setPasswordHash(newPasswordHash);

        int result = userMapper.updateById(updateUser);
        if (result == 0) {
            throw new BusinessException(RC.ERROR.getCode(), "密码重置失败");
        }

        // 删除 Redis 中的验证码和其他临时数据
        redisTemplate.delete(resetCodeKey);

        // 清除权限缓存
        String permCacheKey = "auth:perms:" + user.getId();
        redisTemplate.delete(permCacheKey);

        // 记录密码修改时间
        String passwordChangeKey = "auth:pwd:lastchange:" + user.getUsername();
        redisTemplate.opsForValue().set(passwordChangeKey, System.currentTimeMillis(), 90, TimeUnit.DAYS);
    }

    /**
     * 管理员强制重置
     *
     * @param userId
     * @param tempPassword
     */
    @Override
    public void resetPasswordByAdmin(Long userId, String tempPassword) {
        // 参数校验
        if (userId == null || userId <= 0) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID无效");
        }

        if (tempPassword == null || tempPassword.isBlank()) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "临时密码不能为空");
        }

        // 验证操作权限（从 Spring Security 上下文获取当前操作员）
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // 查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 临时密码长度校验
        if (tempPassword.length() < 6 || tempPassword.length() > 50) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "临时密码长度必须在6-50个字符之间");
        }

        // 对临时密码进行加密
        String tempPasswordHash = BCrypt.hashpw(tempPassword, BCrypt.gensalt());

        // 更新数据库中的密码
        User updateUser = new User();
        updateUser.setId(userId);
        updateUser.setPasswordHash(tempPasswordHash);

        int result = userMapper.updateById(updateUser);
        if (result == 0) {
            throw new BusinessException(RC.ERROR.getCode(), "密码重置失败");
        }

        // 清除用户的登录状态（强制下线）
        String userTokenKey = "auth:token:" + user.getUsername();
        redisTemplate.delete(userTokenKey);

        // 清除权限缓存
        String permCacheKey = "auth:perms:" + userId;
        redisTemplate.delete(permCacheKey);
//          预留
//         记录管理员操作日志（可选）
//         operationLogService.log(username, "重置用户密码", userId);
    }

    /**
     * 记录登陆失败次数，触发，锁定阈值
     *
     * @param username
     */
    @Override
    public void recordLoginFailure(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        String failKey = "auth:fail:count:" + username;
        Long count = redisTemplate.opsForValue().increment(failKey);
        if(count!=null&&count>=5){
            redisTemplate.opsForValue().set("auth:lock:"+username,"locked",5,TimeUnit.MINUTES);
            redisTemplate.delete(failKey);
        }else if(count!=null){
            redisTemplate.expire(failKey,1,TimeUnit.HOURS);
        }
    }

    /**
     * 登陆成功后重置失败计数
     *
     * @param username
     */
    @Override
    public void resetLoginFailures(String username) {
        if(username==null||username.isBlank()){
            return;
        }
        String failKey = "auth:fail:count:" + username;
        redisTemplate.delete(failKey);

        String lockKey = "auth:lock:" + username;
        redisTemplate.delete(lockKey);
    }

    /**
     * 手动或自动锁定用户
     *
     * @param username
     * @param unlockTime
     */
    @Override
    public void lockUser(String username, LocalDateTime unlockTime) {
        if (username == null || username.isBlank()) {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户名不能为空");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if(user==null){
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        String lockKey = "auth:lock:" + username;
        if(unlockTime==null){
            redisTemplate.opsForValue().set(lockKey,"locked");
        }else{
            long secondsUntilUnlock = ChronoUnit.SECONDS.between(LocalDateTime.now(), unlockTime);
            if(secondsUntilUnlock>0){
                redisTemplate.opsForValue().set(lockKey,"locked",secondsUntilUnlock,TimeUnit.SECONDS);
            }else {
                throw new BusinessException(RC.PARAM_ERROR.getCode(), "解锁时间必须晚于当前时间");
            }
        }

    }

    /**
     * 手动解锁用户(管理员)
     *
     * @param username
     */
    @Override
    public void unlockUser(String username) {
        if(username==null||username.isBlank()){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"用户名不能为空");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if(user==null){
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        //验证权限
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if(authentication==null||!authentication.getAuthorities().stream()
                .anyMatch(a->a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"))){
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
        String lockKey = "auth:lock:"+username;
        String mfaLockKey = "auth:mfa:lock:" + username;

        redisTemplate.delete(lockKey);
        redisTemplate.delete(mfaLockKey);

        String failKey = "auth:fail:count:" + username;
        redisTemplate.delete(failKey);

    }

    /**
     * 根据用户 ID 实时查询并返回最新的角色和权限集合
     *
     * @param userId
     * @return
     */
    @Override
    @SuppressWarnings("unchecked")
    public Collection<? extends GrantedAuthority> loadUserAuthorities(Long userId) {
        String cacheKey = "auth:perms:" + userId;
        
        // 1. 尝试从 Redis 缓存获取
        List<String> perms = (List<String>) redisTemplate.opsForValue().get(cacheKey);
        
        if (perms == null) {
            // 2. 缓存未命中，查询数据库
            perms = userMapper.selectUserPermissions(userId);
            
            // 3. 写入缓存 (有效期 2 小时)
            if (perms != null) {
                redisTemplate.opsForValue().set(cacheKey, perms, 2, TimeUnit.HOURS);
            }
        }

        // 4. 转换为 Spring Security 所需的 GrantedAuthority 集合
        return perms == null ? List.of() : perms.stream()
                .filter(p -> p != null && !p.isBlank())
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }
}
