<div dir="rtl">

# دستیار امیرکبیر | AUT Assistant (`aut-assistant`)

[![Android CI & Release](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml/badge.svg)](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Mahbodbe/aut-assistant?label=Release)](https://github.com/Mahbodbe/aut-assistant/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-brightgreen)

اپلیکیشن اندرویدی متن‌باز و غیررسمی برای دانشجویان **دانشگاه صنعتی امیرکبیر** که تقویم غذای سلف (`food.aut.ac.ir`)، ددلاین‌های کورسز (`courses.aut.ac.ir`) و رویدادهای شخصی را در یک تقویم شمسی یکپارچه جمع می‌کند و نوتیفیکیشن‌های یادآوری می‌فرستد.

[نسخه فارسی](#فارسی) • [English Version](#english) • [دانلود آخرین نسخه (Releases)](https://github.com/Mahbodbe/aut-assistant/releases)

---

<a id="persian"></a>
## 🇮🇷 معرفی و امکانات (فارسی)

### ۱. سامانه غذا (`food.aut.ac.ir`)
- **ورود امن با CAS (`accounts.aut.ac.ir`):** ذخیره نام کاربری و رمز عبور به‌صورت رمزنگاری‌شده فقط روی گوشی خودتان (`EncryptedSharedPreferences`).
- **تفکیک جنسیت و خطای ایزوله سلف‌ها:** فیلتر کردن سلف‌های برادران/خواهران و نمایش برنامه و رزروها حتی اگر یکی از سلف‌ها یا رستوران‌ها موقتاً خطا بدهد.
- **پوشش چند هفته در تقویم شمسی:** نمایش هفته قبل، هفته جاری، هفته بعد و دو هفته آینده با وضعیت رزرو، قیمت و دسته‌بندی سلف.
- **پایش خودکار منوی چهارشنبه:** هر چهارشنبه از ساعت **۱۰:۰۰ صبح** به‌صورت پیوسته هر **۳۰ دقیقه** منوی سلف‌های فعال را بررسی می‌کند و به‌محض انتشار منوی هفته بعد توسط هر سلف، نوتیفیکیشن اختصاصی آن سلف را می‌فرستد.
- **یادآور روزانه غذا:** ارسال نوتیفیکیشن صبحانه/ناهار/شام رزروشده در ساعت دلخواه (پیش‌فرض ۰۸:۰۰).

### ۲. سامانه درس‌افزار / کورسز (`courses.aut.ac.ir`) — کاملاً Read-Only
- **همگام‌سازی ددلاین‌های تقویم کورسز:** دریافت رویدادهای پیش‌رو و ماهانه به همراه وضعیت تحویل تمرین‌ها.
- **استخراج هوشمند ددلاین از فایل‌های PDF و پوشه‌ها:** خواندن فایل‌های فارسی (از جمله PDFهای خروجی XeLaTeX با `pdfbox-android`) و انگلیسی در صفحه دروس.
- **بهینه‌سازی سرعت و حذف فایل‌های درسی:** فایل‌های اسکن‌شده در دیتابیس Room کش می‌شوند تا در دفعات بعدی دوباره دانلود نشوند؛ همچنین فایل‌های اسلاید و جزوه (`Lec`، `Lecture`، `Slide`، `جزوه`، `حل تمرین` و...) پیش از دانلود نادیده گرفته می‌شوند.
- **نوتیفیکیشن ددلاین از روز قبل:** ارسال یادآور برای ددلاین‌های تحویل‌نشده و رویدادهای دستی هم در **روز قبل (فردا)** و هم در **همان روز**.

### ۳. تقویم شخصی و شخصی‌سازی ظاهر
- **رویداد دستی:** امکان ثبت و حذف رویداد شخصی روی هر تاریخ شمسی در تقویم.
- **پوسته و تم‌های رنگی:** پشتیبانی از حالت **روشن، تیره و هماهنگ با سیستم** به همراه ۵ پالت رنگی (زمردی، آبی، بنفش، کهربایی و زرشکی).

### ✨ نحوه ساخت پروژه
این پروژه به‌صورت **وایب‌کدینگ (Vibe Coding)** با **جمنای ۴ هیدروژن (Gemini 4 Hydrogen)** در **آنتی‌گرویتی (Antigravity)** ساخته و توسعه داده شده است.

### 💬 ایده، پیشنهاد و گزارش باگ
خوشحال می‌شم اگر ایده‌ای برای بهتر شدن اپ دارید یا اشکال و باگی داخلش دیدید به من بگید تا اصلاحش کنم؛ هم می‌تونید توی **دایرکت تلگرام** پیام بدید و هم توی همین مخزن **Issue** ثبت کنید!

### 🔐 حریم خصوصی و سلب مسئولیت
- این اپلیکیشن **غیررسمی** است و هیچ وابستگی سازمانی به دانشگاه صنعتی امیرکبیر ندارد.
- دسترسی اپ به سامانه‌های غذا و کورسز کاملاً **فقط‌خواندنی (Read-Only)** است (نه غذایی رزرو/لغو می‌کند و نه تمرینی ارسال یا تغییر می‌دهد).
- هیچ سروری در میان نیست؛ اطلاعات حساب کاربری شما با `EncryptedSharedPreferences` روی دستگاه خودتان نگهداری می‌شود و مستقیماً فقط به سرورهای `aut.ac.ir` ارسال می‌شود.

</div>

---

<a id="english"></a>
## 🇬🇧 AUT Assistant (`aut-assistant`)

**AUT Assistant** (**دستیار امیرکبیر**) is an open-source, unofficial Android companion app for **Amirkabir University of Technology (Tehran Polytechnic)** students built with **Kotlin** and **Jetpack Compose (Material 3)**. It unifies `food.aut.ac.ir` cafeteria schedules, read-only `courses.aut.ac.ir` (Moodle) assignment deadlines, and personal Jalali calendar events into one app with local notifications.

### ✨ Features
- **AUT Food Integration (`food.aut.ac.ir`):**
  - CAS SSO login (`accounts.aut.ac.ir`) with on-device encrypted credential storage (`EncryptedSharedPreferences`).
  - Gender-based cafeteria filtering and isolated per-cafeteria error handling so one failing cafeteria never blocks the rest.
  - Jalali calendar view covering previous (`-1`), current (`0`), next (`+1`), and `+2` weeks with menus, prices, and reservation indicators.
  - **Wednesday Menu Watcher:** Runs every Wednesday starting at `10:00 AM` every 30 minutes until every active cafeteria publishes next week's menu, sending an immediate notification per cafeteria.
  - **Daily Food Reminder:** Configurable daily summary notification of today's reserved meals.
- **AUT Courses / Moodle Integration (`courses.aut.ac.ir`) — Strictly Read-Only:**
  - Syncs upcoming & monthly Moodle calendar deadlines along with assignment submission status.
  - Parses deadlines embedded in PDFs, folders, and announcements (including RTL Persian / XeLaTeX PDFs via `pdfbox-android`), automatically skipping lecture slides/handouts (`Lec`, `Lecture`, `Slide`, `جزوه`, `حل تمرین`, etc.) and caching scanned files in Room to avoid redundant downloads.
  - **Day-Before Deadline Alerts:** Sends reminders starting one day before (`tomorrow` + `today`) for unsubmitted course deadlines and manual events.
- **Manual Events & Customization:**
  - Add and delete custom manual events on any Jalali calendar date.
  - Light / Dark / System modes plus 5 color palettes (`Emerald`, `Blue`, `Purple`, `Amber`, `Crimson`).

### 🤖 Built With Vibe Coding
Built and iterated through **Vibe Coding** with **Gemini 4 Hydrogen** in **Antigravity**.

### 💬 Feedback, Ideas & Bug Reports
Found a bug, edge case (such as a new PDF deadline format), or have an idea for a feature? I'd love to hear from you so I can fix and improve it—feel free to reach out via **Telegram DM** or open a **GitHub Issue** right here in this repository!

### 🔐 Privacy & Disclaimer
- **Unofficial student project:** Not affiliated with or endorsed by Amirkabir University of Technology.
- **Strictly Read-Only:** Never reserves/cancels meals or submits/modifies Moodle coursework.
- **Zero third-party servers:** Credentials remain encrypted locally via `EncryptedSharedPreferences` and are only sent directly to official `aut.ac.ir` endpoints.

### 🛠️ Tech Stack & Build from Source
- **Tech Stack:** Kotlin, Jetpack Compose, Material 3, Room (`KSP`), WorkManager, OkHttp, Jsoup, PdfBox-Android, AndroidX Security Crypto.
- **Requirements:** JDK 17, Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build APK
./gradlew assembleDebug
```

Built APKs are also automatically tested, packaged, and published under [**GitHub Releases**](https://github.com/Mahbodbe/aut-assistant/releases) via GitHub Actions.

### 📄 License
Released under the [MIT License](LICENSE).
