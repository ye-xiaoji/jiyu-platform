package com.jiyu.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.jiyu.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

class SchemaHardeningIntegrationTest extends AbstractIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;

    private TransactionTemplate isolatedTransaction;

    @BeforeEach
    void configureTransaction() {
        isolatedTransaction = new TransactionTemplate(transactionManager);
        isolatedTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Test
    void productStatusRejectsInvalidInsertAndAllowsValidInsert() {
        String sql = "INSERT INTO product (title, category_id, cover_url, status) VALUES (?, ?, ?, ?)";
        assertCheckViolation("ck_product_status", () -> jdbc.update(sql, "V26 商品", -1L, "/test.png", "INVALID"));
        runAndRollback(() -> assertThat(jdbc.update(sql, "V26 商品", -1L, "/test.png", "ON_SALE")).isEqualTo(1));
    }

    @Test
    void orderStatusRejectsInvalidInsertAndAllowsValidInsert() {
        String sql = """
                INSERT INTO orders (user_id, order_no, status, total_price_cents, contact_name, contact_email)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        String orderNo = UUID.randomUUID().toString().replace("-", "");
        assertCheckViolation("ck_orders_status",
                () -> jdbc.update(sql, -1L, orderNo, "INVALID", 100L, "V26 测试", "fixture@example.com"));
        runAndRollback(() -> assertThat(jdbc.update(sql, -1L, orderNo, "PENDING_PAYMENT", 100L,
                "V26 测试", "fixture@example.com")).isEqualTo(1));
    }

    @Test
    void cartQuantityRejectsZeroAndAllowsPositiveInsert() {
        String sql = "INSERT INTO cart_item (user_id, sku_id, quantity) VALUES (?, ?, ?)";
        long skuId = UUID.randomUUID().getMostSignificantBits() | Long.MIN_VALUE;
        assertCheckViolation("ck_cart_item_quantity", () -> jdbc.update(sql, -1L, skuId, 0));
        runAndRollback(() -> assertThat(jdbc.update(sql, -1L, skuId, 1)).isEqualTo(1));
    }

    @Test
    void checkConstraintsExistOnExpectedTablesAndAreNotValidated() {
        assertThat(jdbc.queryForList("""
                SELECT r.relname || ':' || c.conname
                FROM pg_constraint c
                JOIN pg_class r ON r.oid = c.conrelid
                JOIN pg_namespace n ON n.oid = r.relnamespace
                WHERE n.nspname = current_schema() AND c.contype = 'c' AND NOT c.convalidated
                """, String.class)).contains(
                "product:ck_product_status", "product_sku:ck_product_sku_status",
                "product_category:ck_product_category_status", "orders:ck_orders_status",
                "cart_item:ck_cart_item_quantity", "content_like:ck_content_like_target_type",
                "favorite:ck_favorite_target_type", "media_reference:ck_media_reference_target_type");
    }

    @Test
    void replacementIndexesExistAndOnlySpecifiedOldIndexesAreAbsent() {
        assertIndex("orders", "idx_orders_status_created_id", "(status, created_at DESC, id DESC)");
        assertIndex("favorite", "idx_favorite_user_created_id", "(user_id, created_at DESC, id DESC)");
        assertIndex("post", "idx_post_created_id", "(created_at DESC, id DESC)");
        assertIndex("media_file", "idx_media_file_created_id", "(created_at DESC, id DESC)");
        assertThat(jdbc.queryForList("SELECT indexname FROM pg_indexes WHERE schemaname = current_schema()",
                String.class))
                .contains("idx_orders_created", "idx_order_item_order", "idx_ai_call_log_created_status_v25")
                .doesNotContain("idx_post_created_at", "idx_media_file_created_at", "idx_ai_call_log_created");
    }

    @Test
    void flywayVersionIs33() {
        assertThat(jdbc.queryForObject("""
                SELECT version FROM flyway_schema_history
                WHERE success AND version IS NOT NULL
                ORDER BY installed_rank DESC LIMIT 1
                """, String.class)).isEqualTo("33");
        assertThat(jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'ai_chunk'", String.class))
                .contains("embedding", "embedding_model", "content_hash", "parent_id", "parent_text");
        assertThat(jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'service_ticket'", String.class))
                .contains("symptom", "error_code", "sources", "status");
        // V28：调用可追溯字段与追踪索引。
        assertThat(jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'ai_call_log'", String.class))
                .contains("trace_id", "engine");
        assertThat(jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'ai_message'", String.class))
                .contains("prompt_version", "proposed_action");
        assertIndex("ai_call_log", "idx_ai_call_log_trace_id", "(trace_id)");
    }

    private void assertIndex(String table, String index, String columns) {
        assertThat(jdbc.queryForList("""
                SELECT indexdef FROM pg_indexes
                WHERE schemaname = current_schema() AND tablename = ? AND indexname = ?
                """, String.class, table, index)).singleElement().asString().endsWith(" USING btree " + columns);
    }

    private void assertCheckViolation(String constraint, Runnable insert) {
        DataIntegrityViolationException exception = catchThrowableOfType(
                () -> runAndRollback(insert), DataIntegrityViolationException.class);
        assertThat(exception).hasRootCauseInstanceOf(PSQLException.class);
        PSQLException cause = (PSQLException) exception.getMostSpecificCause();
        assertThat(cause.getSQLState()).isEqualTo("23514");
        assertThat(cause.getServerErrorMessage().getConstraint()).isEqualTo(constraint);
    }

    private void runAndRollback(Runnable action) {
        isolatedTransaction.executeWithoutResult(status -> {
            // PostgreSQL 拒绝写入后会中止当前事务；独立回滚也确保合法样本不会持久化。
            status.setRollbackOnly();
            action.run();
        });
    }
}
