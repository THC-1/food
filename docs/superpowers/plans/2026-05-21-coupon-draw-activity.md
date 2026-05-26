# Coupon Draw Activity Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an independent daily coupon draw flow with coupon-point compensation and point-based coupon redemption from the mini-program lottery page.

**Architecture:** Keep `user_coupon` as the issued-coupon wallet consumed by the existing order flow. Add a dedicated coupon activity layer for template-backed issuance, SQL-configured draw pools, daily draw records, point account and ledger changes, and exchange catalog redemption so the new flow does not depend on dish `lottery_record` data.

**Tech Stack:** Java 17, Spring Boot 3, MyBatis-Plus, MySQL segmented SQL migrations, JUnit 5, Mockito, UniApp Vue mini-program pages, Node `node:test` source-contract tests.

---

## Execution Notes

- The approved design spec is `docs/superpowers/specs/2026-05-21-coupon-draw-activity-design.md`.
- Treat `database/当前完整数据库结构.sql` as the current database baseline reference.
- Do not edit the complete database baseline file for this feature. Add the next segmented SQL migration instead.
- The current workspace has uncommitted lottery rewrite, coupon, order, upload, database, and media changes on `codex/lottery-page-rewrite`. Create the requested feature branch before business-code edits and stage only task-owned paths at each commit.
- Existing untracked `backend/src/main/java/com/eatnow/backend/coupon/` and order-coupon files are prerequisite context for this feature. Read their current contents before editing them and do not revert unrelated changes.

## File Structure Map

### Database

- Create `database/12_coupon_draw_activity.sql`
  - Adds coupon templates, draw pools, draw pool items, draw records, point accounts, point ledgers, and exchange items.
  - Seeds the first SQL-configured draw pool and exchange shelf items.

### Backend Domain

- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponTemplate.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawPool.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawPoolItem.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawRecord.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/PointAccount.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/PointLedger.java`
- Create `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponExchangeItem.java`
- Create mapper interfaces for each new entity under `backend/src/main/java/com/eatnow/backend/coupon/mapper/`.

### Backend Services and APIs

- Create `backend/src/main/java/com/eatnow/backend/coupon/service/CouponTemplateIssuer.java`
  - Converts coupon templates into issued `user_coupon` rows.
- Create `backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawSelector.java`
  - Selects one eligible weighted draw item.
- Create `backend/src/main/java/com/eatnow/backend/coupon/service/CouponPointService.java`
  - Owns account creation, point grants, point deductions, and ledger rows.
- Create `backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawActivityService.java`
  - Owns draw-home state and transactional daily draw commands.
- Create `backend/src/main/java/com/eatnow/backend/coupon/service/CouponExchangeService.java`
  - Owns exchange catalog and transactional redemption.
- Create `backend/src/main/java/com/eatnow/backend/coupon/service/UserCouponVoFactory.java`
  - Maps issued `UserCoupon` entities into the existing user-coupon response shape.
- Create draw and exchange controllers under `backend/src/main/java/com/eatnow/backend/coupon/controller/`.
- Create draw and exchange DTO/VO classes under `backend/src/main/java/com/eatnow/backend/coupon/dto/` and `backend/src/main/java/com/eatnow/backend/coupon/vo/`.
- Modify `backend/src/main/java/com/eatnow/backend/coupon/vo/UserCouponVo.java` only if the new result views need template or source fields already held by `user_coupon`.

### Frontend

- Modify `frontend-MiniProgram/pages.json`
  - Register `pages/coupon-draw/index` and `pages/coupon-exchange/index`.
- Modify `frontend-MiniProgram/services/student.js`
  - Add draw-home, draw, exchange-catalog, and redeem service calls.
- Create `frontend-MiniProgram/pages/coupon-draw/index.vue`
  - Primary daily draw page with point and exchange preview.
- Create `frontend-MiniProgram/pages/coupon-exchange/index.vue`
  - Exchange catalog detail page.
- Modify `frontend-MiniProgram/pages/lottery/index.vue`
  - Add the floating entry without disturbing the blind-box primary draw interaction.
- Create `frontend-MiniProgram/tests/coupon-draw-activity.test.mjs`
  - Contract tests for page registration, service endpoints, primary page states, exchange page, and floating entry.

## Task 1: Create the Feature Branch Before Business-Code Changes

**Files:**
- Inspect: current workspace state only

- [ ] **Step 1: Capture the current branch and dirty state**

Run:

```powershell
git status --short --branch
```

Expected: output shows the current `codex/lottery-page-rewrite` branch plus the existing modified and untracked paths.

- [ ] **Step 2: Create the requested feature branch from the current workspace**

Run:

```powershell
git switch -c codex/coupon-draw-activity
```

Expected: output confirms a new branch named `codex/coupon-draw-activity`.

- [ ] **Step 3: Verify the branch changed without staging existing work**

Run:

```powershell
git status --short --branch
```

Expected: output starts with `## codex/coupon-draw-activity` and still shows the pre-existing dirty files as unstaged or untracked.

## Task 2: Add the Segmented Schema Contract and Persistence Scaffolding

