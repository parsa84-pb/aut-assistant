### تغییرات نسخه ۳.۱.۱ (`v3.1.1`)

- **اجرای تک‌نمونه‌ای (`Single-Instance`) در دسکتاپ:**
  - افزودن قفل نشست (`~/.aut-assistant/instance.lock`)؛ از این پس هر بار برنامه را از دسکتاپ یا منوی استارت باز کنید، نمونه جدید و آیکون اضافه در `System Tray` ساخته نمی‌شود و پنجره اصلی فعال مستقیماً بالا می‌آید.
- **منوی جدید، راست‌چین و مرتب برای `System Tray`:**
  - جایگزینی منوی کلاسیک AWT با منوی گرافیکی **Material 3** هماهنگ با تم روشن/تیره و پالت رنگی برنامه، فونت فارسی **وزیرمتن**، آیکون اختصاصی و دکمه‌های منظم بدون کاراکتر مربع یا به‌هم‌ریختگی متنی.
  - یکپارچه‌سازی آیکون رسمی برنامه در پنجره و `System Tray`.

---

### What's New in v3.1.1

- **Single-Instance Desktop Launch:**
  - Added a local lock + loopback activation channel so launching the desktop app again raises the existing window instead of spawning duplicate tray icons.
- **Modern RTL Compose System Tray Menu & Unified Icon:**
  - Replaced the legacy AWT popup menu (which rendered broken ZWNJ boxes on Windows) with a themed, RTL Material 3 popup menu using `Vazirmatn` fonts and clean action rows, plus unified custom app icons in the tray and window.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
