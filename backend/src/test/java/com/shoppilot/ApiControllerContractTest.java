package com.shoppilot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Controller 路由、安全、校验和未实现响应的契约测试。
 *
 * <p>这些测试验证 HTTP 骨架，不代表下游业务能力已经实现。</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiControllerContractTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证 API 文档中的主要 Controller 路由均已注册到 Spring MVC。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @Test
    void shouldRegisterDocumentedControllerRoutes() {
        Set<String> patterns = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream())
                .collect(Collectors.toSet());
        Set<String> apiPatterns = patterns.stream()
                .filter(pattern -> pattern.startsWith("/api/"))
                .collect(Collectors.toSet());
        long apiOperations = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
                .filter(info -> info.getPatternValues().stream()
                        .anyMatch(pattern -> pattern.startsWith("/api/")))
                .count();

        assertThat(apiOperations).isEqualTo(39);
        assertThat(apiPatterns).hasSize(37).contains(
                "/api/v1/auth/login",
                "/api/v1/auth/token/refresh",
                "/api/v1/auth/logout",
                "/api/v1/users/me",
                "/api/v1/metadata/after-sales",
                "/api/v1/metadata/tickets",
                "/api/v1/products",
                "/api/v1/products/{productNo}",
                "/api/v1/orders",
                "/api/v1/orders/{orderNo}",
                "/api/v1/orders/{orderNo}/logistics",
                "/api/v1/after-sales/eligibility-checks",
                "/api/v1/after-sales/previews",
                "/api/v1/after-sales/requests",
                "/api/v1/after-sales/requests/{afterSalesNo}",
                "/api/v1/operations/{operationId}/confirmation-challenges",
                "/api/v1/operations/{operationId}/confirm",
                "/api/v1/operations/{operationId}/cancel",
                "/api/v1/operations/{operationId}",
                "/api/v1/tickets/previews",
                "/api/v1/tickets",
                "/api/v1/tickets/{ticketNo}",
                "/api/v1/admin/approvals",
                "/api/v1/admin/approvals/{approvalNo}",
                "/api/v1/admin/approvals/{approvalNo}/decisions",
                "/api/v1/policy-searches",
                "/api/v1/admin/knowledge/documents",
                "/api/v1/admin/knowledge/documents/{documentNo}",
                "/api/v1/admin/knowledge/documents/{documentNo}/publish",
                "/api/v1/admin/knowledge/documents/{documentNo}/deactivate",
                "/api/v1/admin/knowledge/jobs/{jobId}",
                "/api/v1/agent/sessions",
                "/api/v1/agent/sessions/{sessionId}/messages",
                "/api/v1/agent/runs/{runId}",
                "/api/v1/agent/runs/{runId}/cancel",
                "/api/internal/v1/callbacks/refunds/{providerCode}",
                "/api/internal/v1/callbacks/logistics/{providerCode}");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证公开登录路由可以到达应用 Facade，且未实现能力明确返回 501 而非伪成功。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @Test
    void shouldReturnNotImplementedForPlannedLoginFeature() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"demo_user","password":"password"}
                                """))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("FEATURE_NOT_IMPLEMENTED"));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证受保护订单端点要求认证，认证后才会进入应用 Facade。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @Test
    void shouldProtectOrderEndpointAndReachFacadeAfterAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/orders").with(user("demo").roles("USER")))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("FEATURE_NOT_IMPLEMENTED"));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证 Controller 在调用应用 Facade 前拒绝缺少幂等键的售后预览请求。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @Test
    void shouldRejectPreviewWithoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v1/after-sales/previews")
                        .with(user("demo").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNo":"ORD1",
                                  "orderItemNo":"OI1",
                                  "type":"RETURN_AND_REFUND",
                                  "quantity":1,
                                  "reasonCode":"QUALITY_ISSUE"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证普通用户不能调用审批管理端点。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @Test
    void shouldRejectApprovalAccessForRegularUser() throws Exception {
        mockMvc.perform(get("/api/v1/admin/approvals")
                        .with(user("demo").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