**Files:**
- Create: `database/12_coupon_draw_activity.sql`
- Create: `backend/src/test/java/com/eatnow/backend/coupon/schema/CouponDrawActivitySchemaContractTest.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponTemplate.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawPool.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawPoolItem.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponDrawRecord.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/PointAccount.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/PointLedger.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/entity/CouponExchangeItem.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/CouponTemplateMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/CouponDrawPoolMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/CouponDrawPoolItemMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/CouponDrawRecordMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/PointAccountMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/PointLedgerMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/mapper/CouponExchangeItemMapper.java`

- [ ] **Step 1: Write the failing segmented-schema contract test**

```java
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
```

- [ ] **Step 2: Run the schema contract test to verify it fails**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponDrawActivitySchemaContractTest test
```

Expected: FAIL because `database/12_coupon_draw_activity.sql` does not exist yet.

- [ ] **Step 3: Add the segmented SQL migration**

Create `database/12_coupon_draw_activity.sql` with this structure:

```sql
USE eatnow;

CREATE TABLE IF NOT EXISTS coupon_template
(
    id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    template_name    VARCHAR(128)                         NOT NULL,
    discount_type    VARCHAR(16)                          NOT NULL,
    threshold_amount DECIMAL(10, 2) DEFAULT 0.00          NOT NULL,
    discount_amount  DECIMAL(10, 2)                       NULL,
    discount_rate    DECIMAL(5, 2)                        NULL,
    scope_type       VARCHAR(16)    DEFAULT 'ALL'         NOT NULL,
    scope_merchant_id BIGINT UNSIGNED                     NULL,
    scope_dish_id    BIGINT UNSIGNED                      NULL,
    valid_days       INT            DEFAULT 7             NOT NULL,
    status           VARCHAR(16)    DEFAULT 'ACTIVE'      NOT NULL,
    created_at       DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at       DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_coupon_template_merchant FOREIGN KEY (scope_merchant_id) REFERENCES merchant (id),
    CONSTRAINT fk_coupon_template_dish FOREIGN KEY (scope_dish_id) REFERENCES dish (id)
) COMMENT 'Coupon rule templates' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS coupon_draw_pool
(
    id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    pool_name  VARCHAR(128)                         NOT NULL,
    status     VARCHAR(16) DEFAULT 'ACTIVE'         NOT NULL,
    created_at DATETIME    DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at DATETIME    DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_coupon_draw_pool_name UNIQUE (pool_name)
) COMMENT 'Daily coupon draw pools' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS coupon_draw_pool_item
(
    id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    pool_id             BIGINT UNSIGNED                      NOT NULL,
    result_type         VARCHAR(32)                          NOT NULL COMMENT 'COUPON/POINT_COMPENSATION',
    coupon_template_id  BIGINT UNSIGNED                      NULL,
    point_amount        INT            DEFAULT 0             NOT NULL,
    weight              INT                                  NOT NULL,
    remaining_stock     INT                                  NULL,
    status              VARCHAR(16)    DEFAULT 'ACTIVE'      NOT NULL,
    sort_order          INT            DEFAULT 0             NOT NULL,
    created_at          DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at          DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_coupon_draw_item_pool FOREIGN KEY (pool_id) REFERENCES coupon_draw_pool (id),
    CONSTRAINT fk_coupon_draw_item_template FOREIGN KEY (coupon_template_id) REFERENCES coupon_template (id)
) COMMENT 'Weighted coupon draw pool items' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS coupon_draw_record
(
    id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT UNSIGNED                      NOT NULL,
    pool_id             BIGINT UNSIGNED                      NOT NULL,
    pool_item_id        BIGINT UNSIGNED                      NOT NULL,
    draw_date           DATE                                 NOT NULL,
    result_type         VARCHAR(32)                          NOT NULL,
    user_coupon_id      BIGINT UNSIGNED                      NULL,
    point_amount        INT            DEFAULT 0             NOT NULL,
    created_at          DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at          DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_coupon_draw_record_user_day UNIQUE (user_id, draw_date),
    CONSTRAINT fk_coupon_draw_record_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_coupon_draw_record_pool FOREIGN KEY (pool_id) REFERENCES coupon_draw_pool (id),
    CONSTRAINT fk_coupon_draw_record_item FOREIGN KEY (pool_item_id) REFERENCES coupon_draw_pool_item (id),
    CONSTRAINT fk_coupon_draw_record_coupon FOREIGN KEY (user_coupon_id) REFERENCES user_coupon (id)
) COMMENT 'Daily coupon draw results' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS point_account
(
    id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT UNSIGNED                      NOT NULL,
    balance    INT            DEFAULT 0             NOT NULL,
    created_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_point_account_user UNIQUE (user_id),
    CONSTRAINT fk_point_account_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) COMMENT 'User point balance' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS point_ledger
(
    id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT UNSIGNED                      NOT NULL,
    change_amount INT                                  NOT NULL,
    balance_after INT                                  NOT NULL,
    source_type   VARCHAR(32)                          NOT NULL,
    source_id     BIGINT UNSIGNED                      NULL,
    remark        VARCHAR(255)                         NULL,
    created_at    DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_point_ledger_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) COMMENT 'Point balance ledger' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS coupon_exchange_item
(
    id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    coupon_template_id BIGINT UNSIGNED                      NOT NULL,
    point_cost         INT                                  NOT NULL,
    remaining_stock    INT                                  NULL,
    status             VARCHAR(16)    DEFAULT 'ACTIVE'      NOT NULL,
    sort_order         INT            DEFAULT 0             NOT NULL,
    created_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_coupon_exchange_template FOREIGN KEY (coupon_template_id) REFERENCES coupon_template (id)
) COMMENT 'Coupon point exchange shelf' CHARSET = utf8mb4;
```

Append seed inserts in the same migration:

```sql
INSERT INTO coupon_template
    (id, template_name, discount_type, threshold_amount, discount_amount, scope_type, valid_days, status)
