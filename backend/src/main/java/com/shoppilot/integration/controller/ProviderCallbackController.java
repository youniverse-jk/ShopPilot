package com.shoppilot.integration.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.integration.application.ProviderCallbackApplicationFacade;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 外部退款和物流服务商的原始回调 HTTP 入口。
 *
 * <p>该路径允许未登录服务商访问仅为支持回调接入；请求在适配层验签和幂等校验成功前一律不可信。
 * Controller 保留原始报文字节，避免 JSON 重序列化破坏签名。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/internal/v1/callbacks")
public class ProviderCallbackController {

    private final ProviderCallbackApplicationFacade providerCallbackApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入提供方回调应用 Facade，建立内部回调入口到签名适配层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public ProviderCallbackController(
            ProviderCallbackApplicationFacade providerCallbackApplicationFacade) {
        this.providerCallbackApplicationFacade = providerCallbackApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：原样接收退款提供方回调并交给对应适配层先验签后处理。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param providerCode 提供方代码
     * @param headers 原始请求 Header
     * @param rawBody 用于验签的原始请求体
     * @return 提供方回调确认结果
     */
    @PostMapping("/refunds/{providerCode}")
    public ResponseEntity<ApiResponse<Object>> refundCallback(
            @PathVariable @Size(max = 32) String providerCode,
            @RequestHeader HttpHeaders headers,
            @RequestBody byte[] rawBody) {
        return ResponseEntity.ok(ApiResponse.success(
                providerCallbackApplicationFacade.refundCallback(
                        providerCode, copyHeaders(headers), rawBody)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：原样接收物流提供方回调并交给对应适配层先验签后处理。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param providerCode 提供方代码
     * @param headers 原始请求 Header
     * @param rawBody 用于验签的原始请求体
     * @return 提供方回调确认结果
     */
    @PostMapping("/logistics/{providerCode}")
    public ResponseEntity<ApiResponse<Object>> logisticsCallback(
            @PathVariable @Size(max = 32) String providerCode,
            @RequestHeader HttpHeaders headers,
            @RequestBody byte[] rawBody) {
        return ResponseEntity.ok(ApiResponse.success(
                providerCallbackApplicationFacade.logisticsCallback(
                        providerCode, copyHeaders(headers), rawBody)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：复制完整多值 Header，避免验签前丢失同名 Header 或让下游修改 Web 请求对象。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param headers Spring Web 请求 Header
     * @return 保留多值的普通 Java Map 副本
     */
    private Map<String, List<String>> copyHeaders(HttpHeaders headers) {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        headers.forEach((name, values) -> copy.put(name, List.copyOf(values)));
        return Map.copyOf(copy);
    }
}
