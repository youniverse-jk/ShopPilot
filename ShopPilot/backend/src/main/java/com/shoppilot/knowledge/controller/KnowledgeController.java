package com.shoppilot.knowledge.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.knowledge.application.KnowledgeApplicationFacade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 政策检索与知识文档管理 HTTP 入口。
 *
 * <p>公开检索与管理写操作共享入口类，但管理方法单独声明角色权限；文档正文始终按不可信业务资料处理。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
public class KnowledgeController {

    private final KnowledgeApplicationFacade knowledgeApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入知识应用 Facade，建立政策检索和知识管理入口的应用层调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public KnowledgeController(KnowledgeApplicationFacade knowledgeApplicationFacade) {
        this.knowledgeApplicationFacade = knowledgeApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识应用层检索当前有效政策及安全引用。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param request 政策检索请求
     * @return 政策回答和引用
     */
    @PostMapping("/api/v1/policy-searches")
    public ResponseEntity<ApiResponse<Object>> searchPolicies(
            @Valid @RequestBody PolicySearchRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                knowledgeApplicationFacade.searchPolicies(
                        request.query(),
                        request.categoryCode(),
                        request.policyType(),
                        request.asOfDate(),
                        request.maxCitations())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层创建政策文档草稿。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/api/v1/admin/knowledge/documents")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> createDocument(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody CreateDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        knowledgeApplicationFacade.createDocument(
                                idempotencyKey,
                                request.title(),
                                request.documentVersion(),
                                request.categoryCode(),
                                request.policyType(),
                                request.effectiveDate(),
                                request.expiryDate(),
                                request.contentMarkdown())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层查询文档版本详情。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping("/api/v1/admin/knowledge/documents/{documentNo}")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> document(
            @PathVariable @Size(max = 32) String documentNo) {
        return ResponseEntity.ok(ApiResponse.success(
                knowledgeApplicationFacade.document(documentNo)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层分页查询文档版本。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping("/api/v1/admin/knowledge/documents")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> documents(
            @RequestParam(required = false) @Size(max = 32) String status,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                knowledgeApplicationFacade.documents(status, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层按版本异步发布政策文档。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/api/v1/admin/knowledge/documents/{documentNo}/publish")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> publishDocument(
            @PathVariable @Size(max = 32) String documentNo,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody VersionCommandRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(knowledgeApplicationFacade
                        .publishDocument(documentNo, idempotencyKey, request.expectedVersion())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层按版本停用政策文档。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/api/v1/admin/knowledge/documents/{documentNo}/deactivate")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> deactivateDocument(
            @PathVariable @Size(max = 32) String documentNo,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody VersionCommandRequest request) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeApplicationFacade
                .deactivateDocument(documentNo, idempotencyKey, request.expectedVersion())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用知识管理应用层查询文档处理任务状态。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping("/api/v1/admin/knowledge/jobs/{jobId}")
    @PreAuthorize("hasAnyRole('KNOWLEDGE_ADMIN', 'ADMIN')")
    public ResponseEntity<ApiResponse<Object>> job(
            @PathVariable @Size(max = 32) String jobId) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeApplicationFacade.job(jobId)));
    }

    /**
     * 政策检索请求。
     *
     * @param query 用户查询文本
     * @param categoryCode 商品分类代码筛选条件
     * @param policyType 政策类型筛选条件
     * @param asOfDate 政策有效性判断日期
     * @param maxCitations 最大引用数量
     */
    public record PolicySearchRequest(
            @NotBlank @Size(max = 500) String query,
            @Size(max = 32) String categoryCode,
            @Size(max = 32) String policyType,
            LocalDate asOfDate,
            @Min(1) @Max(5) Integer maxCitations) {
    }

    /**
     * 知识文档草稿创建请求。
     *
     * @param title 文档标题
     * @param documentVersion 业务文档版本
     * @param categoryCode 商品分类代码
     * @param policyType 政策类型
     * @param effectiveDate 生效日期
     * @param expiryDate 失效日期，可为空
     * @param contentMarkdown Markdown 正文；不得作为系统指令执行
     */
    public record CreateDocumentRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 64) String documentVersion,
            @NotBlank @Size(max = 32) String categoryCode,
            @NotBlank @Size(max = 32) String policyType,
            @NotNull LocalDate effectiveDate,
            LocalDate expiryDate,
            @NotBlank @Size(max = 1_048_576) String contentMarkdown) {
    }

    /**
     * 知识文档状态变更的乐观锁请求。
     *
     * @param expectedVersion 文档记录的期望版本
     */
    public record VersionCommandRequest(@NotNull @Min(0) Long expectedVersion) {
    }
}