VALUES
    (1001, 'Daily luck 3', 'AMOUNT', 12.00, 3.00, 'ALL', 7, 'ACTIVE'),
    (1002, 'Daily luck 5', 'AMOUNT', 20.00, 5.00, 'ALL', 7, 'ACTIVE'),
    (1003, 'Weekend treat 8', 'AMOUNT', 30.00, 8.00, 'ALL', 7, 'ACTIVE')
ON DUPLICATE KEY UPDATE
    template_name = VALUES(template_name),
    discount_type = VALUES(discount_type),
    threshold_amount = VALUES(threshold_amount),
    discount_amount = VALUES(discount_amount),
    scope_type = VALUES(scope_type),
    valid_days = VALUES(valid_days),
    status = VALUES(status);

INSERT INTO coupon_draw_pool (id, pool_name, status)
VALUES (2001, 'Daily coupon draw', 'ACTIVE')
ON DUPLICATE KEY UPDATE status = VALUES(status);

INSERT INTO coupon_draw_pool_item
    (id, pool_id, result_type, coupon_template_id, point_amount, weight, remaining_stock, status, sort_order)
VALUES
    (2101, 2001, 'COUPON', 1001, 0, 45, NULL, 'ACTIVE', 1),
    (2102, 2001, 'COUPON', 1002, 0, 20, NULL, 'ACTIVE', 2),
    (2103, 2001, 'COUPON', 1003, 0, 5, NULL, 'ACTIVE', 3),
    (2104, 2001, 'POINT_COMPENSATION', NULL, 20, 30, NULL, 'ACTIVE', 4)
ON DUPLICATE KEY UPDATE
    weight = VALUES(weight),
    point_amount = VALUES(point_amount),
    remaining_stock = VALUES(remaining_stock),
    status = VALUES(status),
    sort_order = VALUES(sort_order);

INSERT INTO coupon_exchange_item
    (id, coupon_template_id, point_cost, remaining_stock, status, sort_order)
VALUES
    (3001, 1001, 60, NULL, 'ACTIVE', 1),
    (3002, 1002, 100, NULL, 'ACTIVE', 2),
    (3003, 1003, 160, NULL, 'ACTIVE', 3)
ON DUPLICATE KEY UPDATE
    point_cost = VALUES(point_cost),
    remaining_stock = VALUES(remaining_stock),
    status = VALUES(status),
    sort_order = VALUES(sort_order);
```

- [ ] **Step 4: Add entity and mapper scaffolding that matches the SQL tables**

Use the local MyBatis-Plus pattern:

```java
@Data
@TableName("coupon_template")
public class CouponTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String templateName;
    private String discountType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private String scopeType;
    private Long scopeMerchantId;
    private Long scopeDishId;
    private Integer validDays;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

Use one mapper per table:

```java
@Mapper
public interface CouponTemplateMapper extends BaseMapper<CouponTemplate> {
}
```

- [ ] **Step 5: Run the schema contract test to verify it passes**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponDrawActivitySchemaContractTest test
```

Expected: PASS.

- [ ] **Step 6: Commit the schema and persistence scaffolding**

```powershell
git add -- database/12_coupon_draw_activity.sql backend/src/test/java/com/eatnow/backend/coupon/schema/CouponDrawActivitySchemaContractTest.java backend/src/main/java/com/eatnow/backend/coupon/entity backend/src/main/java/com/eatnow/backend/coupon/mapper
git commit -m "feat: add coupon draw activity schema"
```

## Task 3: Add Template-Backed Coupon Issuance and Weighted Draw Selection

**Files:**
- Create: `backend/src/test/java/com/eatnow/backend/coupon/service/CouponTemplateIssuerTest.java`
- Create: `backend/src/test/java/com/eatnow/backend/coupon/service/CouponDrawSelectorTest.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/CouponTemplateIssuer.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawSelector.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/UserCouponVoFactory.java`
- Modify: `backend/src/main/java/com/eatnow/backend/coupon/entity/UserCoupon.java`
- Modify: `backend/src/main/java/com/eatnow/backend/coupon/vo/UserCouponVo.java`

- [ ] **Step 1: Write the failing issuance test**

```java
@Test
void issuesTemplateBackedCouponWithDrawSource() {
    CouponTemplate template = new CouponTemplate();
    template.setId(9L);
    template.setTemplateName("Daily lucky 5");
    template.setDiscountType("AMOUNT");
    template.setThresholdAmount(new BigDecimal("20.00"));
    template.setDiscountAmount(new BigDecimal("5.00"));
    template.setScopeType("ALL");
    template.setValidDays(7);

    UserCoupon coupon = issuer.issue(3L, template, "COUPON_DRAW", LocalDateTime.of(2026, 5, 21, 12, 0));

    assertThat(coupon.getUserId()).isEqualTo(3L);
    assertThat(coupon.getTemplateId()).isEqualTo(9L);
    assertThat(coupon.getCouponName()).isEqualTo("Daily lucky 5");
    assertThat(coupon.getSourceType()).isEqualTo("COUPON_DRAW");
    assertThat(coupon.getExpireAt()).isEqualTo(LocalDateTime.of(2026, 5, 28, 12, 0));
}
```

- [ ] **Step 2: Write the failing weighted-selector test**

```java
@Test
void selectsOnlyActiveItemsWithPositiveWeight() {
    CouponDrawPoolItem ignored = item(1L, "ACTIVE", 0);
    CouponDrawPoolItem disabled = item(2L, "INACTIVE", 100);
    CouponDrawPoolItem prize = item(3L, "ACTIVE", 10);

    CouponDrawPoolItem selected = selector.select(List.of(ignored, disabled, prize), bound -> 0);

    assertThat(selected.getId()).isEqualTo(3L);
}
```

- [ ] **Step 3: Run both tests to verify they fail**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponTemplateIssuerTest,CouponDrawSelectorTest test
```

