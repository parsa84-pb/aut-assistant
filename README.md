<div dir="rtl">

# دستیار امیرکبیر | AUT Assistant (`aut-assistant`)

[![Android CI & Release](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml/badge.svg)](https://github.com/Mahbodbe/aut-assistant/actions/workflows/android-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Mahbodbe/aut-assistant?label=Release)](https://github.com/Mahbodbe/aut-assistant/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-brightgreen)

اپلیکیشن اندرویدی متن‌باز و غیررسمی برای دانشجویان **دانشگاه صنعتی امیرکبیر** که تقویم غذای سلف (`food.aut.ac.ir`)، ددلاین‌های کورسز (`courses.aut.ac.ir`) و رویدادهای شخصی را در یک تقویم شمسی یکپارچه جمع می‌کند و نوتیفیکیشن‌های یادآوری می‌فرستد.

[نسخه فارسی](#فارسی) • [نحوه کارکرد و معماری سیستم](#how-it-works-fa) • [گزارش فنی کامل (RTL / B Nazanin HTML)](docs/technical-report.html) • [English Version](#english) • [دانلود آخرین نسخه (Releases)](https://github.com/Mahbodbe/aut-assistant/releases)

---

<a id="persian"></a>
## 🇮🇷 معرفی و امکانات (فارسی)

### ۱. سامانه غذا و بخش‌های ورزشی (`food.aut.ac.ir`)
- **ورود امن با CAS (`accounts.aut.ac.ir`):** ذخیره نام کاربری و رمز عبور به‌صورت رمزنگاری‌شده فقط روی گوشی خودتان (`EncryptedSharedPreferences`).
- **تفکیک جنسیت و خطای ایزوله سلف‌ها:** فیلتر کردن سلف‌های برادران/خواهران و نمایش برنامه و رزروها حتی اگر یکی از سلف‌ها یا رستوران‌ها موقتاً خطا بدهد.
- **استخر و باشگاه بدنسازی با دو جفت رنگ مجزا:** دریافت خودکار سانس‌های استخر (فیروزه‌ای تیره/روشن) و باشگاه بدنسازی (بنفش پررنگ/یاسی) در تقویم شمسی همراه با فیلتر اختصاصی **«استخر و باشگاه»**.
- **رزرو و لغو رزرو مستقیم (با تأیید کاربر):** امکان رزرو و لغو رزرو غذاهای سلف و سانس‌های ورزشی باز از داخل اپ همراه با دیالوگ تأیید و به‌روزرسانی خودکار اعتبار.
- **پوشش چند هفته در تقویم شمسی:** نمایش هفته قبل (`-1`)، هفته جاری (`0`)، هفته بعد (`+1`) و دو هفته آینده (`+2`) با وضعیت رزرو، قیمت یارانه‌ای/آزاد و دسته‌بندی سلف.
- **پایش خودکار منوی چهارشنبه:** هر چهارشنبه از ساعت **۱۰:۰۰ صبح** به‌صورت پیوسته هر **۳۰ دقیقه** منوی سلف‌های فعال را بررسی می‌کند و به‌محض انتشار منوی هفته بعد توسط هر سلف، نوتیفیکیشن اختصاصی آن سلف را می‌فرستد.
- **یادآور روزانه غذا و رزروها:** ارسال نوتیفیکیشن وعده‌ها و سانس‌های رزروشده امروز در ساعت دلخواه (پیش‌فرض ۰۸:۰۰).

### ۲. سامانه درس‌افزار / کورسز (`courses.aut.ac.ir`) — کاملاً Read-Only
- **همگام‌سازی ددلاین‌های تقویم کورسز:** دریافت رویدادهای `upcoming` و `month` به همراه وضعیت تحویل تمرین‌ها (`تحویل داده شده` / `ارسال نشده`).
- **استخراج هوشمند ددلاین از فایل‌های PDF و پوشه‌ها:** خواندن فایل‌های فارسی (از جمله PDFهای خروجی XeLaTeX با `pdfbox-android`) و انگلیسی در صفحه دروس با استخراج تک‌خط تمیز ددلاین.
- **بهینه‌سازی سرعت و حذف فایل‌های درسی:** فایل‌های اسکن‌شده در دیتابیس Room کش می‌شوند تا در دفعات بعدی دوباره دانلود نشوند؛ همچنین فایل‌های اسلاید و جزوه (`Lec`، `Lecture`، `Slide`، `Sol`، `جزوه`، `حل تمرین` و...) پیش از دانلود نادیده گرفته می‌شوند.
- **نوتیفیکیشن ددلاین از روز قبل:** ارسال یادآور برای ددلاین‌های تحویل‌نشده و رویدادهای دستی هم در **روز قبل (فردا)** و هم در **همان روز**.

### ۳. تقویم شخصی، آپدیت خودکار و شخصی‌سازی ظاهر
- **رویداد دستی:** امکان ثبت و حذف رویداد شخصی روی هر تاریخ شمسی در تقویم.
- **بررسی و دانلود آپدیت از داخل اپ:** بررسی خودکار آخرین ریلیز گیت‌هاب (`GitHub Releases API`)، نمایش تغییرات نسخه و دانلود با یک لمس از مرورگر با امضای ثابت جهت نصب مستقیم روی نسخه قبلی.
- **پوسته و تم‌های رنگی:** پشتیبانی از حالت **روشن، تیره و هماهنگ با سیستم** به همراه ۵ پالت رنگی (سبز امیرکبیر، آبی کلاسیک، بنفش مدرن، نارنجی گرم و زرشکی).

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
   - ابتدا یک `GET` به صفحه مقصد (`/Reserves` یا `/my/`) ارسال می‌شود؛ در صورت ریدایرکت به `accounts.aut.ac.ir/cas/login` (یا وجود `form#fm1 input[name=execution]`)، ابتدا نبود کپچا بررسی می‌شود، فیلدهای مخفی (`execution` و `_eventId=submit`) استخراج می‌گردند و سپس `POST` ورود انجام می‌شود تا کوکی‌های نشست روی دامنه دانشگاه ثبت شوند.
۲. **واکشی چندهفته‌ای سامانه غذا (`food.aut.ac.ir`):**
   - لیست سلف‌ها با `POST /Reserves/GetRestaurantByPersonGroup` (`personGroupId=27`) دریافت و بر اساس جنسیت و سلف‌های حذف‌شده فیلتر می‌شود.
   - سشن سرور حتماً با `POST /Reserves/GetReservePage` با پارامترهای `restId`، `personGroupId` و `isKiosk=false` مقداردهی اولیه می‌شود؛ سپس مکان‌نمای سرور برای دریافت هفته جاری (`GetCurrentReservePage`)، هفته قبل (`GetPreReservePage`)، هفته بعد و دو هفته بعد (`GetNextReservePage`) جابه‌جا می‌گردد.
   - خطای هر سلف در `cafeteriaErrors` ایزوله می‌شود تا خرابی یک رستوران بقیه را متوقف نکند. خروجی `.PhoneView` با `AutFoodParser` پارس و در جدول `food_items` دیتابیس Room ذخیره می‌شود.
۳. **واکشی فقط‌خواندنی کورسز و تحلیل PDF (`courses.aut.ac.ir`):**
   - ابتدا `sesskey` استخراج شده و دروس فعال ترم جاری از وب‌سرویس خواندنی `core_course_get_enrolled_courses_by_timeline_classification` (`inprogress`) گرفته می‌شود.
   - رویدادهای `view=upcoming` (به همراه وضعیت تحویل از `mod/assign/view.php`) و `view=month` پارس می‌شوند.
   - در بخش منابع درس، `shouldScanResource` فایل‌های جزوه و غیرPDF را فیلتر کرده و `parsed_resources` در Room جلوی دانلود تکراری را می‌گیرد. متن PDF با `PDFTextStripper` خوانده شده و `CourseDeadlineExtractor` در سه نسخه متنی (ترتیب عادی، ترتیب کلمه‌ای معکوس برای فایل‌های XeLaTeX و برعکس حرفی) تاریخ‌های فارسی/شمسی/میلادی را شناسایی و تک‌خط تمیز ددلاین (`buildCleanSnippet`) را بدون متن سوالات استخراج می‌کند.
۴. **ذخیره‌سازی محلی، زمان‌بندی پس‌زمینه و نوتیفیکیشن‌ها:**
   - دیتابیس محلی `AppDatabase (v6)` داده‌ها را در ۵ جدول (`cafeterias`، `food_items`، `course_deadlines`، `parsed_resources` و `manual_events`) نگهداری می‌کند (`Migration(5, 6)` کش قدیمی را پاک می‌کند بدون آن‌که رویدادهای دستی کاربر حذف شوند).
   - `AlarmManager` + `BootReceiver` + `WorkManager` دو سرویس `DailyReservationWorker` (غذای امروز + ددلاین‌های تحویل‌نشده و رویدادهای دستی برای **امروز و فردا**) و `WednesdayMenuCheckWorker` (بررسی هر ۳۰ دقیقه چهارشنبه از ساعت ۱۰:۰۰ تا انتشار کامل سلف‌ها) را اجرا می‌کنند.
۵. **رندر واکنش‌گرا در رابط کاربری (`MainViewModel` ← `Compose`):**
   - `MainViewModel` خروجی ۴ `Flow` دیتابیس Room و وضعیت موقت UI را با `combine()` به یک `StateFlow<MainUiState>` تبدیل می‌کند تا نقاط رنگی تقویم و کارت‌های روز به‌صورت آنی به‌روز شوند.

### آناتومی رابط کاربری و کانال‌های اعلان

![آناتومی رابط کاربری تقویم، کدهای رنگی و کانال‌های نوتیفیکیشن](docs/images/calendar-anatomy-visual.png)

### ✨ نحوه ساخت پروژه
این پروژه به‌صورت **وایب‌کدینگ (Vibe Coding)** با **جمنای ۴ هیدروژن (Gemini 4 Hydrogen)** در **آنتی‌گرویتی (Antigravity)** ساخته و توسعه داده شده است.

### 💬 ایده، پیشنهاد و گزارش باگ
خوشحال می‌شم اگر ایده‌ای برای بهتر شدن اپ دارید یا اشکال و باگی داخلش دیدید به من بگید تا اصلاحش کنم؛ هم می‌تونید توی **دایرکت تلگرام** پیام بدید و هم توی همین مخزن **Issue** ثبت کنید!

### 🔐 حریم خصوصی و سلب مسئولیت
- این اپلیکیشن **غیررسمی** است و هیچ وابستگی سازمانی به دانشگاه صنعتی امیرکبیر ندارد.
- دسترسی به **کورسز (`courses.aut.ac.ir`)** اکیداً **فقط‌خواندنی (Read-Only)** است (هیچ تمرینی ارسال یا تغییر داده نمی‌شود). در بخش **غذا و ورزش (`food.aut.ac.ir`)** نیز تغییر یا ثبت رزرو فقط با لمس دکمه و تأیید صریح شما انجام می‌شود و هیچ رزرو خودکاری در پس‌زمینه صورت نمی‌گیرد.
- هیچ سروری در میان نیست؛ اطلاعات حساب کاربری شما با `EncryptedSharedPreferences` روی دستگاه خودتان نگهداری می‌شود و مستقیماً فقط به سرورهای `aut.ac.ir` ارسال می‌شود.

</div>

---

<a id="english"></a>
## 🇬🇧 AUT Assistant (`aut-assistant`)

**AUT Assistant** (**دستیار امیرکبیر**) is an open-source, unofficial Android companion app for **Amirkabir University of Technology (Tehran Polytechnic)** students built with **Kotlin** and **Jetpack Compose (Material 3)**. It unifies `food.aut.ac.ir` cafeteria schedules, read-only `courses.aut.ac.ir` (Moodle) assignment deadlines, and personal Jalali calendar events into one app with local notifications.

- 📄 Detailed Persian Technical Report (RTL, UTF-8, `B Nazanin` HTML): [`docs/technical-report.html`](docs/technical-report.html)

### ✨ Features
- **AUT Food & Sports Integration (`food.aut.ac.ir`):**
  - CAS SSO login (`accounts.aut.ac.ir`) with on-device encrypted credential storage (`EncryptedSharedPreferences`).
  - Gender-based cafeteria filtering (`PersonGroup=27`) and dynamic Sports facilities discovery (**Pool** & **Gym**, e.g. `60` / `62`) with isolated per-facility error handling.
  - Two dedicated color pairs on the Jalali calendar for **Pool** (deep cyan / light cyan) and **Gym** (deep purple / lavender) alongside Food indicators, plus a dedicated Sports filter chip.
  - **In-App Reserve & Cancel:** Interactive Reserve/Cancel actions with an explicit confirmation dialog for open food meals and sports slots via `/Reserves/Index`.
  - Jalali calendar view covering previous (`-1`), current (`0`), next (`+1`), and `+2` weeks with menus, subsidized/free prices, and reservation indicators.
  - **Wednesday Menu Watcher:** Runs every Wednesday starting at `10:00 AM` every 30 minutes until every active cafeteria publishes next week's menu, sending an immediate notification per cafeteria.
  - **Daily Reservation Reminder:** Configurable daily summary notification of today's reserved meals and sessions.
- **AUT Courses / Moodle Integration (`courses.aut.ac.ir`) — Strictly Read-Only:**
  - Syncs `upcoming` & `month` Moodle calendar deadlines along with assignment submission status.
  - Parses deadlines embedded in PDFs, folders, and announcements (including RTL Persian / XeLaTeX PDFs via `pdfbox-android`), automatically skipping lecture slides/handouts (`Lec`, `Lecture`, `Slide`, `Sol`, `جزوه`, `حل تمرین`, etc.) and caching scanned files in Room to avoid redundant downloads.
  - Clean single-line deadline snippet extraction (`buildCleanSnippet`) with corrupted-glyph detection (`looksCorruptedPdfText`) so broken PDF question text never clutters deadline cards.
  - **Day-Before Deadline Alerts:** Sends reminders starting one day before (`tomorrow` + `today`) for unsubmitted course deadlines and manual events.
- **Manual Events, Self-Updater & Customization:**
  - Add and delete custom manual events on any Jalali calendar date.
  - **In-App GitHub Update Checker:** Automatically checks `releases/latest` on GitHub, displays release notes, and opens direct browser download for consistently signed APKs that upgrade seamlessly in-place.
  - Light / Dark / System modes plus 5 color palettes (`Emerald`, `Blue`, `Purple`, `Amber`, `Crimson`).

### ⚙️ How It Works (From HTTP Request to UI Rendering)

```mermaid
flowchart LR
    UI["Jetpack Compose UI\n(Calendar · Watch · Settings)"] <-->|StateFlow combine 5 Flows| VM["MainViewModel"]
    VM <--> Repo["FoodRepository & CoursesRepository"]
    Repo <-->|Mutex + CookieJar| Food["AutFoodClient & AutFoodParser\n(food.aut.ac.ir)"]
    Repo <-->|Mutex + CookieJar| Crs["CoursesClient & CoursesParser\n& CourseDeadlineExtractor"]
    Food & Crs -->|CAS Handshake| CAS["accounts.aut.ac.ir/cas/login"]
    Repo <--> DB["Room DB v6 + SecurePrefs"]
    Alarm["AlarmManager + BootReceiver"] --> Workers["Daily & Wednesday Workers"]
    Workers --> Repo
    Workers --> Notif["NotificationHelper (3 Channels)"]
```

1. **CAS SSO Authentication (`accounts.aut.ac.ir`):**
   - `AutFoodClient` and `CoursesClient` each wrap an `OkHttpClient` with an in-memory `CookieJar` guarded by a coroutine `Mutex` on `Dispatchers.IO`.
   - Requests probe the protected portal (`/Reserves` or `/my/`). Upon redirect to CAS (`form#fm1 input[name=execution]`), the parser checks for CAPTCHA presence, extracts all hidden form fields (`execution`, `_eventId`), posts encrypted on-device credentials directly to CAS, and stores the resulting domain session cookies in memory.
2. **AUT Food Week-Cursor Pipeline (`food.aut.ac.ir`):**
   - Fetches cafeterias via `POST /Reserves/GetRestaurantByPersonGroup` (`personGroupId=27`), filtered by gender and user-excluded cafeterias.
   - Initializes server-side session state with `POST /Reserves/GetReservePage` (`restId`, `personGroupId`, `isKiosk=false`), then traverses week cursors (`GetCurrentReservePage`, `GetPreReservePage`, `GetNextReservePage` for `+1` and `+2`) while isolating errors per cafeteria.
   - `AutFoodParser.parseWeekHtml` parses `.PhoneView` DOM blocks (`.dayContainer`, `.WeekMeal`, `.foodMainCnt`, reservation IDs, prices, `checked`/`data-prechecked`/`disabled` flags) into Room `food_items`.
3. **AUT Courses Read-Only & XeLaTeX PDF Pipeline (`courses.aut.ac.ir`):**
   - Extracts `sesskey` from `/my/` and fetches `inprogress` courses via Moodle's read-only AJAX endpoint (`core_course_get_enrolled_courses_by_timeline_classification`), keeping the latest semester term.
   - Parses `upcoming` + `month` calendar events (converting timestamps via `Asia/Tehran` to Jalali dates and reading assignment submission status via `GET mod/assign/view.php`).
   - Skips non-PDF and lecture/solution resources via `shouldScanResource`, skips previously scanned keys cached in Room `parsed_resources`, extracts up to 6 pages via `PDFTextStripper`, evaluates normalized, word-reversed (XeLaTeX RTL), and char-reversed text variants in `CourseDeadlineExtractor`, and trims a clean single-line snippet.
4. **Local Persistence, Background Scheduling & Reactive UI:**
   - `AppDatabase (v6)` stores `cafeterias`, `food_items`, `course_deadlines`, `parsed_resources`, and `manual_events` (with `Migration(5, 6)` refreshing deadline caches without erasing user manual events).
   - `Schedulers` programs exact `AlarmManager` wakeups (re-armed on reboot via `BootReceiver`) triggering `DailyReservationWorker` (today's reserved meals + unsubmitted/manual deadlines for today & tomorrow) and `WednesdayMenuCheckWorker` (30-minute Wednesday polling from `10:00 AM` until all active cafeterias publish).
   - `MainViewModel` combines 4 live Room `Flow`s with ephemeral UI state into `StateFlow<MainUiState>`, reactively driving Jalali calendar dots, filters, cards, and dynamic Material 3 theming.

### 🤖 Built With Vibe Coding
Built and iterated through **Vibe Coding** with **Gemini 4 Hydrogen** in **Antigravity**.

### 💬 Feedback, Ideas & Bug Reports
Found a bug, edge case (such as a new PDF deadline format), or have an idea for a feature? I'd love to hear from you so I can fix and improve it—feel free to reach out via **Telegram DM** or open a **GitHub Issue** right here in this repository!

### 🔐 Privacy & Disclaimer
- **Unofficial student project:** Not affiliated with or endorsed by Amirkabir University of Technology.
- **Safe & Transparent Interactions:** AUT Courses (`courses.aut.ac.ir`) access is strictly **Read-Only** (never submits or alters coursework). On `food.aut.ac.ir`, reservations/cancellations only happen when you explicitly tap Reserve/Cancel and confirm the dialog—never automatically in the background.
- **Zero third-party servers:** Credentials remain encrypted locally via `EncryptedSharedPreferences` (`AES256_SIV` / `AES256_GCM`) and are only sent directly to official `aut.ac.ir` endpoints.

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
