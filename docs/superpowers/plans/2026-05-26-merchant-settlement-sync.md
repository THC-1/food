# Merchant Settlement Sync Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Credit a merchant balance and write an auditable ledger row when a student completes a paid preparing order.

**Architecture:** Add focused settlement tables and a `MerchantSettlementService` that owns account creation, balance increment, ledger writing, and idempotency. `OrderService.complete` stays responsible for order state transitions and delegates the money movement after a guarded status update succeeds.

**Tech Stack:** Spring Boot, MyBatis-Plus, MySQL SQL migrations, JUnit 5, Mockito, AssertJ.

---

## File Structure

- Create `database/13_merchant_settlement_sync.sql`: migration for settlement account and ledger tables.
- Modify `database/当前完整数据库结构.sql`: keep the full schema document aligned with the migration.
- Create `backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementAccount.java`: MyBatis-Plus entity for account rows.
- Create `backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementLedger.java`: MyBatis-Plus entity for ledger rows.
- Create `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementAccountMapper.java`: account mapper.
- Create `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementLedgerMapper.java`: ledger mapper.
- Create `backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java`: settlement transaction helper.
- Modify `backend/src/main/java/com/eatnow/backend/order/service/OrderService.java`: inject settlement service and call it on successful completion.
- Modify `backend/src/test/java/com/eatnow/backend/order/service/OrderCompletionServiceTest.java`: order completion integration-with-service behavior.
- Create `backend/src/test/java/com/eatnow/backend/merchant/service/MerchantSettlementServiceTest.java`: settlement service behavior.

## Task 1: Order Completion Delegation

**Files:**
- Modify: `backend/src/test/java/com/eatnow/backend/order/service/OrderCompletionServiceTest.java`
- Modify: `backend/src/main/java/com/eatnow/backend/order/service/OrderService.java`

- [ ] **Step 1: Write the failing test**

Add a mocked `MerchantSettlementService` to `OrderCompletionServiceTest`, update the `OrderService` constructor, and assert completed paid preparing orders settle exactly once:

```java
private final MerchantSettlementService merchantSettlementService = mock(MerchantSettlementService.class);
private final OrderService orderService = new OrderService(
        orderMapper,
        userCouponMapper,
        priceCalculator,
        merchantSettlementService
);

@Test
void completeSettlesPaidPreparingOrderForMerchant() {
    loginStudent(8L);
    MealOrder preparingOrder = order(12L, "PREPARING", "PAID");
    preparingOrder.setMerchantId(3L);
    preparingOrder.setPayAmount(new BigDecimal("18.50"));
    OrderVo completedOrder = new OrderVo();
    completedOrder.setId(12L);
    completedOrder.setOrderStatus("COMPLETED");
    completedOrder.setCompletedAt(LocalDateTime.now());
    when(orderMapper.selectOne(any())).thenReturn(preparingOrder);
    when(orderMapper.update(isNull(), any())).thenReturn(1);
    when(orderMapper.selectOwnedDetail(12L, 8L)).thenReturn(completedOrder);

    OrderVo result = orderService.complete(12L);

    assertThat(result).isSameAs(completedOrder);
    verify(merchantSettlementService).settleCompletedOrder(preparingOrder);
}
```

Add a second test that already completed orders do not settle:

```java
@Test
void completeDoesNotSettleAlreadyCompletedOrderAgain() {
    loginStudent(8L);
    when(orderMapper.selectOne(any())).thenReturn(order(12L, "COMPLETED", "PAID"));
    OrderVo completedOrder = new OrderVo();
    completedOrder.setId(12L);
    completedOrder.setOrderStatus("COMPLETED");
    when(orderMapper.selectOwnedDetail(12L, 8L)).thenReturn(completedOrder);

    OrderVo result = orderService.complete(12L);

    assertThat(result).isSameAs(completedOrder);
    verify(merchantSettlementService, never()).settleCompletedOrder(any());
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
.\mvnw -Dtest=OrderCompletionServiceTest test
```

Expected: compilation fails because `MerchantSettlementService` does not exist and the `OrderService` constructor does not accept it.

- [ ] **Step 3: Write minimal implementation**

Create a service class with the method signature:

```java
@Service
@RequiredArgsConstructor
public class MerchantSettlementService {
    public void settleCompletedOrder(MealOrder order) {
    }
}
```

Inject it into `OrderService` and call it only when the guarded update returns `1`.

- [ ] **Step 4: Run test to verify it passes**

Run:

```powershell
cd backend
.\mvnw -Dtest=OrderCompletionServiceTest test
```

Expected: `Tests run: 3, Failures: 0, Errors: 0`.

## Task 2: Settlement Service Core Behavior