Expected: FAIL because the issuer and selector do not exist yet.

- [ ] **Step 4: Implement template issuance**

```java
@Component
public class CouponTemplateIssuer {

    public UserCoupon issue(Long userId, CouponTemplate template, String sourceType, LocalDateTime now) {
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setTemplateId(template.getId());
        coupon.setCouponName(template.getTemplateName());
        coupon.setDiscountType(template.getDiscountType());
        coupon.setThresholdAmount(template.getThresholdAmount());
        coupon.setDiscountAmount(template.getDiscountAmount());
        coupon.setDiscountRate(template.getDiscountRate());
        coupon.setScopeType(template.getScopeType());
        coupon.setScopeMerchantId(template.getScopeMerchantId());
        coupon.setScopeDishId(template.getScopeDishId());
        coupon.setStatus("UNUSED");
        coupon.setSourceType(sourceType);
        coupon.setReceivedAt(now);
        coupon.setExpireAt(now.plusDays(template.getValidDays()));
        return coupon;
    }
}
```

- [ ] **Step 5: Implement weighted draw selection**

```java
@Component
public class CouponDrawSelector {

    public CouponDrawPoolItem select(List<CouponDrawPoolItem> items, IntUnaryOperator nextInt) {
        List<CouponDrawPoolItem> eligible = items.stream()
                .filter(item -> "ACTIVE".equals(item.getStatus()))
                .filter(item -> item.getWeight() != null && item.getWeight() > 0)
                .toList();
        int totalWeight = eligible.stream().mapToInt(CouponDrawPoolItem::getWeight).sum();
        if (totalWeight <= 0) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon draw pool is empty");
        }
        int ticket = nextInt.applyAsInt(totalWeight);
        int cursor = 0;
        for (CouponDrawPoolItem item : eligible) {
            cursor += item.getWeight();
            if (ticket < cursor) {
                return item;
            }
        }
        return eligible.get(eligible.size() - 1);
    }
}
```

- [ ] **Step 6: Add one coupon VO factory for new activity services**

```java
@Component
public class UserCouponVoFactory {

    public UserCouponVo from(UserCoupon coupon) {
        UserCouponVo vo = new UserCouponVo();
        vo.setId(coupon.getId());
        vo.setCouponName(coupon.getCouponName());
        vo.setDiscountType(coupon.getDiscountType());
        vo.setThresholdAmount(coupon.getThresholdAmount());
        vo.setDiscountAmount(coupon.getDiscountAmount());
        vo.setDiscountRate(coupon.getDiscountRate());
        vo.setScopeType(coupon.getScopeType());
        vo.setScopeMerchantId(coupon.getScopeMerchantId());
        vo.setScopeDishId(coupon.getScopeDishId());
        vo.setStatus(coupon.getStatus());
        vo.setSourceType(coupon.getSourceType());
        vo.setReceivedAt(coupon.getReceivedAt());
        vo.setExpireAt(coupon.getExpireAt());
        return vo;
    }
}
```

