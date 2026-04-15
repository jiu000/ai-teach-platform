package com.teach.teach.utils;

import com.teach.teach.common.RC;
import com.teach.teach.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
@Component
public class TokenBlacklistUtil {

    private final RedisTemplate<String,Object> redisTemplate;
    /**
     * Redis Key 前缀
     * 格式：token:blacklist:{token_string}
     */
    private static final String BLACKLIST_PREFIX = "token:blacklist:";

    /**
     * 黑名单标记值
     * 仅用作标记，表示该 token 已被加入黑名单
     */
    private static final String BLACKLISTED_FLAG = "blacklisted";

    public void addToBlacklist(String token,long expirationTime){
        try{
            //参数校验
            if(token==null||token.isEmpty()){
                log.warn("Token 为空，无法加入黑名单");
                throw new IllegalArgumentException("Token 不能为空");
            }
            long now = System.currentTimeMillis();
            long ttlMillis = expirationTime - now;
            if(ttlMillis<=0){
                log.debug("Token 已过期，无需加入黑名单");
                return;
            }

            long ttlSeconds = ttlMillis / 1000;
            String key = BLACKLIST_PREFIX + token;
            // 加入黑名单，设置 TTL
            redisTemplate.opsForValue().set(
                    key,
                    BLACKLISTED_FLAG,
                    ttlSeconds,
                    TimeUnit.SECONDS
            );
            log.info(
                    "Token 已加入黑名单，TTL: {} 秒（约 {} 分钟）",
                    ttlSeconds,
                    ttlSeconds / 60
            );
        }catch (IllegalArgumentException e){
            // 参数异常转换为业务异常
            log.warn("Token 参数验证失败: {}", e.getMessage());
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "Token 参数无效: " + e.getMessage());
        }catch (Exception e){
            // Redis 操作异常不抛出，因为登出不应该因为 Redis 故障而失败
            // 但需要记录日志便于问题排查
            log.error(
                    "将 token 加入黑名单时出错: {}，token 将继续有效直到过期",
                    e.getMessage(),
                    e
            );

            // 不抛异常，允许登出继续进行
            // Redis 故障时，token 仍然会在自然过期时失效
        }
    }

    /**
     * 检查token是否在黑名单中
     * 执行流程：
     * 1. 从 Redis 查询黑名单记录
     * 2. 如果存在返回 true（已加入黑名单）
     * 3. 如果不存在返回 false（未加入黑名单）
     * 4. 如果查询失败，出于安全考虑返回 true（拒绝请求）
     * @param token
     * @return
     */
    public boolean isTokenBlacklisted(String token){
        try{
            //1.参数验证
            if(token==null||token.isEmpty()){
                log.warn("Token 为空，拒绝访问");
                return true;
            }
            //2.构建 Redis key
            String key = BLACKLIST_PREFIX + token;
            // 3.检查 key 是否存在
            Boolean hasKey = redisTemplate.hasKey(key);
            // 4.记录调试信息
            if (hasKey == null) {
                log.warn("检查黑名单时获取到 null 值，key: {}", key);
                return true;  // 安全考虑：拒绝请求
            }

            if (hasKey) {
                log.debug("Token 在黑名单中，已被拒绝");
            }
            return hasKey;
        }catch (Exception e){
            // Redis 操作异常
            log.error(
                    "检查 token 黑名单时出错: {}，出于安全考虑将拒绝访问",
                    e.getMessage(),
                    e
            );

            // 防止因为 Redis 故障导致所有已登出 token 都能继续使用
            return true;
        }
    }

    /**
     * 手动移除 token 黑名单（可选）
     *
     * 使用场景：
     * - 误登出时恢复 token（不推荐）
     * - 系统维护时清理黑名单
     *  todo
     * @param token JWT token 字符串
     * @return true 移除成功，false 黑名单中不存在该 token
     */

    /**
     * 清空所有黑名单记录（仅用于测试或维护）
     *
     * ⚠️ 危险操作：清空后所有已注销的 token 将再次有效
     * 仅用于测试环境或系统维护
        //todo
     */

    /**
     * 获取黑名单中 token 的剩余过期时间
     *
     * @param token JWT token 字符串
     * @return 剩余过期时间（秒），如果不在黑名单返回 -1
     */
    public long getTokenTTL(String token) {
        try {
            String key = BLACKLIST_PREFIX + token;
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);

            if (ttl == null) {
                return -1;
            }

            return ttl;

        } catch (Exception e) {
            log.error("获取 token TTL 时出错: {}", e.getMessage());
            return -1;
        }
    }

}