**Files:**
- Create: `backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementAccount.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementLedger.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementAccountMapper.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/mapper/MerchantSettlementLedgerMapper.java`
- Create: `backend/src/test/java/com/eatnow/backend/merchant/service/MerchantSettlementServiceTest.java`
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java`

- [ ] **Step 1: Write failing settlement tests**

Test first that a new account is created, incremented, and a ledger row is inserted:

```java
@Test
void settleCompletedOrderCreatesAccountCreditsBalanceAndWritesLedger() {
    MealOrder order = completedOrder(12L, 3L, "18.50");
    when(ledgerMapper.exists(any())).thenReturn(false);
    when(accountMapper.selectOne(any())).thenReturn(null);
    when(accountMapper.insert(any())).thenAnswer(invocation -> {
        MerchantSettlementAccount account = invocation.getArgument(0);
        account.setId(7L);
        return 1;
    });
    when(accountMapper.selectOne(any())).thenAnswer(invocation -> {
        MerchantSettlementAccount account = new MerchantSettlementAccount();
        account.setId(7L);
        account.setMerchantId(3L);
        account.setAvailableBalance(new BigDecimal("18.50"));
        account.setTotalSettledAmount(new BigDecimal("18.50"));
        return account;
    });

    merchantSettlementService.settleCompletedOrder(order);

    verify(accountMapper).insert(any(MerchantSettlementAccount.class));
    verify(accountMapper).update(isNull(), any());
    verify(ledgerMapper).insert(argThat(ledger ->
            ledger.getMerchantId().equals(3L)
                    && ledger.getOrderId().equals(12L)
                    && ledger.getAmount().compareTo(new BigDecimal("18.50")) == 0
                    && ledger.getBalanceAfter().compareTo(new BigDecimal("18.50")) == 0
                    && "ORDER_COMPLETED".equals(ledger.getSettlementType())
    ));
}
```

Test idempotency:

```java
@Test
void settleCompletedOrderSkipsWhenLedgerAlreadyExists() {
    MealOrder order = completedOrder(12L, 3L, "18.50");
    when(ledgerMapper.exists(any())).thenReturn(true);

    merchantSettlementService.settleCompletedOrder(order);

    verify(accountMapper, never()).insert(any());
    verify(accountMapper, never()).update(any(), any());
    verify(ledgerMapper, never()).insert(any());
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```powershell
cd backend
.\mvnw -Dtest=MerchantSettlementServiceTest test
```

Expected: compilation fails until entities and mappers exist, then behavior fails until service logic is implemented.

- [ ] **Step 3: Implement entities and mappers**

Create entity fields matching the schema:

```java
private Long id;
private Long merchantId;
private BigDecimal availableBalance;
private BigDecimal totalSettledAmount;
private LocalDateTime createdAt;
private LocalDateTime updatedAt;
```

```java
private Long id;
private Long merchantId;
private Long orderId;
private String settlementType;
private BigDecimal amount;
private BigDecimal balanceAfter;
private LocalDateTime settledAt;
private LocalDateTime createdAt;
```

Both mapper interfaces extend `BaseMapper`.

- [ ] **Step 4: Implement service logic**

Use `ledgerMapper.exists(order_id)` first. If absent, ensure an account row exists, increment balances with a guarded `LambdaUpdateWrapper`, read the account, then insert the ledger.

- [ ] **Step 5: Run tests to verify they pass**

Run:

```powershell
cd backend
.\mvnw -Dtest=MerchantSettlementServiceTest test
```

Expected: `Tests run: 2, Failures: 0, Errors: 0`.

## Task 3: Database Schema

**Files:**
- Create: `database/13_merchant_settlement_sync.sql`
- Modify: `database/当前完整数据库结构.sql`

- [ ] **Step 1: Add migration SQL**

Create `merchant_settlement_account` and `merchant_settlement_ledger` with `DECIMAL(10, 2)`, foreign keys to `merchant` and `meal_order`, unique `merchant_id` on account, unique `order_id` on ledger, and merchant/time indexes.

- [ ] **Step 2: Update full schema**

Insert the same table definitions into `database/当前完整数据库结构.sql` near `meal_order` or merchant tables so the full schema remains current.

- [ ] **Step 3: Review SQL syntax**

Run:

```powershell
Select-String -Path database\13_merchant_settlement_sync.sql -Pattern 'merchant_settlement_account|merchant_settlement_ledger|uk_merchant_settlement_ledger_order'
```

Expected: each table and unique order index appears.

## Task 4: Focused Regression Run

**Files:**
- All files from Tasks 1-3.

- [ ] **Step 1: Run order and settlement tests**

Run:

```powershell
cd backend
.\mvnw -Dtest=OrderCompletionServiceTest,MerchantSettlementServiceTest test
```

Expected: all selected tests pass.

- [ ] **Step 2: Run backend test suite**

Run:

```powershell
cd backend
.\mvnw test
```

Expected: test suite exits with code 0.

- [ ] **Step 3: Review git diff**

Run:

```powershell
git status --short
git diff -- backend/src/main/java/com/eatnow/backend/order/service/OrderService.java
git diff -- backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java
```

Expected: only settlement-related files are changed.