- [ ] **Step 7: Run the focused tests**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponTemplateIssuerTest,CouponDrawSelectorTest test
```

Expected: PASS.

- [ ] **Step 8: Commit issuance and selection primitives**

```powershell
git add -- backend/src/main/java/com/eatnow/backend/coupon/service/CouponTemplateIssuer.java backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawSelector.java backend/src/main/java/com/eatnow/backend/coupon/service/UserCouponVoFactory.java backend/src/main/java/com/eatnow/backend/coupon/entity/UserCoupon.java backend/src/main/java/com/eatnow/backend/coupon/vo/UserCouponVo.java backend/src/test/java/com/eatnow/backend/coupon/service/CouponTemplateIssuerTest.java backend/src/test/java/com/eatnow/backend/coupon/service/CouponDrawSelectorTest.java
git commit -m "feat: add coupon reward issuance primitives"
```

## Task 4: Build Point Accounting and Daily Draw Backend Flow

**Files:**
- Create: `backend/src/test/java/com/eatnow/backend/coupon/service/CouponPointServiceTest.java`
- Create: `backend/src/test/java/com/eatnow/backend/coupon/service/CouponDrawActivityServiceTest.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/CouponPointService.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawActivityService.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponDrawHomeVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponDrawResultVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponExchangePreviewVo.java`

- [ ] **Step 1: Write the failing point grant test**

```java
@Test
void grantsMissCompensationIntoAccountAndLedger() {
    when(pointAccountMapper.selectOne(any())).thenReturn(null);
    when(pointAccountMapper.insert(any(PointAccount.class))).thenAnswer(invocation -> {
        PointAccount account = invocation.getArgument(0);
        account.setId(77L);
        return 1;
    });

    PointAccount account = service.grant(8L, 15, "COUPON_DRAW_MISS", 99L, "Daily draw miss");

    assertThat(account.getBalance()).isEqualTo(15);
    verify(pointLedgerMapper).insert(argThat(ledger ->
            ledger.getChangeAmount() == 15
                    && ledger.getBalanceAfter() == 15
                    && "COUPON_DRAW_MISS".equals(ledger.getSourceType())));
}
```

- [ ] **Step 2: Write the failing duplicate daily draw test**

```java
@Test
void rejectsSecondDrawForSameUserAndDay() {
    SecurityContextHolder.getContext().setAuthentication(student(8L));
    CouponDrawRecord existing = new CouponDrawRecord();
    existing.setId(41L);
    when(drawRecordMapper.selectOne(any())).thenReturn(existing);

    assertThatThrownBy(() -> service.drawToday())
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("already drew today");
}
```

- [ ] **Step 3: Write the failing miss-result test**

```java
@Test
void missResultCreatesRecordAndAwardsConfiguredPoints() {
    SecurityContextHolder.getContext().setAuthentication(student(8L));
    when(drawRecordMapper.selectOne(any())).thenReturn(null);
    when(drawPoolMapper.selectOne(any())).thenReturn(activePool(5L));
    when(drawPoolItemMapper.selectList(any())).thenReturn(List.of(pointItem(7L, 5L, 20)));
    when(selector.select(anyList(), any())).thenReturn(pointItem(7L, 5L, 20));
    when(pointService.grant(8L, 20, "COUPON_DRAW_MISS", null, "Daily coupon draw miss"))
            .thenReturn(account(8L, 20));

    CouponDrawResultVo result = service.drawToday();

    assertThat(result.getResultType()).isEqualTo("POINT_COMPENSATION");
    assertThat(result.getPointAmount()).isEqualTo(20);
    verify(drawRecordMapper).insert(any(CouponDrawRecord.class));
}
```

- [ ] **Step 4: Run the focused draw tests to verify they fail**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponPointServiceTest,CouponDrawActivityServiceTest test
```

Expected: FAIL because the point and draw services do not exist yet.

- [ ] **Step 5: Implement point accounting**

The service should create missing accounts, apply changes, and write ledgers in one service boundary:

```java
@Service
@RequiredArgsConstructor
public class CouponPointService {

    private final PointAccountMapper pointAccountMapper;
    private final PointLedgerMapper pointLedgerMapper;

    public PointAccount grant(Long userId, int amount, String sourceType, Long sourceId, String remark) {
        PointAccount account = getOrCreate(userId);
        account.setBalance(account.getBalance() + amount);
        pointAccountMapper.updateById(account);
        writeLedger(userId, amount, account.getBalance(), sourceType, sourceId, remark);
        return account;
    }

    public PointAccount deduct(Long userId, int amount, String sourceType, Long sourceId, String remark) {
        PointAccount account = getOrCreate(userId);
        if (account.getBalance() < amount) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "points are insufficient");
        }
        account.setBalance(account.getBalance() - amount);
        pointAccountMapper.updateById(account);
        writeLedger(userId, -amount, account.getBalance(), sourceType, sourceId, remark);
        return account;
    }
}
```

- [ ] **Step 6: Implement transactional daily draw flow**

The draw service should:

```java
@Transactional
public CouponDrawResultVo drawToday() {
    Long userId = SecurityUtils.getCurrentUserId();
    LocalDate drawDate = LocalDate.now(clock);
    rejectExistingRecord(userId, drawDate);
    CouponDrawPool pool = getActivePool();
    CouponDrawPoolItem item = selector.select(loadItems(pool.getId()), bound -> random.nextInt(bound));
    if ("POINT_COMPENSATION".equals(item.getResultType())) {
        CouponDrawRecord record = createRecord(userId, pool, item, drawDate);
        drawRecordMapper.insert(record);
        PointAccount account = pointService.grant(
                userId,
                item.getPointAmount(),
                "COUPON_DRAW_MISS",
                record.getId(),
                "Daily coupon draw miss"
        );
        return CouponDrawResultVo.pointCompensation(record.getId(), item.getPointAmount(), account.getBalance());
    }
    CouponTemplate template = getActiveTemplate(item.getCouponTemplateId());
    deductDrawInventory(item);
    UserCoupon coupon = issuer.issue(userId, template, "COUPON_DRAW", LocalDateTime.now(clock));
    userCouponMapper.insert(coupon);
    CouponDrawRecord record = createCouponRecord(userId, pool, item, drawDate, coupon.getId());
    drawRecordMapper.insert(record);
    return CouponDrawResultVo.coupon(record.getId(), userCouponVoFactory.from(coupon));
}
```

Expose a homepage query that returns `canDrawToday`, stored daily result summary, point balance, and exchange previews.

