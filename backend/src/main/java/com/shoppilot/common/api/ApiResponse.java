package com.shoppilot.common.api;

import java.time.Instant;

/**
 * Controller 使用的统一响应信封。
 *
 * <p>当前骨架只包含基础字段；后续接入可观测性时应按 API 文档补充 traceId 等契约字段，且不得在 message 中
 * 暴露堆栈、密钥或敏感业务数据。</p>
 *
 * @param success 请求是否按契约成功处理
 * @param code 稳定响应码或错误码
 * @param message 面向调用方的安全说明
 * @param data 响应数据
 * @param timestamp 服务端生成响应的时间
 * @param <T> 响应数据类型
 * @author Codex
 * @since 2026-07-19
 */
public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        Instant timestamp
) {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：创建统一成功响应，供 Controller 包装应用层返回数据。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param data 响应数据
     * @param <T> 响应数据类型
     * @return 统一成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "OK", "success", data, Instant.now());
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：创建不携带业务数据的统一失败响应。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param code 稳定错误码
     * @param message 安全错误说明
     * @param <T> 响应数据类型
     * @return 统一失败响应
     */
    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(false, code, message, null, Instant.now());
    }
}
