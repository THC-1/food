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
        if "收款金额" in text or ("收款" in text and "金额" in text):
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
