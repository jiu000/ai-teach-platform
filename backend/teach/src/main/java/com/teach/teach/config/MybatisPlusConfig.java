package com.teach.teach.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置中心
 * 职责：统一注册 MP 拦截器链，配置映射器扫描路径
 */
@Configuration
@MapperScan("com.teach.teach.mapper") // 统一指定 Mapper 扫描包，减少启动类配置
public class MybatisPlusConfig {

    /**
     * 核心插件注册
     * 顺序说明：分页插件必须放在最后（拦截器执行顺序），防全表更新通常放在最前
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 1. 防全表更新与删除插件 (安全红线)
        // 针对 update 和 delete 语句，如果不带 where 条件，直接抛出异常
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());

        // 2. 乐观锁插件 (数据安全)
        // 配合实体类字段上的 @Version 注解使用，多用于文章、题目等内容的并发编辑场景
//        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        // 3. 分页插件 (性能优化)
        // 指定数据库类型为 MYSQL，确保自动生成的 Count 语句和 Limit 语句性能最优
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));

        return interceptor;
    }
}
