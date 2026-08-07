package com.shoppilot.common.application;

/**
 * 同时携带应用数据和 HTTP 接收语义的临时应用层结果。
 *
 * <p>{@code accepted=true} 表示请求已持久化并进入审批或异步处理，不表示业务已经完成。该类型不承载业务判断。</p>
 *
 * @param data 应用层返回数据
 * @param accepted 是否应向 HTTP 层表达为已接收异步处理
 * @author Codex
 * @since 2026-07-19
 */
public record ApplicationResult(Object data, boolean accepted) {
}
