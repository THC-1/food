# WeixinPay Monitor Design

## Goal

A lightweight Python CLI tool that monitors the PC WeChat "微信支付" official account chat window via screenshot + OCR, extracts payment notification data (amount, transaction number, time), and POSTs it to the EatNow backend for settlement sync.

## Context

The EatNow backend already has `merchant_settlement_account` and `merchant_settlement_ledger` tables with settlement logic wired into `OrderService.complete()`. This tool provides an alternative settlement path: when the merchant receives WeChat Pay direct payments (not via the mini-program order flow), those payments are auto-captured and synced.

## File Structure

```
weixinpay/
├── config.json     # window title, scan interval, backend URL, API key, crop params, debug flag
├── main.py         # CLI entry + main loop + dedup + HTTP callback
└── monitor.py      # window screenshot + OpenCV crop + PaddleOCR + regex extraction
```

## Main Loop (main.py)

```
load config.json
load processed.json into in-memory set
loop:
  1. find "微信支付" window → not found? sleep 1s, retry; 10 consecutive failures = exit
  2. screenshot window → call monitor.py
  3. OCR + regex extract { amount, transactionNo, transactedAt }
  4. transactionNo in processed set? → skip
  5. POST /api/v1/merchant/settlement/wechat-notify with body + X-API-Key header
  6. on success (200/201) → add to processed set + persist to processed.json
  7. on conflict (409) → add to processed set (already synced)
  8. on connection error / timeout → skip (do not mark processed, retry next cycle)
  9. on 401 → print "API key error" and exit
 10. sleep(scan_interval)
```

## OCR Parsing Strategy (monitor.py)

PaddleOCR returns text line blocks. Match by keyword proximity:

| Keyword | Extraction |
|---------|-----------|
| "收款金额" | extract numeric amount (e.g., ¥38.00, 38.00) from same or next line |
| "收款方" | confirm this is a payment-received message |
| "转账单号" | extract transaction number as unique dedup key |
| "收款时间" | extract datetime string |

Regex patterns for each field. If any required field (amount, transactionNo) is missing, skip this scan silently. Debug mode saves the screenshot for inspection.

## Configuration (config.json)

```json
{
  "window_title": "微信支付",
  "scan_interval": 5,
  "backend": {
    "url": "http://localhost:8080/api/v1/merchant/settlement/wechat-notify",
    "api_key": ""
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

- `scan_interval`: seconds between scans
- `crop`: pixel margins to trim window chrome (title bar, input area) and isolate chat content
- `debug`: when true, saves each screenshot as `debug/<timestamp>.png` for tuning

## Backend Callback Endpoint

New endpoint in `MerchantSettlementController`:

```
POST /api/v1/merchant/settlement/wechat-notify
Header: X-API-Key: {api_key}
Body: {
  "amount": "38.00",
  "transactionNo": "10001073012605220006259364741555",
  "transactedAt": "2026-05-26 09:20:58"
}
```

Backend validates API key, checks `transactionNo` uniqueness, creates settlement record.

## Error Handling

| Scenario | Behavior |
|----------|----------|
| Window not found | sleep 1s, retry; 10 consecutive failures = exit with message |
| OCR returns no text | skip cycle |
| Text found, regex no match | debug mode: save screenshot; skip cycle silently |
| Backend unreachable / timeout (5s) | skip cycle, do not mark processed |
| Backend returns 409 (duplicate) | add to processed set, treat as success |
| Backend returns 401 | print error, exit |
| No payment message in window | OCR won't find keywords → skip cycle normally |

## Dependencies

- `pywin32` — window enumeration and screenshot capture
- `opencv-python` — crop and grayscale
- `paddlepaddle` + `paddleocr` — Chinese text OCR
- `requests` — HTTP callback

## State

`processed.json` — a JSON array of transaction numbers already synced. Loaded on startup, written after each successful callback. Survives restarts.

## Scope

Included:
- Python monitor tool (main.py, monitor.py, config.json)
- Backend `POST /api/v1/merchant/settlement/wechat-notify` endpoint

Excluded:
- Tray icon / GUI wrapper
- Auto-start on boot
- Multiple window monitoring
- Admin web dashboard for sync status
