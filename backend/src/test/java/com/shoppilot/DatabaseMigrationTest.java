package com.shoppilot;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Flyway 数据库迁移结构测试。
 *
 * <p>该测试验证目标表、关键字段、并发唯一约束和核心物理外键能够在 H2 MySQL 模式落地；
 * MySQL 8.4 的存储引擎、排序规则、JSON 和执行计划仍需独立集成验证。</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@SpringBootTest
class DatabaseMigrationTest {

    private static final Set<String> TARGET_TABLES = Set.of(
            "user_account", "user_role", "auth_refresh_token",
            "product_category", "product", "shop_order", "order_item", "order_shipping_address",
            "logistics_shipment", "logistics_shipment_item", "logistics_event",
            "idempotency_record", "operation_preview", "after_sales_request", "after_sales_event",
            "refund_record", "provider_callback_event", "audit_log",
            "customer_ticket", "ticket_event",
            "agent_session", "agent_message", "agent_run", "agent_step", "agent_tool_call",
            "agent_pending_operation", "knowledge_document", "knowledge_chunk", "knowledge_job",
            "approval_task", "approval_event");

    private static final Set<String> EXPECTED_INTRA_SERVICE_FOREIGN_KEYS = Set.of(
            "fk_user_role_user", "fk_auth_refresh_user",
            "fk_product_category_parent", "fk_product_category", "fk_order_item_order",
            "fk_order_shipping_address_order",
            "fk_logistics_item_shipment", "fk_logistics_event_shipment",
            "fk_after_sales_event_request", "fk_ticket_event_ticket",
            "fk_agent_message_session", "fk_agent_run_session", "fk_agent_run_trigger_message",
            "fk_agent_run_assistant_message", "fk_agent_step_run", "fk_agent_tool_call_run",
            "fk_agent_tool_call_step", "fk_agent_pending_run",
            "fk_knowledge_chunk_document", "fk_knowledge_job_document",
            "fk_approval_event_task");

    @Autowired
    private DataSource dataSource;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证 V001 至 V009 能创建 API 契约所需的全部目标表。
     * 工作留痕：worklogs/2026-07-19_1941_database-schema-review.md
     *
     * @throws SQLException 数据库元数据读取失败
     */
    @Test
    void shouldCreateAllApiTargetTables() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(readTables(connection.getMetaData())).containsAll(TARGET_TABLES);
        }
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：验证跨服务业务号、活动记录去重、回调去重和知识正文等高返工风险结构已经落库。
     * 工作留痕：worklogs/2026-07-19_2014_foreign-key-evolution.md
     *
     * @throws SQLException 数据库元数据读取失败
     */
    @Test
    void shouldCreateCriticalColumnsAndUniqueIndexes() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();

            assertThat(readColumns(metadata, "operation_preview"))
                    .contains("owner_user_no", "preview_snapshot", "snapshot_hash", "confirmation_token_hash", "active_slot", "version");
            assertThat(readColumns(metadata, "after_sales_request"))
                    .contains("owner_user_no", "order_no", "order_item_no", "operation_no")
                    .doesNotContain("owner_user_id", "operation_preview_id");
            assertThat(readColumns(metadata, "refund_record"))
                    .contains("after_sales_no", "order_no")
                    .doesNotContain("after_sales_id", "order_id");
            assertThat(readColumns(metadata, "knowledge_document"))
                    .contains("document_key", "content_markdown", "content_checksum", "safety_status", "effective_date");
            assertThat(readColumns(metadata, "provider_callback_event"))
                    .contains("provider_event_no", "request_hash", "signature_verified", "business_ref");

            assertThat(readUniqueIndexes(metadata, "operation_preview"))
                    .contains("uk_operation_preview_active", "uk_operation_preview_no");
            assertThat(readUniqueIndexes(metadata, "after_sales_request"))
                    .contains("uk_after_sales_active_item", "uk_after_sales_operation");
            assertThat(readUniqueIndexes(metadata, "customer_ticket"))
                    .contains("uk_customer_ticket_active", "uk_customer_ticket_operation");
            assertThat(readUniqueIndexes(metadata, "provider_callback_event"))
                    .contains("uk_provider_callback_event");
            assertThat(readUniqueIndexes(metadata, "knowledge_job"))
                    .contains("uk_knowledge_job_active");
        }
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：精确验证只保留获批的 21 个服务内物理外键，防止跨服务约束重新混入。
     * 工作留痕：worklogs/2026-07-19_2014_foreign-key-evolution.md
     *
     * @throws SQLException 数据库元数据读取失败
     */
    @Test
    void shouldCreateStrongIntraDomainForeignKeys() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();

            Set<String> actualForeignKeys = new HashSet<>();
            for (String table : TARGET_TABLES) {
                actualForeignKeys.addAll(readForeignKeys(metadata, table));
            }
            assertThat(actualForeignKeys).containsExactlyInAnyOrderElementsOf(EXPECTED_INTRA_SERVICE_FOREIGN_KEYS);
        }
    }

    private Set<String> readTables(DatabaseMetaData metadata) throws SQLException {
        Set<String> names = new HashSet<>();
        try (ResultSet rows = metadata.getTables(null, null, "%", new String[] {"TABLE", "BASE TABLE"})) {
            while (rows.next()) {
                names.add(normalize(rows.getString("TABLE_NAME")));
            }
        }
        return names;
    }

    private Set<String> readColumns(DatabaseMetaData metadata, String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (ResultSet rows = metadata.getColumns(null, null, table, "%")) {
            while (rows.next()) {
                names.add(normalize(rows.getString("COLUMN_NAME")));
            }
        }
        return names;
    }

    private Set<String> readUniqueIndexes(DatabaseMetaData metadata, String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (ResultSet rows = metadata.getIndexInfo(null, null, table, true, false)) {
            while (rows.next()) {
                String name = rows.getString("INDEX_NAME");
                if (name != null) {
                    names.add(normalize(name).replaceFirst("_index_[a-z0-9]+$", ""));
                }
            }
        }
        return names;
    }

    private Set<String> readForeignKeys(DatabaseMetaData metadata, String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (ResultSet rows = metadata.getImportedKeys(null, null, table)) {
            while (rows.next()) {
                names.add(normalize(rows.getString("FK_NAME")));
            }
        }
        return names;
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT);
    }
}
