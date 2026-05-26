# WeixinPay Monitor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a lightweight Python CLI tool that screenshot+OCR monitors the PC WeChat "微信支付" window and POSTs payment data to a new backend endpoint.

**Architecture:** Two-file Python tool (`main.py` + `monitor.py`) using pywin32/OpenCV/PaddleOCR, plus a new backend POST endpoint with API-key auth. Dedup via `processed.json` on the Python side and `transaction_no` unique constraint on the backend side.

**Tech Stack:** Python 3.x (pywin32, opencv-python, paddleocr, requests), Java/Spring Boot (existing MyBatis-Plus stack), MySQL migration.

---

### Task 1: Database migration — add transaction_no to ledger

**Files:**
- Create: `database/14_weixinpay_notify.sql`

- [ ] **Step 1: Write the migration SQL**

```sql
-- 14_weixinpay_notify.sql
-- Add transaction_no column for WeChat payment notifications.
-- Replace single-column order_id unique index with composite (order_id, transaction_no)
-- so both order-completed and wechat-notify settlements can coexist.
-- transaction_no uses '' (empty string) as sentinel instead of NULL so the
-- composite UNIQUE index actually enforces uniqueness (MySQL treats NULL as
-- distinct in unique indexes).
-- The FK on order_id is intentionally not recreated: WeChat payment rows use
-- order_id=0 which has no corresponding meal_order row.

ALTER TABLE merchant_settlement_ledger
    DROP FOREIGN KEY fk_merchant_settlement_ledger_order,
    DROP INDEX uk_merchant_settlement_ledger_order,
    ADD COLUMN transaction_no VARCHAR(64) NOT NULL DEFAULT '' AFTER order_id,
    ADD UNIQUE INDEX uk_merchant_settlement_ledger_order_txn (order_id, transaction_no);
```

- [ ] **Step 2: Commit**

```bash
git add database/14_weixinpay_notify.sql
git commit -m "feat: add transaction_no column to settlement ledger for wechat payments"
```

---

### Task 2: Update entity and create request DTO

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementLedger.java`
- Create: `backend/src/main/java/com/eatnow/backend/merchant/dto/WechatNotifyRequest.java`

- [ ] **Step 1: Add transactionNo field to entity**

Read the file first, then add the new field after `orderId`:

```java
package com.eatnow.backend.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("merchant_settlement_ledger")
public class MerchantSettlementLedger {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;
    private Long orderId;
    private String transactionNo;
    private String settlementType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
}
```

The only change is adding `private String transactionNo;` after `private Long orderId;`.

- [ ] **Step 2: Create WechatNotifyRequest DTO**

```java
package com.eatnow.backend.merchant.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WechatNotifyRequest {

    @NotNull
    private Long merchantId;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal amount;

    @NotBlank
    private String transactionNo;

    @NotNull
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime transactedAt;
}
```

- [ ] **Step 3: Verify compilation**

```bash
cd backend && ./mvnw compile -q
```

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/merchant/entity/MerchantSettlementLedger.java \
        backend/src/main/java/com/eatnow/backend/merchant/dto/WechatNotifyRequest.java
git commit -m "feat: add transactionNo to ledger entity and create wechat notify DTO"
```

---

### Task 3: Add config property and service method

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java`
- Modify: `backend/src/main/resources/application.properties`

- [ ] **Step 1: Add weixinpay.api-key to application.properties**

Add this line at the end of `application.properties`:

```
# WeChat payment monitor API key (change in production)
weixinpay.api-key=changeme
```

- [ ] **Step 2: Add processWechatNotification method to service**

Add the following method to `MerchantSettlementService.java` (after the existing public methods, before `getCurrentMerchantId`):

```java
@Transactional
public void processWechatNotification(Long merchantId, BigDecimal amount,
                                       String transactionNo, LocalDateTime transactedAt) {
    // Check duplicate by transaction number
    MerchantSettlementLedger existing = ledgerMapper.selectOne(
            new LambdaQueryWrapper<MerchantSettlementLedger>()
                    .eq(MerchantSettlementLedger::getTransactionNo, transactionNo));
    if (existing != null) {
        throw new BusinessException(HttpStatus.CONFLICT, "Transaction already processed");
    }

    ensureAccount(merchantId);

    MerchantSettlementAccount account = accountMapper.selectOne(
            new LambdaQueryWrapper<MerchantSettlementAccount>()
                    .eq(MerchantSettlementAccount::getMerchantId, merchantId));

    BigDecimal newBalance = account.getAvailableBalance().add(amount);

    account.setAvailableBalance(newBalance);
    account.setTotalSettledAmount(account.getTotalSettledAmount().add(amount));
    account.setUpdatedAt(LocalDateTime.now());
    accountMapper.updateById(account);

    MerchantSettlementLedger ledger = new MerchantSettlementLedger();
    ledger.setMerchantId(merchantId);
    ledger.setTransactionNo(transactionNo);
    ledger.setSettlementType("WECHAT_NOTIFY");
    ledger.setAmount(amount);
    ledger.setBalanceAfter(newBalance);
    ledger.setSettledAt(transactedAt);
    ledger.setCreatedAt(LocalDateTime.now());
    ledgerMapper.insert(ledger);
}
```

This method needs the following imports added (if not already present):
- `com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper`
- `com.eatnow.backend.merchant.entity.MerchantSettlementAccount`
- `com.eatnow.backend.merchant.entity.MerchantSettlementLedger`
- `com.eatnow.backend.common.exception.BusinessException`
- `org.springframework.http.HttpStatus`
- `java.time.LocalDateTime`

Likely most of these are already imported. Check and add only what's missing.

- [ ] **Step 3: Verify compilation**

```bash
cd backend && ./mvnw compile -q
```

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/merchant/service/MerchantSettlementService.java \
        backend/src/main/resources/application.properties
git commit -m "feat: add wechat payment notification processing to settlement service"
```

