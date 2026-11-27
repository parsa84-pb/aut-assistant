<div dir="rtl">

# دستیار امیرکبیر | AUT Assistant (`aut-assistant`)

[![Android CI & Release](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml/badge.svg)](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Mahbodbe/aut-assistant?label=Release)](https://github.com/Mahbodbe/aut-assistant/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-brightgreen)

اپلیکیشن اندرویدی متن‌باز و غیررسمی برای دانشجویان **دانشگاه صنعتی امیرکبیر** که تقویم غذای سلف‌ها (عادی، خوابگاهی و غذای مکمل)، استخر و باشگاه بدنسازی (`food.aut.ac.ir`)، ددلاین‌های کورسز (`courses.aut.ac.ir`) و رویدادهای شخصی را در یک تقویم شمسی یکپارچه جمع می‌کند و علاوه بر یادآوری‌های هوشمند، **سیستم رزرو خودکار و یک‌لمس سلف و سانس‌های ورزشی** را به‌صورت کاملاً محلی روی گوشی ارائه می‌دهد.

[نسخه فارسی](#persian) • [نحوه کارکرد و معماری سیستم](#how-it-works-fa) • [گزارش فنی کامل (RTL / B Nazanin HTML)](docs/technical-report.html) • [English Version](#english) • [دانلود آخرین نسخه (Releases)](https://github.com/Mahbodbe/aut-assistant/releases)

---

<a id="persian"></a>
## 🇮🇷 معرفی و امکانات (فارسی)

### ۱. سامانه غذا، خوابگاه، غذای مکمل و بخش‌های ورزشی (`food.aut.ac.ir`)
- **ورود امن با CAS (`accounts.aut.ac.ir`):** ذخیره نام کاربری و رمز عبور به‌صورت رمزنگاری‌شده فقط روی گوشی خودتان (`EncryptedSharedPreferences`) همراه با مدیریت خودکار ریدایرکت‌های ورود (`Index2`).
- **تشخیص پویا و اختصاصی سلف‌های خوابگاهی و غیرخوابگاهی:** خواندن خودکار گروه‌های کاربری (`PersonGroup`) هر حساب تا سلف‌های ویژه خوابگاهی (مانند «فروشگاه صبحانه - دیلی مارکت»، «سلف شام خوابگاه برادران/خواهران» و «سلف خوابگاه موقوفه ناصرالاسلامی») فقط در اکانت‌های خوابگاهی نمایش داده شوند و به حساب‌های غیرخوابگاهی نشان داده نشوند.
- **منوی «غذای مکمل» برای هر دو گروه:** دریافت خودکار سلف‌های غذای مکمل و رستوران باغ دانش برای دانشجویان خوابگاهی و غیرخوابگاهی با کلید ترکیبی دیتابیس (`personGroupId_cafeteriaId`) جهت جلوگیری از تداخل با منوی روزانه.
- **استخر و باشگاه بدنسازی با دو جفت رنگ مجزا:** دریافت خودکار سانس‌های استخر (فیروزه‌ای تیره/روشن) و باشگاه بدنسازی (بنفش پررنگ/یاسی) در تقویم شمسی همراه با فیلتر اختصاصی **«استخر و باشگاه»**.
- **رزرو و لغو رزرو مستقیم (با تأیید کاربر):** امکان رزرو و لغو رزرو غذاها و سانس‌های ورزشی باز از داخل تقویم با دیالوگ تأیید و به‌روزرسانی خودکار اعتبار و ظرفیت.
- **پوشش چند هفته در تقویم شمسی:** نمایش هفته قبل (`-1`)، هفته جاری (`0`)، هفته بعد (`+1`) و دو هفته آینده (`+2`) با وضعیت رزرو، قیمت یارانه‌ای/آزاد و دسته‌بندی سلف.

### ۲. پایش چهارشنبه و سیستم ۳بخشی «رزرو خودکار / یک‌لمس» (تب `خودکار`)
- **بخش مستقل «لیست غذا (ناهار و شام)»:**
  - دارای ۳ حالت قابل انتخاب: **خاموش**، **یک‌لمس هوشمند** (آماده‌سازی سبد هفته بعد + دکمه **«رزرو خودکار الان»** مستقیم داخل نوتیفیکیشن) و **تمام‌خودکار با قفل ایمنی**.
  - تنظیم وعده‌ها، روزهای مجاز هفته، ترتیب اولویت سلف‌ها (با قابلیت افزودن انتخابی سلف‌های مکمل)، اولویت کلمات کلیدی نام غذاها، لیست خط قرمز (غذاهای ممنوعه)، استراتژی انتخاب (`اول غذای محبوب، بعد سلف` / `اول سلف، بعد غذا`)، سیاست جایگزین و قفل‌های ایمنی **سقف قیمت هر وعده** و **حداقل اعتبار باقی‌مانده**.
- **بخش مستقل «لیست باشگاه / استخر»:**
  - حالت اجرای جداگانه (`خاموش` / `یک‌لمس` / `تمام‌خودکار`) تا بتوانید مثلاً برای باشگاه که ظرفیتش سریع پر می‌شود حالت تمام‌خودکار بگذارید و غذا را روی یک‌لمس نگه دارید.
  - تعریف قوانین تکرارشونده هفتگی (مثلاً سه‌شنبه‌ها) با انتخاب **سانس‌های دقیق به ترتیب اولویت** (از روی سانس‌های شناخته‌شدهٔ برنامه یا متن دلخواه) جهت جلوگیری از تداخل با کلاس یا کار.
- **بخش «صبحانه (خوابگاهی)»:** نمایش اختصاصی تنها برای اکانت‌های خوابگاهی به‌عنوان جایگاه آماده برای قوانین دیلی مارکت و صبحانه در نسخه آینده.
- **پیش‌نمایش بدون ریسک (`Dry Run`) و احترام به لغو دستی:**
  - شبیه‌سازی قوانین روی منوی موجود قبل از فعال‌سازی تمام‌خودکار برای دیدن انتخاب‌های دقیق اپ؛
  - قفل شدن خودکار هر وعده یا سانسی که کاربر دستی لغو (`Cancel`) کند تا در بررسی‌های بعدی دوباره خودکار رزرو نشود (قابل بازنشانی در تب قوانین).
- **پایش قابل تنظیم چهارشنبه و یادآور روزانه:** بررسی خودکار چهارشنبه‌ها از ساعت **۱۰:۰۰ صبح** با بازه انتخابی **۱۰، ۱۵ یا ۳۰ دقیقه** + ارسال یادآور روزانه رزروهای امروز در ساعت دلخواه.

### ۳. سامانه درس‌افزار / کورسز (`courses.aut.ac.ir`) — کاملاً Read-Only
- **همگام‌سازی ددلاین‌های تقویم کورسز:** دریافت رویدادهای `upcoming` و `month` به همراه وضعیت تحویل تمرین‌ها (`تحویل داده شده` / `ارسال نشده`).
- **استخراج هوشمند ددلاین از فایل‌های PDF و پوشه‌ها:** خواندن فایل‌های فارسی (از جمله PDFهای خروجی XeLaTeX با `pdfbox-android`) و انگلیسی در صفحه دروس با استخراج تک‌خط تمیز ددلاین.
- **بهینه‌سازی سرعت و حذف فایل‌های درسی:** فایل‌های اسکن‌شده در دیتابیس Room کش می‌شوند تا در دفعات بعدی دوباره دانلود نشوند؛ همچنین فایل‌های اسلاید و جزوه (`Lec`، `Lecture`، `Slide`، `Sol`، `جزوه`، `حل تمرین` و...) پیش از دانلود نادیده گرفته می‌شوند.
- **نوتیفیکیشن ددلاین از روز قبل:** ارسال یادآور برای ددلاین‌های تحویل‌نشده و رویدادهای دستی هم در **روز قبل (فردا)** و هم در **همان روز**.

### ۴. راهنمای جامع، اطلاع‌رسانی آپدیت و شخصی‌سازی ظاهر
- **نمایش خودکار تغییرات پس از آپدیت + «راهنمای کامل برنامه»:** در اولین اجرا پس از هر بروزرسانی، خلاصه امکانات جدید به‌صورت متنی نمایش داده می‌شود؛ همچنین در **تنظیمات ← راهنمای کامل** توضیح کامل تمام بخش‌ها و تنظیمات برنامه همیشه در دسترس است.
- **بروزرسانی امن و ارتقای مستقیم (سازگار با Play Protect):** بررسی خودکار آخرین ریلیز گیت‌هاب (`GitHub Releases API`) و دانلود از طریق مرورگر گوشی با امضای ثابت جهت نصب مستقیم روی نسخه قبلی بدون نیاز به حذف برنامه و بدون پاک شدن داده‌ها.
- **رویداد دستی و تم‌های رنگی:** امکان ثبت/حذف رویداد شخصی روی تقویم شمسی همراه با حالت **روشن، تیره و هماهنگ با سیستم** و ۵ پالت رنگی (سبز امیرکبیر، آبی کلاسیک، بنفش مدرن، نارنجی گرم و زرشکی).

---

<a id="how-it-works-fa"></a>
## ⚙️ نحوه کارکرد سیستم: از ارسال درخواست HTTP تا نمایش در تقویم

برای درک کامل معماری داخلی، فایل گزارش جامع با فونت **B Nazanin** و ساختار **UTF-8 RTL** نیز در [`docs/technical-report.html`](docs/technical-report.html) قرار گرفته است.

### بلوک دیاگرام معماری ۵ لایه

![بلوک دیاگرام معماری دستیار امیرکبیر](docs/images/architecture-block-diagram.png)

### پایپ‌لاین گام‌به‌گام (از درخواست تا نمایش)

![مسیر کامل اجرا از ارسال درخواست HTTP تا نمایش در تقویم](docs/images/request-to-ui-pipeline.png)

۱. **احراز هویت یکپارچه (`CAS SSO` روی `accounts.aut.ac.ir`):**
   - هر دو کلاینت `AutFoodClient` و `CoursesClient` با `OkHttpClient`، `InMemoryCookieJar` و قفل هم‌زمانی `Mutex` کار می‌کنند.
   - ابتدا یک `GET` به صفحه مقصد (`/Reserves` یا `/my/`) ارسال می‌شود؛ در صورت ریدایرکت به `accounts.aut.ac.ir/cas/login` (یا وجود `form#fm1 input[name=execution]`)، ابتدا نبود کپچا بررسی می‌شود، فیلدهای مخفی (`execution` و `_eventId=submit`) استخراج می‌گردند و سپس `POST` ورود انجام می‌شود (و ریدایرکت میانی `Index2` نیز مدیریت می‌گردد) تا کوکی‌های نشست روی دامنه دانشگاه ثبت شوند.
۲. **واکشی پویا و چندهفته‌ای سامانه غذا و ورزش (`food.aut.ac.ir`):**
   - همه `PersonGroup`های موجود در حساب کاربر به‌صورت پویا از `select#PersonGroup` خوانده می‌شوند (`27` روزانه عادی، `28` روزانه خوابگاهی، `46`/`47` غذای مکمل و `60`..`63` استخر و بدنسازی) و با کلید ترکیبی `personGroupId_cafeteriaId` بر اساس جنسیت و سلف‌های حذف‌شده فیلتر می‌شوند.
   - سشن سرور با `POST /Reserves/GetReservePage` مقداردهی اولیه شده و مکان‌نمای سرور برای هفته جاری، قبل، بعد و `+2` جابه‌جا می‌شود؛ خطای هر سلف در `cafeteriaErrors` ایزوله می‌گردد.
۳. **موتور برنامه‌ریز و اجرای رزرو خودکار (`AutoReservePlanner`):**
   - برنامه‌ریز قطعیِ بدون وابستگی شبکه، اقلام آینده را با توجه به اولویت سلف، کلمات کلیدی، لیست خط قرمز، سانس‌های ورزشی، سقف قیمت، حداقل اعتبار (اختیاری) و لیست `manualCancelledSlots` ارزیابی کرده و سبد پیشنهادی را می‌سازد.
   - در پس‌زمینه (`WednesdayMenuCheckWorker`) یا با دکمه نوتیفیکیشن (`AutoReserveOneTapWorker`)، تنها در صورتی که کاربر صریحاً حالت **یک‌لمس** یا **تمام‌خودکار** را فعال کرده باشد رزروها ثبت شده و گزارش دقیق آن ارسال می‌شود.
۴. **واکشی فقط‌خواندنی کورسز و تحلیل PDF (`courses.aut.ac.ir`):**
   - ابتدا `sesskey` استخراج شده و دروس فعال ترم جاری از `core_course_get_enrolled_courses_by_timeline_classification` گرفته می‌شوند؛ رویدادهای `upcoming` و `month` به‌همراه وضعیت تحویل از `mod/assign/view.php` پارس می‌شوند.
   - در بخش منابع درس، `shouldScanResource` فایل‌های جزوه و غیرPDF را فیلتر کرده و `parsed_resources` در Room جلوی دانلود تکراری را می‌گیرد. متن PDF با `PDFTextStripper` خوانده شده و `CourseDeadlineExtractor` در سه نسخه متنی (عادی، کلمه‌معکوس برای XeLaTeX و حرف‌معکوس) تاریخ‌ها و تک‌خط تمیز ددلاین را استخراج می‌کند.
۵. **ذخیره‌سازی محلی، زمان‌بندی پس‌زمینه و رابط واکنش‌گرا:**
   - دیتابیس محلی `AppDatabase (v8)` داده‌ها را در ۵ جدول (`cafeterias` با کلید اصلی `compositeKey`، `food_items`، `course_deadlines`، `parsed_resources` و `manual_events`) بدون پاک کردن داده‌های شخصی در مهاجرت‌ها نگهداری می‌کند.
   - `MainViewModel` خروجی جریان‌های Room و قوانین رزرو خودکار را با `combine()` به `StateFlow<MainUiState>` تبدیل کرده و تقویم شمسی، پیش‌نمایش Dry-Run، دیالوگ تغییرات نسخه (`ChangelogCatalog`) و صفحه راهنمای جامع (`GuideScreen`) را رندر می‌کند.

### آناتومی رابط کاربری و کانال‌های اعلان

![آناتومی رابط کاربری تقویم، کدهای رنگی و کانال‌های نوتیفیکیشن](docs/images/calendar-anatomy-visual.png)

### ✨ نحوه ساخت پروژه
این پروژه به‌صورت **وایب‌کدینگ (Vibe Coding)** با **جمنای ۴ هیدروژن (Gemini 4 Hydrogen)** در **آنتی‌گرویتی (Antigravity)** ساخته و توسعه داده شده است.

### 💬 ایده، پیشنهاد و گزارش باگ
خوشحال می‌شم اگر ایده‌ای برای بهتر شدن اپ دارید یا اشکال و باگی داخلش دیدید به من بگید تا اصلاحش کنم؛ هم می‌تونید توی **دایرکت تلگرام** پیام بدید و هم توی همین مخزن **Issue** ثبت کنید!

### 🔐 حریم خصوصی و سلب مسئولیت
- این اپلیکیشن **غیررسمی** است و هیچ وابستگی سازمانی به دانشگاه صنعتی امیرکبیر ندارد.
- دسترسی به **کورسز (`courses.aut.ac.ir`)** اکیداً **فقط‌خواندنی (Read-Only)** است (هیچ تمرینی ارسال یا تغییر داده نمی‌شود).
- در بخش **غذا و ورزش (`food.aut.ac.ir`)**، قابلیت رزرو خودکار به‌صورت پیش‌فرض **خاموش (`OFF`)** است و تنها در صورت فعال‌سازی صریح حالت «یک‌لمس» یا «تمام‌خودکار» توسط خودتان و در چارچوب قوانین و قفل‌های ایمنی تعریف‌شده اجرا می‌شود.
- هیچ سروری در میان نیست؛ اطلاعات حساب کاربری شما با `EncryptedSharedPreferences` روی دستگاه خودتان نگهداری می‌شود و مستقیماً فقط به سرورهای `aut.ac.ir` ارسال می‌شود.

</div>

---

<a id="english"></a>
## 🇬🇧 AUT Assistant (`aut-assistant`)

**AUT Assistant** (**دستیار امیرکبیر**) is an open-source, unofficial Android companion app for **Amirkabir University of Technology (Tehran Polytechnic)** students built with **Kotlin** and **Jetpack Compose (Material 3)**. It unifies `food.aut.ac.ir` cafeteria schedules (daily, dormitory, supplementary food, pool, and gym), read-only `courses.aut.ac.ir` (Moodle) assignment deadlines, personal Jalali calendar events, and a local opt-in auto-reserve planner into one app.

- 📄 Detailed Persian Technical Report (RTL, UTF-8, `B Nazanin` HTML): [`docs/technical-report.html`](docs/technical-report.html)

### ✨ Features
- **AUT Food, Dormitories, Supplementary Food & Sports (`food.aut.ac.ir`):**
  - CAS SSO login (`accounts.aut.ac.ir`) with on-device encrypted credential storage (`EncryptedSharedPreferences`) and resilient `Index2` post-login redirect handling.
  - Dynamic per-account `PersonGroup` discovery: automatically separates dormitory accounts (`PersonGroup=28` — including Daily Market breakfast, dorm dinner halls, and Naserol-Eslami dorm) from non-dormitory accounts (`PersonGroup=27`) so dorm venues never appear to non-dorm students.
  - **Supplementary Food (`غذای مکمل` / `غذای مکمل خوابگاهی`):** Loads supplementary restaurant menus for both dorm and non-dorm accounts using composite keys (`personGroupId_cafeteriaId`) to prevent database collisions.
  - Two dedicated color pairs on the Jalali calendar for **Pool** (deep/light cyan) and **Gym** (deep purple/lavender) alongside Food dots, plus a dedicated Sports filter chip.
  - **In-App Reserve & Cancel:** Interactive Reserve/Cancel actions with an explicit confirmation dialog for open meals and sports sessions via `/Reserves/Index`.
  - Jalali calendar covering previous (`-1`), current (`0`), next (`+1`), and `+2` weeks with menus, subsidized/free pricing, and reservation indicators.
- **3-List Independent Auto-Reserve System (`خودکار` Tab):**
  - **Food (Lunch & Dinner):** Choose **Off**, **One-Tap Smart Notification** (prepares next week's basket with a one-tap `"رزرو خودکار الان"` notification action button), or **Full-Auto with Safety Caps**; configure allowed meals/weekdays, ordered cafeteria priority (with opt-in supplementary cafeterias), keyword preferences, blocked keywords, `FOOD_FIRST` vs `CAFETERIA_FIRST` strategy, fallback policy, per-meal price caps, and optional minimum credit floor.
  - **Gym / Pool:** Independent execution mode (`Off` / `One-Tap` / `Full-Auto`) with recurring weekly rules (e.g. Tuesdays) and ordered exact-session matching so bookings never conflict with classes or work.
  - **Dormitory Breakfast Placeholder:** Shown only to dormitory accounts, ready for upcoming Daily Market rules.
  - **Dry-Run Preview & Manual-Cancel Respect:** Inspect what rules would pick on the current schedule before turning automation on, and automatically skip re-reserving any slot the user manually cancelled.
  - **Configurable Wednesday Polling & Daily Reminder:** Runs Wednesdays starting at `10:00 AM` at user-selectable `10`, `15`, or `30`-minute intervals alongside configurable daily reminders.
- **AUT Courses / Moodle Integration (`courses.aut.ac.ir`) — Strictly Read-Only:**
  - Syncs `upcoming` & `month` Moodle calendar deadlines along with assignment submission status.
  - Parses deadlines embedded in PDFs, folders, and announcements (including RTL Persian / XeLaTeX PDFs via `pdfbox-android`), automatically skipping lecture slides/handouts and caching scanned files in Room to avoid redundant downloads.
  - **Day-Before Deadline Alerts:** Sends reminders starting one day before (`tomorrow` + `today`) for unsubmitted course deadlines and manual events.
- **In-App Guide, What's New Dialog, Self-Updater & Theming:**
  - Automatically presents a localized **What's New** dialog once after upgrading and offers a full expandable **In-App Guide** in Settings.
  - Checks `releases/latest` on GitHub and opens direct browser download for permanently signed APKs (compatible with Play Protect, upgrading cleanly in-place).
  - Light / Dark / System themes plus 5 color palettes (`Emerald`, `Blue`, `Purple`, `Amber`, `Crimson`).

### ⚙️ How It Works (From HTTP Request to UI Rendering)

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(Calendar · Auto · Settings · Guide)"] <-->|StateFlow combine 5 Flows| VM["MainViewModel"]
    VM <--> Repo["FoodRepository & CoursesRepository"]
    Repo <-->|Mutex + CookieJar| Food["AutFoodClient & AutFoodParser\n(food.aut.ac.ir)"]
    Repo <-->|Mutex + CookieJar| Crs["CoursesClient & CoursesParser\n& CourseDeadlineExtractor"]
    Repo <--> Planner["AutoReservePlanner\n(Dry-Run · Food · Pool/Gym)"]
    Food & Crs -->|CAS Handshake| CAS["accounts.aut.ac.ir/cas/login"]
    Repo <--> DB["Room DB v8 + SecurePrefs"]
    Alarm["AlarmManager + BootReceiver"] --> Workers["Daily, Wednesday & One-Tap Workers"]
    Workers --> Repo
    Workers --> Notif["NotificationHelper (4 Channels)"]
```

1. **CAS SSO Authentication (`accounts.aut.ac.ir`):**
   - `AutFoodClient` and `CoursesClient` each wrap an `OkHttpClient` with an in-memory `CookieJar` guarded by a coroutine `Mutex` on `Dispatchers.IO`.
   - Requests probe the protected portal (`/Reserves` or `/my/`), verify no CAPTCHA is required, post encrypted on-device credentials to CAS, handle intermediate `Index2` redirects, and maintain domain session cookies in memory.
2. **Dynamic Food, Dormitory, Supplementary & Sports Pipeline (`food.aut.ac.ir`):**
   - Dynamically discovers all available `PersonGroup` IDs from `select#PersonGroup` (`27` non-dorm daily, `28` dorm daily, `46`/`47` supplementary, `60`..`63` pool/gym), deduplicating venues with composite keys (`personGroupId_cafeteriaId`).
   - Initializes server-side state via `POST /Reserves/GetReservePage`, traverses week cursors (`GetCurrentReservePage`, `GetPreReservePage`, `GetNextReservePage`), and parses `.PhoneView` DOM blocks into Room `food_items` while isolating errors per cafeteria.
3. **Deterministic Auto-Reserve Planner & Workers (`AutoReservePlanner`):**
   - Pure Kotlin planner evaluates eligible future slots against ordered cafeteria/session preferences, blocked keywords, per-item price caps, optional remaining credit guards, and `manualCancelledSlots`.
   - Executed only when opted in, either via `WednesdayMenuCheckWorker` (Full-Auto / One-Tap notification trigger) or via notification action -> `AutoReserveOneTapWorker`.
4. **AUT Courses Read-Only & XeLaTeX PDF Pipeline (`courses.aut.ac.ir`):**
   - Extracts `sesskey` from `/my/`, fetches `inprogress` courses, parses `upcoming` + `month` deadlines and submission status, filters lecture handouts via `shouldScanResource`, scans up to 6 PDF pages across normal/word-reversed/char-reversed variants in `CourseDeadlineExtractor`, and caches processed keys in `parsed_resources`.
5. **Local Persistence & Reactive UI:**
   - `AppDatabase (v8)` stores `cafeterias` (`@PrimaryKey compositeKey`), `food_items`, `course_deadlines`, `parsed_resources`, and `manual_events`.
   - `MainViewModel` merges Room `Flow`s with planner previews and release changelog checks (`ChangelogCatalog`) into `StateFlow<MainUiState>`.

### 🤖 Built With Vibe Coding
Built and iterated through **Vibe Coding** with **Gemini 4 Hydrogen** in **Antigravity**.

### 💬 Feedback, Ideas & Bug Reports
Found a bug, edge case (such as a new PDF deadline format or dorm menu item), or have an idea for a feature? I'd love to hear from you—feel free to reach out via **Telegram DM** or open a **GitHub Issue** right here in this repository!

### 🔐 Privacy & Disclaimer
- **Unofficial student project:** Not affiliated with or endorsed by Amirkabir University of Technology.
- **Safe & Transparent Interactions:** AUT Courses (`courses.aut.ac.ir`) access is strictly **Read-Only** (never submits or alters coursework). On `food.aut.ac.ir`, auto-reserve is **disabled (`OFF`) by default** and background bookings only occur if you explicitly enable **One-Tap** or **Full-Auto** under your configured safety caps.
- **Zero third-party servers:** Credentials remain encrypted locally via `EncryptedSharedPreferences` (`AES256_SIV` / `AES256_GCM`) and are sent directly only to official `aut.ac.ir` endpoints.

### 🛠️ Tech Stack & Build from Source
- **Tech Stack:** Kotlin, Jetpack Compose, Material 3, Room (`KSP`), WorkManager, OkHttp, Jsoup, PdfBox-Android, AndroidX Security Crypto.
- **Requirements:** JDK 17, Android SDK (`compileSdk 35`, `targetSdk 35`, `minSdk 26`).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build APK
./gradlew assembleDebug
```

Built APKs are also automatically tested, signed, and published under [**GitHub Releases**](https://github.com/Mahbodbe/aut-assistant/releases) via GitHub Actions.

### 📄 License
Released under the [MIT License](LICENSE).
