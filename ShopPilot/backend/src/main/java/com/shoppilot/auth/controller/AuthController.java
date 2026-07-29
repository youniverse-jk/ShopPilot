package com.shoppilot.auth.controller;

import com.shoppilot.auth.application.AuthApplicationFacade;
import com.shoppilot.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证 HTTP 入口，负责请求校验、幂等 Header 接收和统一响应包装。
 *
 * <p>本类不保存口令或令牌，也不实现认证规则；敏感字段不得写入日志。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthApplicationFacade authApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入认证应用 Facade，建立 Controller 到应用层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public AuthController(AuthApplicationFacade authApplicationFacade) {
        this.authApplicationFacade = authApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：接收用户名和密码并调用认证应用层完成登录。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param request 登录请求
     * @return Token 响应
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Object>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                authApplicationFacade.login(request.username(), request.password())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：接收刷新令牌并调用认证应用层执行安全轮换。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param request 刷新令牌请求
     * @return 轮换后的 Token 响应
     */
    @PostMapping("/token/refresh")
    public ResponseEntity<ApiResponse<Object>> refresh(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                authApplicationFacade.refresh(idempotencyKey, request.refreshToken())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用认证应用层吊销指定刷新令牌所属令牌族。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param request 登出请求
     * @return 登出处理结果
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Object>> logout(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                authApplicationFacade.logout(idempotencyKey, request.refreshToken())));
    }

    /**
     * 登录请求。
     *
     * @param username 登录名
     * @param password 原始口令；不得写入日志
     */
    public record LoginRequest(
            @NotBlank @Size(max = 64) String username,
            @NotBlank @Size(max = 128) String password) {
    }

    /**
     * 令牌刷新或登出请求。
     *
     * @param refreshToken 刷新令牌；不得写入日志
     */
    public record RefreshTokenRequest(@NotBlank @Size(max = 2048) String refreshToken) {
    }
}