---

### Task 4: Add POST endpoint to controller

**Files:**
- Modify: `backend/src/main/java/com/eatnow/backend/merchant/controller/MerchantSettlementController.java`

- [ ] **Step 1: Add the wechat-notify endpoint**

Add after the existing endpoints in `MerchantSettlementController.java`:

```java
@Value("${weixinpay.api-key}")
private String weixinpayApiKey;

@PostMapping("/wechat-notify")
public ApiResponse<Void> wechatNotify(
        @RequestHeader("X-API-Key") String apiKey,
        @Valid @RequestBody WechatNotifyRequest request) {
    if (!weixinpayApiKey.equals(apiKey)) {
        return ApiResponse.error(401, "Invalid API key");
    }
    merchantSettlementService.processWechatNotification(
            request.getMerchantId(),
            request.getAmount(),
            request.getTransactionNo(),
            request.getTransactedAt());
    return ApiResponse.success();
}
```

New imports needed:
- `org.springframework.beans.factory.annotation.Value`
- `org.springframework.web.bind.annotation.PostMapping`
- `org.springframework.web.bind.annotation.RequestBody`
- `org.springframework.web.bind.annotation.RequestHeader`
- `jakarta.validation.Valid`
- `com.eatnow.backend.merchant.dto.WechatNotifyRequest`

- [ ] **Step 2: Verify compilation**

```bash
cd backend && ./mvnw compile -q
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/eatnow/backend/merchant/controller/MerchantSettlementController.java
git commit -m "feat: add wechat-notify POST endpoint for payment monitor"
```

---

### Task 5: Create config.json

**Files:**
- Create: `weixinpay/config.json`

- [ ] **Step 1: Write config.json**

```json
{
  "window_title": "微信支付",
  "scan_interval": 5,
  "merchant_id": 1,
  "backend": {
    "url": "http://localhost:8080/api/v1/merchant/settlement/wechat-notify",
    "api_key": "changeme"
  },
  "crop": {
    "top": 60,
    "bottom": 200,
    "left": 10,
    "right": 10
  },
  "debug": false
}
```

- [ ] **Step 2: Commit**

```bash
git add weixinpay/config.json
git commit -m "feat: add weixinpay monitor config"
```

---

### Task 6: Create monitor.py — screenshot + OCR + regex

**Files:**
- Create: `weixinpay/monitor.py`

- [ ] **Step 1: Write monitor.py**

