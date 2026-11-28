### تغییرات نسخه ۲.۵.۰ (`v2.5.0`)

- **انتشار رسمی نسخه دسکتاپ (ویندوز، لینوکس و مک) با معماری یکپارچه `:shared`:**
  - جداسازی تمام منطق برنامه (احراز هویت CAS، پارس غذا و کورسز، تقویم شمسی، موتور رزرو خودکار و رابط کاربری Jetpack/Compose) در ماژول مشترک **Kotlin Multiplatform (`:shared`)**.
  - **اجرای بومی روی ویندوز، لینوکس و مک (`:desktopApp`):** همراه با پشتیبانی کامل از **System Tray**، نوتیفیکیشن بومی سیستم‌عامل، فونت فارسی **وزیرمتن (`Vazirmatn`)** و ذخیره‌سازی رمزنگاری‌شده **AES-GCM** برای اطلاعات ورود روی کامپیوتر.
  - **پایش دقیق‌تر در دسکتاپ:** تا زمانی که برنامه یا آیکون Tray در نوار ابزار سیستم باز باشد، یادآور روزانه و پایش چهارشنبه/رزرو خودکار بدون محدودیت باتری گوشی در پس‌زمینه اجرا می‌شوند.
- **بهبود امنیت آپدیتر و هماهنگی چندپلتفرمی:**
  - بررسی دامنهٔ معتبر GitHub در لینک‌های دانلود آپدیت و تشخیص خودکار بسته متناسب با سیستم‌عامل کاربر (`.apk`، ویندوز، لینوکس و `.dmg` مک).
  - حفظ کامل سازگاری با دیتابیس اندروید (`Room v8`) و امضای ثابت جهت ارتقای مستقیم کاربران نسخه `2.4.0`.

---

### What's New in v2.5.0

- **Official Multiplatform Desktop Release (Windows, Linux & macOS) via `:shared` KMP:**
  - Extracted core networking, CAS authentication, HTML/PDF parsing, Jalali utilities, `AutoReservePlanner`, and shared Compose UI into Kotlin Multiplatform `:shared` (`android` + `desktop` targets).
  - Added `:desktopApp` with System Tray integration, native desktop notifications, bundled `Vazirmatn` Persian fonts, and AES-GCM encrypted local credential storage.
- **Multi-OS CI & Hardened Updater:**
  - GitHub Actions now builds Android APK + Windows ZIP + Linux `.deb`/`.tar.gz` + macOS `.dmg` into each release, with domain verification in `AppUpdateManager`.
  - Preserves Android `Room v8` compatibility and release keystore for seamless in-place upgrades from `v2.4.0`.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
