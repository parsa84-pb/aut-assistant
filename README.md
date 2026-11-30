<div dir="rtl">

# دستیار امیرکبیر | AUT Assistant (`aut-assistant`)

[![Android CI & Release](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml/badge.svg)](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Mahbodbe/aut-assistant?label=Release)](https://github.com/Mahbodbe/aut-assistant/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Platforms](https://img.shields.io/badge/Platforms-Android%208.0%2B%20%7C%20Windows%20%7C%20Linux%20%7C%20macOS-brightgreen)

اپلیکیشن متن‌باز و غیررسمی برای دانشجویان **دانشگاه صنعتی امیرکبیر** با معماری یکپارچه **Kotlin Multiplatform + Compose Multiplatform** برای **اندروید، ویندوز، لینوکس و مک**؛ که تقویم غذای سلف‌ها (عادی، خوابگاهی و غذای مکمل)، استخر و باشگاه بدنسازی (`food.aut.ac.ir`)، ددلاین‌های کورسز (`courses.aut.ac.ir`) و رویدادهای شخصی را در یک تقویم شمسی یکپارچه جمع می‌کند و علاوه بر یادآوری‌های هوشمند، **سیستم رزرو خودکار و یک‌لمس سلف و سانس‌های ورزشی** را به‌صورت کاملاً محلی روی دستگاه خودتان ارائه می‌دهد.

[نسخه فارسی](#persian) • [نسخه دسکتاپ (ویندوز/لینوکس/مک)](#desktop-fa) • [نحوه کارکرد و معماری سیستم](#how-it-works-fa) • [گزارش فنی (HTML)](docs/technical-report.html) • [English Version](#english) • [دانلود آخرین نسخه (Releases)](https://github.com/Mahbodbe/aut-assistant/releases)

---

<a id="persian"></a>
## 🇮🇷 معرفی و امکانات (فارسی)

### ۱. سامانه غذا، خوابگاه، غذای مکمل و بخش‌های ورزشی (`food.aut.ac.ir`)
- **ورود امن با CAS (`accounts.aut.ac.ir`):** ذخیره نام کاربری و رمز عبور به‌صورت رمزنگاری‌شده فقط روی دستگاه خودتان (`EncryptedSharedPreferences` در اندروید و `AES-GCM` روی دسکتاپ) همراه با مدیریت خودکار ریدایرکت‌های ورود (`Index2`).
- **تشخیص پویا و اختصاصی سلف‌های خوابگاهی و غیرخوابگاهی:** خواندن خودکار گروه‌های کاربری (`PersonGroup`) هر حساب تا سلف‌های ویژه خوابگاهی (مانند «فروشگاه صبحانه - دیلی مارکت»، «سلف شام خوابگاه برادران/خواهران» و «سلف خوابگاه موقوفه ناصرالاسلامی») فقط در اکانت‌های خوابگاهی نمایش داده شوند و به حساب‌های غیرخوابگاهی نشان داده نشوند.
- **منوی «غذای مکمل» برای هر دو گروه:** دریافت خودکار سلف‌های غذای مکمل و رستوران باغ دانش برای دانشجویان خوابگاهی و غیرخوابگاهی با کلید ترکیبی (`personGroupId_cafeteriaId`) جهت جلوگیری از تداخل با منوی روزانه.
- **استخر و باشگاه بدنسازی با دو جفت رنگ مجزا:** دریافت خودکار سانس‌های استخر (فیروزه‌ای تیره/روشن) و باشگاه بدنسازی (بنفش پررنگ/یاسی) در تقویم شمسی همراه با فیلتر اختصاصی **«استخر و باشگاه»**.
- **رزرو و لغو رزرو مستقیم (با تأیید کاربر) + دکمه افزایش اعتبار:** امکان رزرو و لغو رزرو غذاها و سانس‌های ورزشی باز از داخل تقویم با دیالوگ تأیید (همراه با یادآور قانون لغو ۱ ساعته برای استخر و باشگاه)، مخفی‌سازی آنی سلف‌های غیرفعال در تنظیمات، و دکمه «افزایش اعتبار» در بالای صفحه که صفحه رسمی `food.aut.ac.ir` را در مرورگر باز می‌کند.
- **پوشش چند هفته در تقویم شمسی:** نمایش هفته قبل (`-1`)، هفته جاری (`0`)، هفته بعد (`+1`) و دو هفته آینده (`+2`).

### ۲. پایش چهارشنبه و سیستم ۳بخشی «رزرو خودکار / یک‌لمس» (تب `خودکار`)
- **بخش مستقل «لیست غذا (ناهار و شام)»:**
  - دارای ۳ حالت قابل انتخاب: **خاموش**، **یک‌لمس هوشمند** (آماده‌سازی سبد هفته بعد + دکمه **«رزرو خودکار الان»** مستقیم داخل نوتیفیکیشن) و **تمام‌خودکار با قفل ایمنی**.
  - تنظیم وعده‌ها، روزهای مجاز هفته، ترتیب اولویت سلف‌ها (با قابلیت افزودن انتخابی سلف‌های مکمل)، اولویت کلمات کلیدی نام غذاها، لیست خط قرمز (غذاهای ممنوعه)، استراتژی انتخاب (`اول غذای محبوب، بعد سلف` / `اول سلف، بعد غذا`)، سیاست جایگزین و قفل‌های ایمنی **سقف قیمت هر وعده** و **حداقل اعتبار باقی‌مانده**.
- **بخش مستقل «لیست باشگاه / استخر»:**
  - حالت اجرای جداگانه (`خاموش` / `یک‌لمس` / `تمام‌خودکار`) تا بتوانید مثلاً برای باشگاه حالت تمام‌خودکار بگذارید و غذا را روی یک‌لمس نگه دارید.
  - تعریف قوانین تکرارشونده هفتگی (مثلاً سه‌شنبه‌ها) با انتخاب **سانس‌های دقیق به ترتیب اولویت** (از روی سانس‌های شناخته‌شدهٔ برنامه یا متن دلخواه) جهت جلوگیری از تداخل با کلاس یا کار.
- **بخش «صبحانه (خوابگاهی)»:** فعال به‌صورت کامل و اختصاصی برای اکانت‌های خوابگاهی (دیلی مارکت و صبحانه خوابگاه)؛ پشتیبانی از انتخاب **روزهای هفته دلخواه** برای کل روزهای باز (بدون نیاز به انتخاب ساعت یا سانس) همراه با اولویت سلف/کلمه کلیدی، خط قرمز، سقف قیمت و قفل اعتبار.
- **پیش‌نمایش بدون ریسک (`Dry Run`) و احترام به لغو دستی:** شبیه‌سازی قوانین روی منوی موجود قبل از فعال‌سازی تمام‌خودکار + قفل خودکار وعده، صبحانه یا سانسی که کاربر دستی لغو کرده باشد.
- **زمان‌بندی دلخواه پایش، ساعت نوتیف آزاد و دکمه‌های مجزا:** قابلیت تعریف **بازه‌های روز و ساعت دلخواه** (مثلاً سه‌شنبه‌ها ۱۰ تا ۱۲ و چهارشنبه‌ها ۱۱ تا ۱۷) با فاصله انتخابی ۱۵ تا ۶۰ دقیقه، جداسازی کامل دکمه «بررسی فوری منوی هفته بعد» از دکمه «اجرای رزرو خودکار بر اساس قوانین»، و انتخابگر ساعتی کامل (`TimePicker`) برای تعیین هر ساعت و دقیقهٔ دلخواه یادآور روزانه.

### ۳. سامانه درس‌افزار / کورسز (`courses.aut.ac.ir`) — کاملاً Read-Only
- **همگام‌سازی ددلاین‌های تقویم کورسز:** دریافت رویدادهای `upcoming` و `month` به همراه وضعیت تحویل تمرین‌ها (`تحویل داده شده` / `ارسال نشده`).
- **استخراج هوشمند ددلاین از فایل‌های PDF و پوشه‌ها:** خواندن فایل‌های فارسی (از جمله PDFهای خروجی XeLaTeX با `pdfbox-android` در اندروید و Apache `PDFBox` در دسکتاپ) و انگلیسی با کش محلی جهت جلوگیری از دانلود تکراری.
- **نوتیفیکیشن ددلاین از روز قبل:** ارسال یادآور برای ددلاین‌های تحویل‌نشده و رویدادهای دستی هم در **روز قبل (فردا)** و هم در **همان روز**.

### ۴. راهنمای جامع، اطلاع‌رسانی آپدیت و شخصی‌سازی ظاهر
- **نمایش خودکار تغییرات پس از آپدیت + «راهنمای کامل برنامه»:** در اولین اجرا پس از بروزرسانی خلاصه امکانات جدید نمایش داده می‌شود و در **تنظیمات ← راهنمای کامل** توضیح کامل تمام بخش‌ها همیشه در دسترس است.
- **بروزرسانی چندپلتفرمی و ایمن:** بررسی خودکار آخرین ریلیز گیت‌هاب با بررسی دامنهٔ معتبر GitHub و دانلود فایل متناسب با سیستم‌عامل کاربر (`APK` اندروید، نصاب `.msi` و پورتابل `.zip` ویندوز، `.deb`/`.tar.gz` لینوکس یا `.dmg` مک).
- **رویداد دستی با قابلیت ویرایش، حالت مشکی AMOLED و ۱۳ پالت رنگی:** امکان ثبت، **ویرایش** و حذف رویداد شخصی روی تقویم شمسی با حالت‌های روشن، تیره، **مشکی AMOLED** (تمام‌پس‌زمینه `#000000`) یا بر اساس سیستم و ۱۳ پالت رنگی از جمله **سیاه و سفید** و **سبز**، همراه با کنتراست خوانا برای تمام برچسب‌ها و نقاط تقویم.
- **بروزرسانی خودکار و یک‌کلیک در ویندوز + اجرای تک‌نمونه‌ای (`Single-Instance`):** دانلود مستقیم `.msi` داخل برنامه، بستن خودکار نمونه باز و ارتقای بی‌دردسر بدون ویزارد نصب مجدد؛ همراه با منوی گرافیکی راست‌چین `System Tray`.

---

<a id="desktop-fa"></a>
## 💻 نسخه دسکتاپ (Windows · Linux · macOS)

- **رابط کاربری واکنش‌گرا برای دسکتاپ + فونت فارسی:** با استفاده از **Compose Multiplatform** و فونت فارسی **وزیرمتن (`Vazirmatn`)** اجرا می‌شود؛ در پنجره‌های عریض (`>= 820dp`) منوی کناری **`NavigationRail`** فعال شده و صفحه تقویم به‌صورت **دو ستونه (تقویم ماهانه در کنار جزئیات و وعده‌های روز)** با دایره‌های استاندارد نمایش داده می‌شود و سایر صفحات نیز وسط‌چین و متعادل رندر می‌شوند.
- **پس‌زمینه پایدار در System Tray:** با بستن پنجره اصلی، برنامه در نوار ابزار سیستم (`System Tray`) فعال می‌ماند تا نوتیفیکیشن روزانه و پایش چهارشنبه/رزرو خودکار بدون محدودیت باتری گوشی سر وقت اجرا شوند.
- **فایل‌های انتشار آماده در [GitHub Releases](https://github.com/Mahbodbe/aut-assistant/releases):**
  - **ویندوز:** فایل نصبی **`-windows-x64.msi`** (با آیکون بومی، شورتکات منوی استارت و دسکتاپ و انتخاب مسیر نصب) + فایل فشرده پورتابل **`-windows-x64.zip`** (هر دو همراه با Java داخلی و بدون نیاز به نصب جداگانه Java)
  - **لینوکس:** بسته `.deb` (اوبونتو/دبیان) و آرشیو `-linux-x64.tar.gz`
  - **مک‌اواس:** فایل نصبی `-macos.dmg`
- **محل ذخیره داده‌های دسکتاپ:** فایل‌های تنظیمات و اعتبارنامه به‌صورت رمزنگاری‌شده (**AES-GCM**) داخل پوشه `~/.aut-assistant/` روی سیستم خودتان ذخیره می‌شوند.

---

<a id="how-it-works-fa"></a>
## ⚙️ معماری چندماژوله و نحوه کارکرد سیستم

پروژه به ۳ ماژول کلیدی تقسیم شده تا کوچک‌ترین منطقی دو بار نوشته نشود:

- **`:shared` (`Kotlin Multiplatform`)**: تمام منطق شبکه (`AutFoodClient`، `CoursesClient`)، پارس HTML/PDF (`AutFoodParser`، `CoursesParser`، `CourseDeadlineExtractor`)، تقویم و زمان‌بندی (`JalaliCalendar`، `ScheduleTiming`)، موتور برنامه‌ریز رزرو خودکار (`AutoReservePlanner`)، ریپازیتوری‌ها، کنترلر UI (`AutFoodController`) و کل صفحات Compose (`AutFoodAppRoot` و `ui/screens/*`).
- **`:app` (`Android`)**: لایه‌های اختصاصی اندروید شامل `AppDatabase` (`Room v8`)، `SecurePrefs` (`EncryptedSharedPreferences`)، سرویس‌های پس‌زمینه (`WorkManager` + `AlarmManager` + `BootReceiver`)، `NotificationHelper` و `MainActivity`.
- **`:desktopApp` (`Windows / Linux / macOS`)**: لایه‌های اختصاصی دسکتاپ شامل `DesktopPreferencesStore` (`AES-GCM`)، `DesktopLocalStore` (ذخیره اتمیک JSON)، `DesktopPdfTextExtractor` (`Apache PDFBox`)، `DesktopBackgroundScheduler` و پنجره + `System Tray`.

### بلوک دیاگرام معماری و پایپ‌لاین

![بلوک دیاگرام معماری دستیار امیرکبیر](docs/images/architecture-block-diagram.png)

![مسیر کامل اجرا از ارسال درخواست HTTP تا نمایش در تقویم](docs/images/request-to-ui-pipeline.png)

![آناتومی رابط کاربری تقویم، کدهای رنگی و کانال‌های نوتیفیکیشن](docs/images/calendar-anatomy-visual.png)

### ✨ نحوه ساخت پروژه
این پروژه به‌صورت **وایب‌کدینگ (Vibe Coding)** با **جمنای ۴ هیدروژن (Gemini 4 Hydrogen)** در **آنتی‌گرویتی (Antigravity)** ساخته و توسعه داده شده است.

### 💬 ایده، پیشنهاد و گزارش باگ
خوشحال می‌شم اگر ایده‌ای برای بهتر شدن اپ دارید یا اشکال و باگی داخلش دیدید به من بگید تا اصلاحش کنم؛ هم می‌تونید توی **دایرکت تلگرام** پیام بدید و هم توی همین مخزن **Issue** ثبت کنید!

### 🔐 حریم خصوصی و سلب مسئولیت
- این اپلیکیشن **غیررسمی** است و هیچ وابستگی سازمانی به دانشگاه صنعتی امیرکبیر ندارد.
- دسترسی به **کورسز (`courses.aut.ac.ir`)** اکیداً **فقط‌خواندنی (Read-Only)** است.
- در بخش **غذا و ورزش (`food.aut.ac.ir`)**، قابلیت رزرو خودکار به‌صورت پیش‌فرض **خاموش (`OFF`)** است و تنها با فعال‌سازی صریح حالت «یک‌لمس» یا «تمام‌خودکار» توسط خودتان و تحت قفل‌های ایمنی تعریف‌شده اجرا می‌شود.
- هیچ سروری در میان نیست؛ اطلاعات حساب شما رمزنگاری‌شده فقط روی دستگاه خودتان ذخیره و مستقیماً به سرورهای `aut.ac.ir` ارسال می‌شود.

</div>

---

<a id="english"></a>
## 🇬🇧 AUT Assistant (`aut-assistant`)

**AUT Assistant** (**دستیار امیرکبیر**) is an open-source, unofficial companion app for **Amirkabir University of Technology (Tehran Polytechnic)** students built with **Kotlin Multiplatform** and **Compose Multiplatform (Material 3)** for **Android, Windows, Linux, and macOS**. It unifies `food.aut.ac.ir` cafeteria schedules (daily, dormitory, supplementary food, pool, and gym), read-only `courses.aut.ac.ir` (Moodle) assignment deadlines, personal Jalali calendar events, and a local opt-in auto-reserve planner into one codebase (`:shared`).

### ✨ Multiplatform Architecture
- **`:shared` (`Kotlin Multiplatform`):** Houses shared domain models, `JalaliCalendar`, `ScheduleTiming`, `AutFoodClient`/`Parser`, `CoursesClient`/`Parser`/`CourseDeadlineExtractor`, `AutoReservePlanner`, `FoodRepository`, `CoursesRepository`, `AppUpdateManager`, `AutFoodController`, and 100% shared adaptive Compose UI screens (`AutFoodAppRoot` with `NavigationRail` on wide viewports, two-pane `CalendarScreen`, Auto-Reserve, Settings, Guide, Changelog).
- **`:app` (`Android 8.0+`):** Preserves `Room v8`, `EncryptedSharedPreferences`, `PdfBox-Android`, `WorkManager` + `AlarmManager`, and consistent APK signing for seamless upgrades.
- **`:desktopApp` (`Windows / Linux / macOS`):** Native JVM Desktop app featuring **System Tray**, OS notifications, bundled `Vazirmatn` Persian font & custom `.ico`/`.png` icons, `Apache PDFBox`, atomic local cache storage, AES-GCM encrypted credentials (`~/.aut-assistant/`), Windows `.msi` installer + `.zip`, Linux `.deb`/`.tar.gz`, macOS `.dmg`, and a background timer immune to mobile Doze restrictions.

### ✨ Key Features
- **AUT Food, Dormitories, Supplementary Food & Sports (`food.aut.ac.ir`):** CAS SSO login, dynamic `PersonGroup` discovery (`27` non-dorm vs `28` dorm daily halls & Daily Market, `46`/`47` supplementary food, `60`..`63` pool & gym), multi-week Jalali calendar view, negative credit parsing, and interactive reserve/cancel actions.
- **3-List Independent Auto-Reserve System (`خودکار` Tab):** Independent **Off / One-Tap Smart Notification / Full-Auto with Safety Caps** modes for **Food** (lunch/dinner, cafeteria & keyword priority, blacklist, fallback policy, price/credit caps), **Gym / Pool** (recurring weekday rules with exact prioritized session matching), and **Dormitory Breakfast / Daily Market** (day-based automatic reservation across all open days without session/hour overhead), plus **Dry-Run** preview and manual-cancellation locks.
- **Customizable Polling Windows (Min 15 Min):** Define custom day + time-range check windows (e.g., Tue 10:00–12:00 and Wed 11:00–17:00) with a hard 15-minute minimum cadence (`15/20/30/45/60` min).
- **12 Theme Palettes & Seamless Windows Updates:** Expanded to 12 Light/Dark Material 3 color schemes; single-instance desktop lock with themed RTL Compose Tray menu; in-app Windows `.msi` updater and v1/v2/v3 APK signing.
- **AUT Courses / Moodle Integration (`courses.aut.ac.ir`) — Strictly Read-Only:** Syncs `upcoming` + `month` deadlines, assignment submission status, and RTL/XeLaTeX PDF deadlines with day-before alerts.
- **In-App Guide, Auto What's New & Cross-OS Updates:** Shows release highlights once after updating, provides a full expandable Persian Guide in Settings, and checks `releases/latest` (enforcing trusted GitHub URLs and picking the matching `.apk`, Windows `.msi`/`.zip`, Linux `.deb`/`.tar.gz`, or macOS `.dmg`).

### ⚙️ How It Works

```mermaid
flowchart LR
    Android["Android :app\n(Room v8 · EncryptedPrefs · WorkManager)"] --> Shared["KMP :shared\n(Compose UI · Controllers · Repositories · Parsers · Planner)"]
    Desktop["Desktop :desktopApp\n(Win/Linux/macOS · Tray · AES-GCM · Apache PDFBox)"] --> Shared
    Shared <-->|Mutex + CookieJar| Food["food.aut.ac.ir"]
    Shared <-->|Mutex + CookieJar| Crs["courses.aut.ac.ir (Read-Only)"]
    Food & Crs -->|CAS SSO| CAS["accounts.aut.ac.ir"]
```

### 🤖 Built With Vibe Coding
Built and iterated through **Vibe Coding** with **Gemini 4 Hydrogen** in **Antigravity**.

### 🔐 Privacy & Disclaimer
- **Unofficial student project:** Not affiliated with or endorsed by Amirkabir University of Technology.
- **Strictly local & transparent:** `courses.aut.ac.ir` access is strictly **Read-Only**. Auto-reserve on `food.aut.ac.ir` is **disabled (`OFF`) by default** and runs solely on your own device under your explicit rules and safety caps.

### 🛠️ Tech Stack & Build from Source
- **Tech Stack:** Kotlin Multiplatform (`2.0.21`), Compose Multiplatform (`1.7.3`), Material 3, Room (`KSP`), WorkManager, OkHttp, Jsoup, PdfBox-Android / Apache PDFBox, AndroidX Security Crypto.
- **Requirements:** JDK 17, Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build Android APK
./gradlew :app:assembleRelease

# Run Desktop app (Windows / Linux / macOS)
./gradlew :desktopApp:run

# Build distributable Desktop bundle for current OS
./gradlew :desktopApp:createDistributable

# Build Windows MSI installer (on Windows)
./gradlew :desktopApp:packageMsi -PenableMsi=true
```

Installers and packages for Android (`.apk`), Windows (`.msi` + `.zip`), Linux (`.deb` + `.tar.gz`), and macOS (`.dmg`) are built automatically and published under [**GitHub Releases**](https://github.com/Mahbodbe/aut-assistant/releases).

### 📄 License
Released under the [MIT License](LICENSE).