```python
"""Window screenshot capture, OCR, and payment text parsing."""
import re
import os
from datetime import datetime

import cv2
import numpy as np
from paddleocr import PaddleOCR
import win32gui
import win32ui
import win32con


# Lazy-init OCR to avoid loading model before needed
_ocr = None


def _get_ocr():
    global _ocr
    if _ocr is None:
        _ocr = PaddleOCR(lang="ch", use_angle_cls=False, show_log=False)
    return _ocr


def find_window(title):
    """Find window handle by title substring match. Returns hwnd or None."""
    hwnd = win32gui.FindWindow(None, None)
    while hwnd:
        if win32gui.IsWindowVisible(hwnd) and title in win32gui.GetWindowText(hwnd):
            return hwnd
        hwnd = win32gui.GetWindow(hwnd, win32con.GW_HWNDNEXT)
    return None


def capture_window(hwnd, crop, debug=False):
    """Screenshot a window, crop and grayscale. Returns image path or None."""
    rect = win32gui.GetWindowRect(hwnd)
    left, top, right, bottom = rect
    w = right - left
    h = bottom - top

    if w <= 0 or h <= 0:
        return None

    hwnd_dc = win32gui.GetWindowDC(hwnd)
    mfc_dc = win32ui.CreateDCFromHandle(hwnd_dc)
    save_dc = mfc_dc.CreateCompatibleDC()

    bitmap = win32ui.CreateBitmap()
    bitmap.CreateCompatibleBitmap(mfc_dc, w, h)
    save_dc.SelectObject(bitmap)

    # Use PrintWindow for reliable capture (works on off-screen/minimized windows too)
    try:
        win32gui.PrintWindow(hwnd, save_dc.GetSafeHdc(), 2)
    except Exception:
        # Fallback to BitBlt
        save_dc.BitBlt((0, 0), (w, h), mfc_dc, (0, 0), win32con.SRCCOPY)

    bmp_info = bitmap.GetInfo()
    bmp_bits = bitmap.GetBitmapBits(True)
    img = np.frombuffer(bmp_bits, dtype=np.uint8).reshape(
        bmp_info["bmHeight"], bmp_info["bmWidth"], 4
    )

    # Cleanup GDI
    win32gui.DeleteObject(bitmap.GetHandle())
    save_dc.DeleteDC()
    mfc_dc.DeleteDC()
    win32gui.ReleaseDC(hwnd, hwnd_dc)

    # Crop
    ct, cb, cl, cr = crop["top"], crop["bottom"], crop["left"], crop["right"]
    img = img[ct : img.shape[0] - cb, cl : img.shape[1] - cr]

    # Convert BGRA -> BGR -> Grayscale
    img = cv2.cvtColor(img, cv2.COLOR_BGRA2GRAY)

    if debug:
        os.makedirs("debug", exist_ok=True)
        path = f"debug/{datetime.now().strftime('%Y%m%d_%H%M%S')}.png"
        cv2.imwrite(path, img)
        return path

    # Save to temp for PaddleOCR
    path = "debug/_latest.png"
    os.makedirs("debug", exist_ok=True)
    cv2.imwrite(path, img)
    return path


def parse_payment(text_lines):
    """Extract {amount, transactionNo, transactedAt} from OCR text lines.
    Returns dict with found fields or None if required fields missing.
    """
    result = {}

    for i, line in enumerate(text_lines):
        text = line[1][0] if isinstance(line, list) else line

        # Amount: "收款金额" keyword, extract number from same or next line
        if "收款金额" in text or "收款" in text and "金额" in text:
            m = re.search(r"[¥￥]?(\d+\.?\d*)", text)
            if m:
                result["amount"] = m.group(1)
            elif i + 1 < len(text_lines):
                next_text = text_lines[i + 1][1][0] if isinstance(text_lines[i + 1], list) else text_lines[i + 1]
                m = re.search(r"[¥￥]?(\d+\.?\d*)", next_text)
                if m:
                    result["amount"] = m.group(1)

        # Transaction number: "转账单号"
        if "转账单号" in text or "单号" in text:
            m = re.search(r"(\d{20,})", text)
            if m:
                result["transactionNo"] = m.group(1)
            elif i + 1 < len(text_lines):
                next_text = text_lines[i + 1][1][0] if isinstance(text_lines[i + 1], list) else text_lines[i + 1]
                m = re.search(r"(\d{20,})", next_text)
                if m:
                    result["transactionNo"] = m.group(1)

        # Transaction time: "收款时间"
        if "收款时间" in text or "交易时间" in text:
            m = re.search(
                r"(\d{4}[-/]\d{1,2}[-/]\d{1,2}\s*\d{1,2}:\d{2}(:\d{2})?)", text
            )
            if m:
                result["transactedAt"] = m.group(1).replace("/", "-")

    if "amount" not in result or "transactionNo" not in result:
        return None
    return result


def scan(hwnd, crop, debug=False):
    """Full scan cycle: capture, OCR, parse. Returns payment dict or None."""
    path = capture_window(hwnd, crop, debug)
    if path is None:
        return None

    ocr = _get_ocr()
    try:
        ocr_result = ocr.ocr(path)
    except Exception:
        return None

    if ocr_result is None or len(ocr_result) == 0 or ocr_result[0] is None:
        return None

    # Flatten text lines
    text_lines = []
    for block in ocr_result:
        if block is None:
            continue
        for line in block:
            if line is not None:
                text_lines.append(line)

    if not text_lines:
        return None

    # Debug: print all recognized text
    if debug:
        print("[OCR text lines]:")
        for line in text_lines:
            text = line[1][0] if isinstance(line, list) else line
            print(f"  {text}")

    return parse_payment(text_lines)
```

