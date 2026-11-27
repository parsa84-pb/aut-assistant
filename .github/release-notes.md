### تغییرات نسخه ۲.۲.۰ (`v2.2.0`)

- **افزودن بخش ورزشی (استخر و باشگاه بدنسازی):**
  - شناسایی خودکار گروه‌های استخر و بدنسازی متناسب با جنسیت کاربر از `food.aut.ac.ir` (مانند `استخر پسران` و `بدنسازی پسران`) و نمایش سانس‌ها، ظرفیت باز/بسته و مبالغ در تقویم شمسی.
  - افزودن فیلتر **«استخر و باشگاه»** در نوار فیلترهای بالای تقویم.
- **دو جفت رنگ مجزا روی تقویم برای بخش‌های ورزشی:**
  - **استخر:** فیروزه‌ای تیره (رزروشده) / فیروزه‌ای روشن (قابل رزرو)
  - **باشگاه بدنسازی:** بنفش پررنگ (رزروشده) / یاسی روشن (قابل رزرو)
  - به‌روزرسانی راهنمای رنگ‌های زیر تقویم برای تشخیص سریع ۸ وضعیت مختلف (غذا، استخر، باشگاه، کورسز و رویداد شخصی).
- **قابلیت رزرو و لغو رزرو مستقیم از داخل اپلیکیشن:**
  - افزودن دکمه **«رزرو»** و **«لغو رزرو»** برای آیتم‌های بازِ هر دو بخش **سلف‌های غذا** و **استخر/باشگاه بدنسازی**.
  - نمایش پنجره **تأیید دو مرحله‌ای (`AlertDialog`)** با جزئیات محل، عنوان، سانس/وعده، تاریخ و مبلغ پیش از ارسال درخواست به سرور (`POST /Reserves/Index`) همراه با به‌روزرسانی آنی اعتبار کیف پول.
- **مهاجرت ایمن دیتابیس (`Room v7`):** افزودن `Migration(6, 7)` بدون از دست رفتن رویدادهای دستی و ددلاین‌ها، و ایزوله‌سازی پایش چهارشنبه برای سلف‌های غذا.

---

### What's New in v2.2.0

- **Sports Facilities Support (Pool & Gym):** Automatically discovers Pool & Gym `PersonGroup`s from `food.aut.ac.ir` and displays sessions, pricing, and reservation state in the Jalali calendar alongside a dedicated **"استخر و باشگاه"** filter chip.
- **Two Dedicated Color Pairs:** Distinct reserved/open calendar indicators for **Pool** (deep cyan / light cyan) and **Gym** (deep purple / lavender).
- **In-App Reserve & Cancel:** Interactive **Reserve / Cancel** buttons on open food and sports slots backed by a confirmation dialog, `POST /Reserves/Index`, and live credit refresh.
- **Safe Schema Upgrade (`Room v7`):** Preserves existing deadlines and manual events cleanly via `Migration(6, 7)`.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
