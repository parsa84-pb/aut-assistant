package ir.aut.foodnotifier.ui.screens

import ir.aut.foodnotifier.ui.PlatformBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class GuideSection(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val paragraphs: List<String>
)

private val GUIDE_SECTIONS = listOf(
    GuideSection(
        title = "۱. تقویم یکپارچه، رزرو دستی و فیلترها",
        subtitle = "نمای اصلی برنامه، رنگ نقاط، رزرو تک‌کلیک و رویداد شخصی",
        icon = Icons.Default.CalendarMonth,
        paragraphs = listOf(
            "• در صفحه «تقویم»، زیر هر تاریخ نقطه‌های رنگی نمایش داده می‌شوند که به‌ترتیب وضعیت غذای رزروشده، غذای باز، استخر، باشگاه، ددلاین کورسز و رویداد شخصی را نشان می‌دهند.",
            "• روی هر روز لمس کنید تا تمام وعده‌های غذا، سلف‌های مکمل، استخر/بدنسازی، ددلاین‌های کورسز و رویدادهای شخصی همان روز را ببینید و با یک لمس رزرو یا لغو کنید.",
            "• با نوار فیلتر زیر تقویم می‌توانید نمایش را فقط روی «رزرو شده»، «قابل رزرو»، «استخر و باشگاه» یا «فقط ددلاین‌ها» محدود کنید.",
            "• دکمه «+ رویداد دستی» در پایین تقویم برای ثبت یادآورهای شخصی (امتحان، کار یا قرار) روی همان روز است؛ این رویدادها را هر زمان می‌توانید با آیکون مداد ویرایش یا با آیکون حذف پاک کنید و در نوتیفیکیشن روزانه هم یادآوری می‌شوند."
        )
    ),
    GuideSection(
        title = "۲. رزرو خودکار غذا (ناهار، شام و مکمل)",
        subtitle = "حالت یک‌لمس هوشمند، تمام‌خودکار و ترتیب اولویت‌ها",
        icon = Icons.Default.Restaurant,
        paragraphs = listOf(
            "• در تب وسط («خودکار ← قوانین رزرو خودکار ← غذا») می‌توانید قوانین ناهار و شام را تنظیم کنید.",
            "• حالت «یک‌لمس هوشمند»: هر بار منوی هفته بعد منتشر شود، سبد پیشنهادی آماده شده و در نوتیفیکیشن دکمه «رزرو خودکار الان» ظاهر می‌شود؛ فقط با یک لمس کل هفته رزرو می‌گردد.",
            "• حالت «تمام‌خودکار با قفل ایمنی»: به‌محض انتشار هفته بعد در پس‌زمینه، اپ با رعایت سقف قیمت و قفل اعتبار رزروها را ثبت کرده و گزارش کامل می‌فرستد.",
            "• می‌توانید ترتیب اولویت سلف‌ها (دکمه‌های بالا/پایین) را بچینید. سلف‌های «غذای مکمل» به‌صورت پیش‌فرض در رزرو خودکار غیرفعال هستند تا تصادفاً غذای گران رزرو نشود؛ در صورت نیاز می‌توانید دستی به لیست اولویت اضافه کنید.",
            "• اولویت غذاها: نام یا کلمه کلیدی غذاها (مثلاً «کباب»، «قورمه») را به ترتیب علاقه وارد کنید و غذاهایی که دوست ندارید را در «لیست خط قرمز» بگذارید. همچنین تعیین کنید وقتی غذای محبوبی نبود «اولین غذای موجود»، «ارزان‌ترین» رزرو شود یا «رزرو نکند».",
            "• استراتژی «اول غذای محبوب، بعد سلف» بین سلف‌های مجاز شما دنبال غذای رده اول می‌گردد؛ استراتژی «اول سلف، بعد غذا» ابتدا سلف اول را چک می‌کند و اگر پر یا بسته بود سراغ سلف بعدی می‌رود."
        )
    ),
    GuideSection(
        title = "۳. رزرو خودکار باشگاه و استخر",
        subtitle = "قوانین تکرارشونده هفتگی با انتخاب دقیق سانس",
        icon = Icons.Default.FitnessCenter,
        paragraphs = listOf(
            "• بخش «باشگاه / استخر» کاملاً مستقل از غذاست؛ مثلاً می‌توانید باشگاه را روی «تمام‌خودکار» بگذارید تا به‌محض باز شدن سانس پر نشود، و غذا را روی «یک‌لمس» نگه دارید.",
            "• با «+ افزودن قانون باشگاه / استخر» رشته ورزشی (استخر یا بدنسازی پسران/دختران)، روزهای هفته (مثلاً فقط سه‌شنبه‌ها) و سانس‌های دقیق را انتخاب کنید تا با کلاس یا کارتان تداخل نداشته باشد.",
            "• اگر چند سانس مجاز را به ترتیب اولویت اضافه کنید، اپ اول سراغ سانس اول می‌رود و در صورت پر بودن به ترتیب سانس بعدی را انتخاب می‌کند.",
            "• اپ برای هر روز در هر رشته ورزشی حداکثر یک سانس رزرو می‌کند و اگر خودتان قبلاً رزرو کرده باشید مزاحم رزرو شما نمی‌شود."
        )
    ),
    GuideSection(
        title = "۴. پیش‌نمایش (Dry Run) و احترام به لغو دستی",
        subtitle = "تست امن قوانین و جلوگیری از رزرو مجدد بعد از لغو",
        icon = Icons.Default.AutoAwesome,
        paragraphs = listOf(
            "• در نمای «وضعیت هفته بعد»، کارت «پیش‌نمایش سبد پیشنهادی» دقیقاً نشان می‌دهد قوانینی که ساخته‌اید روی منوی موجود چه غذاها یا سانس‌هایی را انتخاب می‌کنند — بدون اینکه تغییری در حساب شما بدهد.",
            "• اگر غذایی یا سانسی که اپ رزرو کرده بود را خودتان به‌صورت دستی لغو (Cancel) کنید، آن روز و وعده به‌عنوان «لغو دستی» علامت می‌خورد تا در بررسی‌های بعدی دوباره خودکار رزرو نشود. هر زمان بخواهید می‌توانید از تنظیمات/قوانین قفل لغوهای دستی را پاک کنید."
        )
    ),
    GuideSection(
        title = "۵. بازه‌های زمانی پایش خودکار و تنظیمات باتری",
        subtitle = "تعیین دلخواه روز و ساعت بررسی با کف ایمنی ۱۵ دقیقه",
        icon = Icons.Default.BatteryChargingFull,
        paragraphs = listOf(
            "• در تب «خودکار ← وضعیت هفته بعد ← افزودن بازه» می‌توانید به جای محدود ماندن به چهارشنبه‌ها، هر چند بازهٔ دلخواه روز و ساعت (مثلاً سه‌شنبه‌ها ۱۰:۰۰ تا ۱۲:۰۰ و چهارشنبه‌ها ۱۱:۰۰ تا ۱۷:۰۰) تعریف یا فعال/غیرفعال کنید.",
            "• فاصلهٔ بررسی در طول بازه‌های فعال (۱۵، ۲۰، ۳۰، ۴۵ یا ۶۰ دقیقه) با حداقل ایمنی ۱۵ دقیقه تنظیم شده است تا فشار بی‌مورد به سرور دانشگاه وارد نشود.",
            "• در اندروید، برای اینکه سیستم‌عامل (به‌خصوص شیائومی، سامسونگ و هوآوی) اجرای پس‌زمینه را به تأخیر نیندازد، Battery اپ را روی «Unrestricted / بدون محدودیت» بگذارید. در دسکتاپ تا زمان باز بودن پنجره یا آیکون System Tray، پایش سر وقت اجرا می‌شود."
        )
    ),
    GuideSection(
        title = "۶. سلف‌های خوابگاهی، غذای مکمل و رزرو خودکار صبحانه",
        subtitle = "تفکیک حساب خوابگاهی و رزرو روزمحور دیلی مارکت / صبحانه",
        icon = Icons.Default.Settings,
        paragraphs = listOf(
            "• اپ به‌صورت خودکار گروه‌های حساب شما را می‌خواند؛ در حساب‌های خوابگاهی سلف‌هایی مثل «فروشگاه صبحانه - دیلی مارکت»، «سلف شام خوابگاه» و «موقوفه ناصرالاسلامی» فعال می‌شوند و در حساب‌های غیرخوابگاهی نمایش داده نمی‌شوند.",
            "• در بخش «خودکار ← قوانین رزرو خودکار ← صبحانه (خوابگاهی)»، کاربران خوابگاهی می‌توانند حالت خاموش، یک‌لمس یا تمام‌خودکار را فعال کرده و فقط روزهای هفتهٔ دلخواه را انتخاب کنند (بدون نیاز به ساعت یا سانس؛ تمام روزهای باز انتخاب‌شده با رعایت سقف قیمت و قفل اعتبار رزرو می‌شوند).",
            "• اگر بعضی سلف‌ها یا سالن‌های ورزشی را هیچ‌وقت استفاده نمی‌کنید، از بخش «تنظیمات ← سلف‌ها و بخش‌های ورزشی» تیک آن‌ها را بردارید تا هم سرعت همگام‌سازی بالاتر برود و هم لیست‌ها خلوت بمانند."
        )
    ),
    GuideSection(
        title = "۷. کورسز، ۱۳ پالت رنگی، AMOLED و بروزرسانی برنامه",
        subtitle = "کورسز فقط-خواندنی، مشکی AMOLED، سیاه و سفید و آپدیت یک‌کلیک",
        icon = Icons.Default.School,
        paragraphs = listOf(
            "• با فعال بودن همگام‌سازی کورسز، تکالیف، کوییزها و تاریخ‌های استخراج‌شده از فایل‌های PDF دروس در تقویم کنار وعده‌های غذا نمایش داده می‌شوند (کاملاً فقط-خواندنی و بدون هیچ تغییری در سامانه کورسز).",
            "• در بخش «تنظیمات ← ظاهر برنامه» می‌توانید از میان ۱۳ پالت رنگ اختصاصی (از جمله سیاه و سفید و سبز) و حالت‌های روشن، تیره، مشکی AMOLED (#000000) یا بر اساس سیستم انتخاب کنید؛ روی دسکتاپ تم پنجره و منوی System Tray نیز با همین رنگ‌بندی هماهنگ می‌شوند.",
            "• نسخه جدید همیشه در GitHub Releases منتشر می‌شود؛ در اندروید با کلید امضای ثابت (v1/v2/v3) مستقیم روی نسخه قبلی نصب می‌شود و در ویندوز با دکمه «دانلود و آپدیت خودکار» به‌صورت بی‌دردسر جایگزین و دوباره اجرا می‌گردد."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    onBack: () -> Unit
) {
    PlatformBackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("راهنمای کامل دستیار امیرکبیر", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val hPad = ((maxWidth - 820.dp) / 2f).coerceAtLeast(14.dp)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = hPad, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "همه‌چیز دربارهٔ کار با برنامه",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "روی هر بخش بزنید تا توضیحات کامل تنظیمات، قوانین رزرو خودکار و نکات کاربردی آن باز شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            itemsIndexed(GUIDE_SECTIONS) { idx, section ->
                var expanded by rememberSaveable { mutableStateOf(idx <= 2) }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = section.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (p in section.paragraphs) {
                                    Text(
                                        text = p,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
