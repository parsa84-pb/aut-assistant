### تغییرات نسخه ۳.۱.۰ (`v3.1.0`)

- **طراحی واکنش‌گرا و استاندارد دسکتاپ:**
  - اصلاح مقیاس دایره‌های تقویم شمسی در پنجره‌های عریض و جایگزینی چیدمان یک‌ستونه کشیده با نمای **دو ستونه (Two-Pane)** در صفحهٔ تقویم (تقویم ماهانه در کنار لیست وعده‌ها و ددلاین‌های روز انتخاب‌شده).
  - جایگزینی نوار پایین در صفحه‌نمایش‌های عریض با **`NavigationRail`** و محدودکردن عرض کارت‌ها در صفحات ورود، قوانین خودکار، تنظیمات و راهنما.
- **نصاب ویندوز (`.msi`)، آیکون اختصاصی و رفع تایتل نوتیفیکیشن:**
  - افزودن نصاب بومی **Windows Installer (`.msi`)** همراه با میانبر منوی استارت و دسکتاپ (`app_icon.ico` / `app_icon.png`) در کنار نسخه پرتابل `.zip`.
  - اصلاح عنوان نوتیفیکیشن Tray در ویندوز و رفع مشکل نمایش کاراکترهای ناخوانا (Mojibake) در هدر Toast.
  - پشتیبانی از نمایش اعتبار منفی در پارس پروفایل سلف.

---

### What's New in v3.1.0

- **Responsive Desktop UI & Two-Pane Calendar:**
  - Fixed oversized day cells on wide desktop windows and added a balanced **two-pane** layout for the Calendar screen plus `NavigationRail` on screens `>= 820dp`, while keeping Login, Auto-Reserve, Settings, and Guide cards cleanly centered.
- **Windows `.msi` Installer, Native Icons & Toast Header Fix:**
  - Added Windows `.msi` installer with native icon and Start Menu/Desktop shortcuts alongside the portable `.zip`.
  - Fixed Windows Tray toast header mojibake and added negative credit parsing support.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت یا Issue به اشتراک بگذارید!*
