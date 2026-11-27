### تغییرات نسخه ۲.۳.۱ (`v2.3.1`)

- **رفع هشدار Google Play Protect (`Harmful app blocked`):**
  - مجوز `REQUEST_INSTALL_PACKAGES` و دانلودر مستقیم `.apk` درون‌برنامه‌ای حذف شد تا سیستم امنیتی Play Protect اپلیکیشن را به‌اشتباه به‌عنوان دانلودر/دراپر علامت‌گذاری نکند.
  - بررسی خودکار نسخه جدید و نمایش تغییرات نسخه در داخل اپ همچنان فعال است و دانلود فایل آپدیت با یک لمس از طریق مرورگر گوشی انجام می‌شود.
- **حفظ امضای ثابت و همیشگی (`Release Signing Keystore`):**
  - به لطف کلید امضای ثابت گیت‌هاب، تمام آپدیت‌های بعدی پس از دانلود بدون نیاز به Uninstall و بدون حذف داده‌ها مستقیم روی نسخه فعلی نصب می‌شوند.

---

### What's New in v2.3.1

- **Google Play Protect Fix:** Removed `REQUEST_INSTALL_PACKAGES`, `FileProvider`, and the in-app APK downloader to eliminate false-positive "Harmful app blocked" warnings while keeping automatic GitHub release update detection + one-tap browser download.
- **Persistent Release Signing:** All releases share the same permanent keystore, ensuring seamless in-place upgrades without uninstalling.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