- [ ] **Step 7: Run the focused draw tests**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponPointServiceTest,CouponDrawActivityServiceTest test
```

Expected: PASS.

- [ ] **Step 8: Commit point and daily draw backend flow**

```powershell
git add -- backend/src/main/java/com/eatnow/backend/coupon/service/CouponPointService.java backend/src/main/java/com/eatnow/backend/coupon/service/CouponDrawActivityService.java backend/src/main/java/com/eatnow/backend/coupon/vo/CouponDrawHomeVo.java backend/src/main/java/com/eatnow/backend/coupon/vo/CouponDrawResultVo.java backend/src/main/java/com/eatnow/backend/coupon/vo/CouponExchangePreviewVo.java backend/src/test/java/com/eatnow/backend/coupon/service/CouponPointServiceTest.java backend/src/test/java/com/eatnow/backend/coupon/service/CouponDrawActivityServiceTest.java
git commit -m "feat: add daily coupon draw backend flow"
```

## Task 5: Add Exchange Backend Flow and Coupon Activity APIs

**Files:**
- Create: `backend/src/test/java/com/eatnow/backend/coupon/service/CouponExchangeServiceTest.java`
- Create: `backend/src/test/java/com/eatnow/backend/coupon/controller/CouponActivityControllerTest.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/service/CouponExchangeService.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/controller/CouponDrawController.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/controller/CouponExchangeController.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponExchangeCatalogVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponExchangeItemVo.java`
- Create: `backend/src/main/java/com/eatnow/backend/coupon/vo/CouponExchangeResultVo.java`

- [ ] **Step 1: Write the failing exchange success test**

```java
@Test
void redeemDeductsPointsAndIssuesTemplateCoupon() {
    SecurityContextHolder.getContext().setAuthentication(student(8L));
    when(exchangeItemMapper.selectOne(any())).thenReturn(activeExchangeItem(12L, 9L, 100));
    when(templateMapper.selectById(9L)).thenReturn(activeTemplate(9L));
    when(pointService.deduct(8L, 100, "COUPON_EXCHANGE", 12L, "Coupon point exchange"))
            .thenReturn(account(8L, 25));
    when(userCouponMapper.insert(any(UserCoupon.class))).thenAnswer(invocation -> {
        UserCoupon coupon = invocation.getArgument(0);
        coupon.setId(66L);
        return 1;
    });

    CouponExchangeResultVo result = service.redeem(12L);

    assertThat(result.getPointBalance()).isEqualTo(25);
    assertThat(result.getCoupon().getId()).isEqualTo(66L);
    verify(exchangeItemMapper).update(any(), any());
}
```

- [ ] **Step 2: Write the failing controller contract test**

```java
@WebMvcTest({CouponDrawController.class, CouponExchangeController.class})
class CouponActivityControllerTest {

    @Test
    void drawHomeAndExchangeRoutesUseDedicatedCouponActivityEndpoints() throws Exception {
        when(drawService.home()).thenReturn(new CouponDrawHomeVo());
        when(exchangeService.catalog()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/coupon-draw/home"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/coupon-exchange/items"))
                .andExpect(status().isOk());
    }
}
```

- [ ] **Step 3: Run the focused tests to verify they fail**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponExchangeServiceTest,CouponActivityControllerTest test
```

Expected: FAIL because the exchange service and controllers do not exist yet.

- [ ] **Step 4: Implement exchange catalog and redemption**

```java
@Transactional
public CouponExchangeResultVo redeem(Long exchangeItemId) {
    Long userId = SecurityUtils.getCurrentUserId();
    CouponExchangeItem item = getActiveExchangeItem(exchangeItemId);
    CouponTemplate template = getActiveTemplate(item.getCouponTemplateId());
    deductExchangeInventory(item);
    PointAccount account = pointService.deduct(
            userId,
            item.getPointCost(),
            "COUPON_EXCHANGE",
            item.getId(),
            "Coupon point exchange"
    );
    UserCoupon coupon = issuer.issue(userId, template, "POINT_EXCHANGE", LocalDateTime.now(clock));
    userCouponMapper.insert(coupon);
    return new CouponExchangeResultVo(userCouponVoFactory.from(coupon), account.getBalance());
}
```

The catalog query should map active exchange items with coupon-template summaries and point balance for page rendering.

- [ ] **Step 5: Add dedicated draw and exchange controllers**

```java
@RestController
@RequestMapping("/api/v1/coupon-draw")
@RequiredArgsConstructor
public class CouponDrawController {

    private final CouponDrawActivityService couponDrawActivityService;

    @GetMapping("/home")
    public ApiResponse<CouponDrawHomeVo> home() {
        return ApiResponse.success(couponDrawActivityService.home());
    }

    @PostMapping("/draw")
    public ApiResponse<CouponDrawResultVo> draw() {
        return ApiResponse.success(couponDrawActivityService.drawToday());
    }
}
```

```java
@RestController
@RequestMapping("/api/v1/coupon-exchange")
@RequiredArgsConstructor
public class CouponExchangeController {

    private final CouponExchangeService couponExchangeService;

    @GetMapping("/items")
    public ApiResponse<CouponExchangeCatalogVo> items() {
        return ApiResponse.success(couponExchangeService.catalog());
    }

    @PostMapping("/items/{id}/redeem")
    public ApiResponse<CouponExchangeResultVo> redeem(@PathVariable Long id) {
        return ApiResponse.success(couponExchangeService.redeem(id));
    }
}
```

