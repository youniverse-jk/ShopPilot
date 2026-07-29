package com.shoppilot.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Controller 骨架阶段的 HTTP 安全配置。
 *
 * <p>当前 HTTP Basic 仅用于契约验证，不是目标 JWT 实现。服务商回调路径虽然公开可达，但业务处理必须先完成
 * 原始报文验签和事件幂等校验。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：配置当前 Controller 骨架的公开认证端点、管理端方法授权入口和临时 HTTP Basic 安全策略。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param http Spring Security HTTP 配置器
     * @return 应用安全过滤链
     * @throws Exception 安全配置构建失败时抛出
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/api/v1/auth/login",
                                "/api/v1/auth/token/refresh",
                                "/api/internal/v1/callbacks/**")
                        .permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