- [ ] **Step 2: Commit**

```bash
git add weixinpay/monitor.py
git commit -m "feat: add weixinpay monitor module (capture + OCR + parse)"
```

---

### Task 7: Create main.py — main loop + dedup + callback

**Files:**
- Create: `weixinpay/main.py`

- [ ] **Step 1: Write main.py**

```python
"""WeChat Pay monitor — main entry point.

Monitors the PC WeChat "微信支付" chat window, OCR-extracts payment
notifications, and POSTs them to the EatNow backend.
"""
import json
import os
import sys
import time
import signal

import requests

from monitor import find_window, scan

CONFIG_PATH = os.path.join(os.path.dirname(__file__), "config.json")
PROCESSED_PATH = os.path.join(os.path.dirname(__file__), "processed.json")

running = True


def signal_handler(sig, frame):
    global running
    print("\nShutting down...")
    running = False


signal.signal(signal.SIGINT, signal_handler)


def load_config():
    with open(CONFIG_PATH, "r", encoding="utf-8") as f:
        return json.load(f)


def load_processed():
    if not os.path.exists(PROCESSED_PATH):
        return set()
    with open(PROCESSED_PATH, "r", encoding="utf-8") as f:
        data = json.load(f)
    return set(data)


def save_processed(processed):
    with open(PROCESSED_PATH, "w", encoding="utf-8") as f:
        json.dump(sorted(processed), f, ensure_ascii=False)


def post_notification(cfg, payment):
    """POST payment data to backend. Returns True if should mark processed."""
    headers = {"X-API-Key": cfg["backend"]["api_key"], "Content-Type": "application/json"}
    body = {
        "merchantId": cfg["merchant_id"],
        "amount": payment["amount"],
        "transactionNo": payment["transactionNo"],
        "transactedAt": payment.get("transactedAt", time.strftime("%Y-%m-%d %H:%M:%S")),
    }

    try:
        resp = requests.post(cfg["backend"]["url"], json=body, headers=headers, timeout=5)
    except requests.RequestException as e:
        print(f"[ERROR] Backend unreachable: {e}")
        return False

    if resp.status_code in (200, 201):
        print(f"[OK] Synced: ¥{payment['amount']} | {payment['transactionNo']}")
        return True
    elif resp.status_code == 409:
        print(f"[DUP] Already synced: {payment['transactionNo']}")
        return True
    elif resp.status_code == 401:
        print("[FATAL] API key rejected by backend. Check config.json.")
        sys.exit(1)
    else:
        print(f"[ERROR] Backend returned {resp.status_code}: {resp.text}")
        return False


def main():
    cfg = load_config()
    processed = load_processed()
    print(f"Loaded {len(processed)} processed transaction(s)")

    scan_interval = cfg.get("scan_interval", 5)
    window_title = cfg.get("window_title", "微信支付")
    crop = cfg.get("crop", {"top": 60, "bottom": 200, "left": 10, "right": 10})
    debug = cfg.get("debug", False)

    print(f"Monitoring window: '{window_title}' (interval={scan_interval}s)")
    print("Press Ctrl+C to stop.\n")

    not_found_count = 0

    while running:
        hwnd = find_window(window_title)

        if hwnd is None:
            not_found_count += 1
            if not_found_count >= 10:
                print("[FATAL] Window not found after 10 retries. Is the WeChat window open?")
                sys.exit(1)
            time.sleep(1)
            continue

        not_found_count = 0
        payment = scan(hwnd, crop, debug)

        if payment is None:
            time.sleep(scan_interval)
            continue

        txn = payment["transactionNo"]
        if txn in processed:
            time.sleep(scan_interval)
            continue

        if post_notification(cfg, payment):
            processed.add(txn)
            save_processed(processed)

        time.sleep(scan_interval)


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: Commit**

```bash
git add weixinpay/main.py
git commit -m "feat: add weixinpay monitor main loop with dedup and callback"
```

---

### Task 8: Create requirements.txt

**Files:**
- Create: `weixinpay/requirements.txt`

- [ ] **Step 1: Write requirements.txt**

```
pywin32>=306
opencv-python>=4.8.0
paddlepaddle
paddleocr
requests
```

- [ ] **Step 2: Commit**

```bash
git add weixinpay/requirements.txt
git commit -m "chore: add weixinpay python dependencies"
```

---

### Post-Implementation Verification

After all tasks are complete, verify:

- [ ] Backend compiles: `cd backend && ./mvnw compile -q`
- [ ] Python syntax check: `cd weixinpay && python -c "import monitor; import main; print('OK')"`
- [ ] Database migration SQL is syntactically valid (review against MySQL 8.0 docs)
