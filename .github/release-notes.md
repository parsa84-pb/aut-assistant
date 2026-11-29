### تغییرات نسخه ۳.۱.۲ (`v3.1.2`)

- **آپدیت یک‌پارچه و بی‌دردسر در ویندوز (خداحافظ نصب مجدد و تداخل فایل!):**
  - افزودن **آپدیتر درون‌برنامه‌ای ویندوز:** با زدن دکمه «دانلود و آپدیت خودکار» داخل برنامه، نصاب `.msi` مستقیم با نمایش پیشرفت دانلود شده، برنامهٔ در حال اجرا در پس‌زمینه تمیز بسته می‌شود، ارتقا با `msiexec /passive /norestart` به‌صورت خودکار انجام شده و نسخه جدید فوراً اجرا می‌گردد.
  - حذف صفحه انتخاب پوشه (`dirChooser = false`) از فایل نصاب `.msi` تا هنگام اجرای دستی هم مستقیم ارتقای مسیر استاندارد (`%LOCALAPPDATA%\AUT-Assistant`) انجام شود.
- **بهبود سازگاری امضای اندروید (Android 17):**
  - فعال‌سازی کامل هر سه طرح امضای **APK Signature Scheme v1 / v2 / v3** در بیلد ریلیز اندروید در کنار پشتیبانی کامل از ترازبندی صفحات ۱۶ کیلوبایتی (`16 KB page alignment`).

---

### What's New in v3.1.2

- **Seamless In-Place Windows `.msi` Updater (No Reinstall Wizard):**
  - Added an in-app Windows `.msi` updater inside `UpdateAvailableDialog` that downloads the release `.msi` directly with live progress, gracefully shuts down the running tray instance, triggers an unattended upgrade (`msiexec /passive /norestart`), and relaunches the updated app.
  - Removed `--win-dir-chooser` (`dirChooser = false`) so manual `.msi` upgrades directly replace the existing per-user installation cleanly without creating conflicting directories.
- **Android Signing Compatibility (v1 + v2 + v3):**
  - Explicitly enabled `enableV1Signing`, `enableV2Signing`, and `enableV3Signing` alongside 16 KB page-size alignment for broader Android 17 / One UI device compatibility.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
