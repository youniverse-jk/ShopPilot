package com.shoppilot.common.exception;

/**
 * 表示 API 契约已建立但确定性业务能力尚未实现。
 *
 * <p>该异常用于返回明确的 501，而不是伪造成功数据；featureCode 只能使用稳定内部标识，不得包含用户输入或密钥。</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
public class FeatureNotImplementedException extends RuntimeException {

    private final String featureCode;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：创建一个明确标识规划能力尚未实现的异常，避免 Controller 返回伪造成功结果。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param featureCode 未实现能力的稳定内部标识
     */
    public FeatureNotImplementedException(String featureCode) {
        super("功能尚未实现：" + featureCode);
        this.featureCode = featureCode;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：返回未实现能力标识，供统一异常处理生成安全响应和审计摘要。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 未实现能力标识
     */
    public String getFeatureCode() {
        return featureCode;
    }
}
