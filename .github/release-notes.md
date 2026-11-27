### تغییرات نسخه ۲.۳.۲ (`v2.3.2`)

- **پشتیبانی کامل از سلف‌های خوابگاهی:**
  - تشخیص پویا و خودکار گروه سلف کاربر از سامانه (`دانشجویان روزانه خوابگاهی` با شناسه `۲۸` برای خوابگاهی‌ها و `دانشجویان روزانه` با شناسه `۲۷` برای غیرخوابگاهی‌ها).
  - نمایش سلف‌های اختصاصی خوابگاهی (مانند «فروشگاه صبحانه - دیلی مارکت»، «سلف شام خوابگاه برادران/خواهران» و «سلف خوابگاه موقوفه ناصرالاسلامی») فقط برای دانشجویان خوابگاهی بدون نمایش آن‌ها در اکانت‌های غیرخوابگاهی.
- **افزودن منوی «غذای مکمل» برای هر دو گروه:**
  - لود خودکار سلف‌های «غذای مکمل» / «غذای مکمل خوابگاهی» (از جمله رستوران باغ دانش و منوهای مکمل سلف‌ها) با جداسازی کلید دیتابیس (`personGroupId_cafeteriaId`) برای جلوگیری از تداخل سلف‌های هم‌شناسه با منوی عادی.
- **رفع خطای ریدایرکت ورود در برخی اکانت‌ها:**
  - مدیریت کامل ریدایرکت میانی `Index2` پس از ورود و تلاش مجدد برای دریافت کامل صفحه رزرو.

---

### What's New in v2.3.2

- **Dormitory Cafeteria Support:** Dynamically resolves each account's `PersonGroup` from the portal (`28` for dorm students vs `27` for non-dorm students), bringing dorm-only cafeterias (Daily Market breakfast, dorm dinner halls, Naserol-Eslami dorm) exclusively to dorm accounts.
- **Supplementary Food (`غذای مکمل`):** Automatically loads supplementary meal menus for both dorm and non-dorm accounts using composite keys (`personGroupId_cafeteriaId`) to prevent Room ID collisions with regular daily meals.
- **Login Redirect Hardening:** Handles intermediate `Index2` redirects reliably before parsing reservation groups.

---
*ساخته‌شده با Vibe Coding توسط **Gemini 4 Hydrogen** در **Antigravity** — خوشحال می‌شوم ایده‌ها و باگ‌ها را از طریق دایرکت تلگرام یا Issue به اشتراک بگذارید!*
