### تغییرات نسخه ۲.۳.۰ (`v2.3.0`)

- **امضای دیجیتال ثابت و دائمی (`Release Signing Keystore`):**
  - تمام ریلیزهای گیت‌هاب از این نسخه به بعد با یک کلید امضای ثابت و رمزنگاری‌شده در GitHub Secrets ساخته می‌شوند تا **آپدیت‌های بعدی مستقیم روی نسخه قبلی بدون نیاز به Uninstall و بدون حذف داده‌ها نصب شوند**.
  - *(نکته مهم فقط برای همین یک بار: اگر نسخه `2.2.0` یا قدیمی‌تر با امضای موقت debug روی گوشی شما نصب است، فقط همین یک بار آن را حذف و `v2.3.0` را نصب کنید؛ از این نسخه به بعد تمام آپدیت‌ها مستقیم جایگزین قبلی می‌شوند.)*
- **بررسی خودکار آپدیت و نصب مستقیم از داخل اپ:**
  - بررسی خودکار آخرین ریلیز روی گیت‌هاب (`GitHub Releases API`) هنگام باز کردن اپ و همچنین دکمه **«بررسی نسخه جدید از گیت‌هاب»** در صفحه تنظیمات.
  - نمایش پنجره آپدیت همراه با تغییرات نسخه، حجم فایل، نوار پیشرفت دانلود (`%`) و باز کردن خودکار نصب‌کننده اندروید (`FileProvider` + `REQUEST_INSTALL_PACKAGES`) با پشتیبانی از راهنمایی مجوز نصب از منابع ناشناس.

- **رفع باگ تایید رزرو و به‌روزرسانی وضعیت هفته هدف:**
  - پشتیبانی از فرمت `message.push(...)` سرور برای نمایش دقیق پیام موفقیت یا خطای `food.aut.ac.ir` هنگام رزرو و لغو رزرو.
  - همگام‌سازی اجباری هفته دقیق تاریخ انتخاب‌شده پس از ثبت رزرو/لغو تا وضعیت «رزرو شده» و مبلغ اعتبار بلافاصله روی تقویم منعکس شوند.

---

### What's New in v2.3.0

- **Consistent Release Signing Keystore:** All official GitHub Releases are now signed with a single permanent Release Keystore stored securely in GitHub Secrets so **all future updates upgrade seamlessly in-place without uninstalling**. *(One-time note: if you are upgrading from `v2.2.0` or earlier debug builds, uninstall once before installing `v2.3.0`; all updates from `v2.3.0` onward will install cleanly in-place.)*
- **In-App Update Checker & Installer:** Checks `releases/latest` on GitHub on startup and manually from Settings, displays changelog notes and live download progress, and launches Android's package installer directly via `FileProvider` + `REQUEST_INSTALL_PACKAGES`.
- **Reservation Confirmation & State Sync Fix:** Properly parses `message.push(...)` server responses and re-fetches the target week schedule after `/Reserves/Index` so confirmed reservations and updated balances appear immediately on the calendar.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