- [ ] **Step 6: Run the focused tests**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponExchangeServiceTest,CouponActivityControllerTest test
```

Expected: PASS.

- [ ] **Step 7: Commit exchange flow and APIs**

```powershell
git add -- backend/src/main/java/com/eatnow/backend/coupon/service/CouponExchangeService.java backend/src/main/java/com/eatnow/backend/coupon/controller/CouponDrawController.java backend/src/main/java/com/eatnow/backend/coupon/controller/CouponExchangeController.java backend/src/main/java/com/eatnow/backend/coupon/vo backend/src/test/java/com/eatnow/backend/coupon/service/CouponExchangeServiceTest.java backend/src/test/java/com/eatnow/backend/coupon/controller/CouponActivityControllerTest.java
git commit -m "feat: add coupon draw and exchange APIs"
```

## Task 6: Register Frontend Routes and Build the Coupon Draw Page

**Files:**
- Create: `frontend-MiniProgram/tests/coupon-draw-activity.test.mjs`
- Modify: `frontend-MiniProgram/pages.json`
- Modify: `frontend-MiniProgram/services/student.js`
- Create: `frontend-MiniProgram/pages/coupon-draw/index.vue`

- [ ] **Step 1: Write the failing frontend contract test for draw routes and page states**

```javascript
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'

const pagesConfig = JSON.parse(readFileSync(new URL('../pages.json', import.meta.url), 'utf8'))
const services = readFileSync(new URL('../services/student.js', import.meta.url), 'utf8')
const drawPage = readFileSync(new URL('../pages/coupon-draw/index.vue', import.meta.url), 'utf8')

test('coupon draw routes and service calls are registered', () => {
  assert.equal(pagesConfig.pages.some((page) => page.path === 'pages/coupon-draw/index'), true)
  assert.match(services, /\/api\/v1\/coupon-draw\/home/)
  assert.match(services, /\/api\/v1\/coupon-draw\/draw/)
})

test('coupon draw page covers daily draw and point compensation states', () => {
  assert.match(drawPage, /canDrawToday/)
  assert.match(drawPage, /POINT_COMPENSATION/)
  assert.match(drawPage, /goExchange/)
  assert.match(drawPage, /exchangePreview/)
})
```

- [ ] **Step 2: Run the frontend test to verify it fails**

Run:

```powershell
node --test frontend-MiniProgram/tests/coupon-draw-activity.test.mjs
```

Expected: FAIL because the new pages and service calls do not exist yet.

- [ ] **Step 3: Register the draw page and service methods**

Add the page registration:

```json
{
  "path": "pages/coupon-draw/index",
  "style": {
    "navigationBarTitleText": "每日抽券"
  }
}
```

Add service calls:

```javascript
export function fetchCouponDrawHome() {
  return request({ url: '/api/v1/coupon-draw/home', auth: true })
}

export function drawDailyCoupon() {
  return request({ url: '/api/v1/coupon-draw/draw', method: 'POST', auth: true })
}
```

- [ ] **Step 4: Build the draw page state machine**

Use page state that makes the backend authoritative:

```javascript
data() {
  return {
    loading: false,
    drawing: false,
    home: { canDrawToday: false, pointBalance: 0, exchangePreview: [] },
    result: null
  }
},
async onShow() {
  await this.loadHome()
},
methods: {
  async loadHome() {
    this.loading = true
    try {
      this.home = await fetchCouponDrawHome()
      this.result = this.home.todayResult || null
    } finally {
      this.loading = false
    }
  },
  async draw() {
    if (this.drawing || !this.home.canDrawToday || !this.requireLogin()) return
    this.drawing = true
    try {
      this.result = await drawDailyCoupon()
      await this.loadHome()
    } finally {
      this.drawing = false
    }
  },
  goExchange() {
    uni.navigateTo({ url: '/pages/coupon-exchange/index' })
  }
}
```

The template should show available, drawing, coupon win, point-compensation, already-drew, point balance, exchange preview, and exchange-entry states.

- [ ] **Step 5: Run the frontend draw contract test**

Run:

```powershell
node --test frontend-MiniProgram/tests/coupon-draw-activity.test.mjs
```

Expected: PASS for the draw-page assertions introduced in Step 1.

- [ ] **Step 6: Commit draw page scaffolding**

```powershell
git add -- frontend-MiniProgram/tests/coupon-draw-activity.test.mjs frontend-MiniProgram/pages.json frontend-MiniProgram/services/student.js frontend-MiniProgram/pages/coupon-draw/index.vue
git commit -m "feat: add daily coupon draw page"
```

## Task 7: Build the Exchange Detail Page and Lottery Floating Entry

**Files:**
- Modify: `frontend-MiniProgram/tests/coupon-draw-activity.test.mjs`
- Modify: `frontend-MiniProgram/pages.json`
- Modify: `frontend-MiniProgram/services/student.js`
- Create: `frontend-MiniProgram/pages/coupon-exchange/index.vue`
- Modify: `frontend-MiniProgram/pages/lottery/index.vue`
- Modify: `frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs`

- [ ] **Step 1: Extend the failing frontend contract test for exchange and entry**

```javascript
const exchangePage = readFileSync(new URL('../pages/coupon-exchange/index.vue', import.meta.url), 'utf8')
const lotteryPage = readFileSync(new URL('../pages/lottery/index.vue', import.meta.url), 'utf8')

