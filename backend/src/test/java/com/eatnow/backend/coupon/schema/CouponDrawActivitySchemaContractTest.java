package com.eatnow.backend.coupon.schema;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class CouponDrawActivitySchemaContractTest {

    @Test
    void segmentedMigrationDefinesDailyCouponDrawAndPointTables() throws Exception {
        String sql = Files.readString(Path.of("..", "database", "12_coupon_draw_activity.sql"));

        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS coupon_template");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS coupon_draw_pool");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS coupon_draw_pool_item");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS coupon_draw_record");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS point_account");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS point_ledger");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS coupon_exchange_item");
        assertThat(sql).contains("UNIQUE (user_id, draw_date)");
    }
}
