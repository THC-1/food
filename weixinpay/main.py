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
    txn_no = payment.get("transactionNo") or payment.get("orderNo") or ""
    body = {
        "merchantId": cfg["merchant_id"],
        "amount": payment.get("amount", "0"),
        "transactionNo": txn_no,
        "transactedAt": payment.get("transactedAt", time.strftime("%Y-%m-%d %H:%M:%S")),
    }
    if payment.get("remark"):
        body["remark"] = payment["remark"]

    try:
        resp = requests.post(cfg["backend"]["url"], json=body, headers=headers, timeout=5)
    except requests.RequestException as e:
        print(f"[ERROR] Backend unreachable: {e}")
        return False

    if resp.status_code in (200, 201):
        print(f"[OK] Synced: ¥{payment.get('amount', '?')} | {txn_no}")
        return True
    elif resp.status_code == 409:
        print(f"[DUP] Already synced: {txn_no}")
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

        txn = payment.get("transactionNo")
        dedup_key = txn if txn else f"{payment.get('orderNo', 'UNKNOWN')}_{int(time.time())}"
        if not dedup_key or dedup_key in processed:
            time.sleep(scan_interval)
            continue

        if post_notification(cfg, payment):
            processed.add(dedup_key)
            save_processed(processed)

        time.sleep(scan_interval)


if __name__ == "__main__":
    main()