test('coupon exchange catalog and redeem calls are exposed', () => {
  assert.equal(pagesConfig.pages.some((page) => page.path === 'pages/coupon-exchange/index'), true)
  assert.match(services, /\/api\/v1\/coupon-exchange\/items/)
  assert.match(services, /redeemCouponExchangeItem/)
  assert.match(exchangePage, /pointBalance/)
  assert.match(exchangePage, /redeem/)
})

test('lottery page exposes floating daily coupon entry', () => {
  assert.match(lotteryPage, /coupon-float-entry/)
  assert.match(lotteryPage, /goCouponDraw/)
  assert.match(lotteryPage, /\/pages\/coupon-draw\/index/)
})
```

- [ ] **Step 2: Run frontend tests to verify the new assertions fail**

Run:

```powershell
node --test frontend-MiniProgram/tests/coupon-draw-activity.test.mjs frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: FAIL because the exchange page and floating entry do not exist yet.

- [ ] **Step 3: Register exchange page and service methods**

Add:

```javascript
export function fetchCouponExchangeCatalog() {
  return request({ url: '/api/v1/coupon-exchange/items', auth: true })
}

export function redeemCouponExchangeItem(id) {
  return request({ url: `/api/v1/coupon-exchange/items/${id}/redeem`, method: 'POST', auth: true })
}
```

- [ ] **Step 4: Build the exchange page**

Use state shaped for catalog refresh after redemption:

```javascript
data() {
  return {
    loading: false,
    redeemingId: null,
    pointBalance: 0,
    items: []
  }
},
async onShow() {
  await this.loadCatalog()
},
methods: {
  async loadCatalog() {
    const catalog = await fetchCouponExchangeCatalog()
    this.pointBalance = catalog.pointBalance || 0
    this.items = catalog.items || []
  },
  async redeem(item) {
    if (this.redeemingId || item.pointCost > this.pointBalance) return
    this.redeemingId = item.id
    try {
      const result = await redeemCouponExchangeItem(item.id)
      this.pointBalance = result.pointBalance
      uni.showToast({ title: '兑换成功', icon: 'success' })
      await this.loadCatalog()
    } finally {
      this.redeemingId = null
    }
  }
}
```

- [ ] **Step 5: Add the floating entry on the lottery page**

Add a page-local entry method:

```javascript
goCouponDraw() {
  if (!this.requireLogin()) return
  uni.navigateTo({ url: '/pages/coupon-draw/index' })
}
```

Add a compact floating entry outside the primary draw button:

```html
<view class="coupon-float-entry" @tap="goCouponDraw">
  <text class="coupon-float-title">每日抽券</text>
  <text class="coupon-float-sub">今天也试试手气</text>
</view>
```

- [ ] **Step 6: Run focused frontend tests**

Run:

```powershell
node --test frontend-MiniProgram/tests/coupon-draw-activity.test.mjs frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: PASS.

- [ ] **Step 7: Commit exchange page and lottery entry**

```powershell
git add -- frontend-MiniProgram/tests/coupon-draw-activity.test.mjs frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs frontend-MiniProgram/pages.json frontend-MiniProgram/services/student.js frontend-MiniProgram/pages/coupon-exchange/index.vue frontend-MiniProgram/pages/lottery/index.vue
git commit -m "feat: add coupon exchange page and entry"
```

## Task 8: Verify the Integrated Coupon Draw Flow

**Files:**
- Verify only

- [ ] **Step 1: Run backend coupon-focused tests**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponDrawActivitySchemaContractTest,CouponTemplateIssuerTest,CouponDrawSelectorTest,CouponPointServiceTest,CouponDrawActivityServiceTest,CouponExchangeServiceTest,CouponActivityControllerTest test
```

Expected: PASS with zero failing tests.

- [ ] **Step 2: Run the existing backend order coupon test surface**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=CouponServiceAccessTest,LotteryCouponGrantPolicyTest,OrderPriceCalculatorTest test
```

Expected: PASS with zero failing tests.

- [ ] **Step 3: Run frontend page contract tests**

Run:

```powershell
node --test frontend-MiniProgram/tests/coupon-draw-activity.test.mjs frontend-MiniProgram/tests/lottery-page-rewrite.test.mjs
```

Expected: PASS with zero failing tests.

- [ ] **Step 4: Inspect the feature diff before final staging**

Run:

```powershell
git status --short
git diff --stat
```

Expected: only task-owned coupon draw activity paths are included in the branch commits or remaining verification edits.

- [ ] **Step 5: Commit any verification-only fixes separately**

If verification produces required fixes, stage only those focused paths and use:

```powershell
git commit -m "test: verify coupon draw activity flow"
```

Skip this commit if verification needs no new edits.

## Plan Self-Review

- Spec coverage:
  - Task 2 covers the segmented SQL migration, database-configured templates, pools, point storage, exchange storage, and future admin attachment points.
  - Tasks 3 through 5 cover template-backed issuance, daily draw limit enforcement, miss compensation, point ledgers, exchange redemption, inventory checks, and dedicated APIs.
  - Tasks 6 and 7 cover the floating lottery-page entry, focused coupon draw page, lightweight preview, and dedicated exchange detail page.
  - Task 8 covers regression verification around the existing order coupon path and lottery page tests.
- Placeholder scan:
  - The plan uses concrete SQL, tests, service snippets, commands, expected results, and commit commands.
- Type consistency:
  - Backend service names, result kinds `COUPON` and `POINT_COMPENSATION`, response VO names, frontend routes, and service endpoint paths match across the tasks.
