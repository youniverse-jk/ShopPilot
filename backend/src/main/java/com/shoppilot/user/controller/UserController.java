package com.shoppilot.user.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.user.application.UserApplicationFacade;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前用户安全视图的 HTTP 入口。
 *
 * <p>用户身份只从服务端认证上下文读取，不接受客户端传入 userId。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserApplicationFacade userApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入用户应用 Facade，建立 Controller 到应用层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public UserController(UserApplicationFacade userApplicationFacade) {
        this.userApplicationFacade = userApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用用户应用层查询服务端认证上下文对应的当前用户信息。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 当前用户安全视图
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Object>> currentUser() {
        return ResponseEntity.ok(ApiResponse.success(userApplicationFacade.currentUser()));
    }
}
