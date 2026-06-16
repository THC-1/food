"""Window screenshot capture, OCR, and payment text parsing."""
import re
import os
import time
from datetime import datetime

import cv2
import numpy as np
import easyocr
import win32gui
import win32ui
import win32con


_ocr = None


def _get_ocr():
    global _ocr
    if _ocr is None:
        _ocr = easyocr.Reader(["ch_sim", "en"], gpu=False)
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

    # Bring window to front so BitBlt captures current content, not stale cache
    try:
        win32gui.SetForegroundWindow(hwnd)
        time.sleep(0.3)
    except Exception:
        pass

    hwnd_dc = win32gui.GetWindowDC(hwnd)
    mfc_dc = win32ui.CreateDCFromHandle(hwnd_dc)
    save_dc = mfc_dc.CreateCompatibleDC()

    bitmap = win32ui.CreateBitmap()
    bitmap.CreateCompatibleBitmap(mfc_dc, w, h)
    save_dc.SelectObject(bitmap)

    # BitBlt captures the actual screen pixels (what's visible), unlike PrintWindow
    # which can return stale cached content
    save_dc.BitBlt((0, 0), (w, h), mfc_dc, (0, 0), win32con.SRCCOPY)

    bmp_info = bitmap.GetInfo()
    bmp_bits = bitmap.GetBitmapBits(True)
    img = np.frombuffer(bmp_bits, dtype=np.uint8).reshape(
        bmp_info["bmHeight"], bmp_info["bmWidth"], 4
    )

    win32gui.DeleteObject(bitmap.GetHandle())
    save_dc.DeleteDC()
    mfc_dc.DeleteDC()
    win32gui.ReleaseDC(hwnd, hwnd_dc)

    ct, cb, cl, cr = crop["top"], crop["bottom"], crop["left"], crop["right"]
    img = img[ct : img.shape[0] - cb, cl : img.shape[1] - cr]

    img = cv2.cvtColor(img, cv2.COLOR_BGRA2GRAY)

    if debug:
        os.makedirs("debug", exist_ok=True)
        path = f"debug/{datetime.now().strftime('%Y%m%d_%H%M%S')}.png"
        cv2.imwrite(path, img)
        return path

    path = "debug/_latest.png"
    os.makedirs("debug", exist_ok=True)
    cv2.imwrite(path, img)
    return path


ORDER_NO_RE = re.compile(r"EN\d{18,}")
AMOUNT_RE = re.compile(r"[¥￥半]?\s*(\d+\.?\d*)")


def parse_payment(text_lines):
    """Extract {amount, transactionNo, transactedAt, remark, orderNo} from OCR text lines.
    Returns dict with found fields or None if nothing useful found.
    """
    result = {}

    for i, (text, _) in enumerate(text_lines):

        if "转账单号" in text or "单号" in text:
            m = re.search(r"(\d{20,})", text)
            if m:
                result["transactionNo"] = m.group(1)
            elif i + 1 < len(text_lines):
                next_text = text_lines[i + 1][0]
                m = re.search(r"(\d{20,})", next_text)
                if m:
                    result["transactionNo"] = m.group(1)

        if "收款时间" in text or "交易时间" in text:
            m = re.search(
                r"(\d{4}[-/]\d{1,2}[-/]\d{1,2}\s*\d{1,2}:\d{2}(:\d{2})?)", text
            )
            if m:
                seconds = m.group(2) or ":00"
                result["transactedAt"] = (m.group(1) + seconds).replace("/", "-")

        if "备注" in text:
            m = re.search(r"(?:付款方)?备注[:：]?\s*(.+)", text)
            if m and m.group(1).strip():
                result["remark"] = m.group(1).strip()
            elif i + 1 < len(text_lines):
                next_text = text_lines[i + 1][0]
                if next_text and not next_text.startswith("收款"):
                    result["remark"] = next_text.strip()

        if "收款到账通知" in text:
            for j in range(i + 1, min(i + 3, len(text_lines))):
                candidate = text_lines[j][0]
                m = AMOUNT_RE.search(candidate)
                if m and m.group(1):
                    result["amount"] = m.group(1)
                    break

        if "收款金额" in text or ("收款" in text and "金额" in text and "到账通知" not in text):
            m = AMOUNT_RE.search(text)
            if m and m.group(1):
                if "amount" not in result:
                    result["amount"] = m.group(1)
            elif i + 1 < len(text_lines) and "amount" not in result:
                next_text = text_lines[i + 1][0]
                m = AMOUNT_RE.search(next_text)
                if m and m.group(1):
                    result["amount"] = m.group(1)

    if "remark" in result:
        m = ORDER_NO_RE.search(result["remark"])
        if m:
            result["orderNo"] = m.group()

    if "amount" not in result and "orderNo" not in result:
        return None
    return result


def scan(hwnd, crop, debug=False):
    """Full scan cycle: capture, OCR, parse. Returns payment dict or None."""
    path = capture_window(hwnd, crop, debug)
    if path is None:
        return None

    ocr = _get_ocr()
    try:
        result = ocr.readtext(path)
    except Exception as e:
        print(f"[ERROR] OCR failed: {e}")
        return None

    if not result:
        return None

    # EasyOCR returns [(bbox, text, confidence), ...]
    text_lines = [(text, conf) for _, text, conf in result]

    if debug:
        print("[OCR text lines]:")
        for text, conf in text_lines:
            print(f"  {text} ({conf:.2f})")

    return parse_payment(text_lines)
