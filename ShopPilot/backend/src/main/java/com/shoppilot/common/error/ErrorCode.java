package com.shoppilot.common.error;

/**
 * Controller 骨架当前能够稳定返回的错误码。
 *
 * <p>业务模块落地后应在保持已有值兼容的前提下补充领域错误码，工作流不得解析自然语言 message 判断分支。</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
public enum ErrorCode {
    AUTHENTICATION_REQUIRED,
    ACCESS_DENIED,
    VALIDATION_FAILED,
    FEATURE_NOT_IMPLEMENTED,
    INTERNAL_ERROR
}
