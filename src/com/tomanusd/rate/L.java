package com.tomanusd.rate;

import android.content.Context;
import android.view.View;

/** In-app language (English, Arabic, Persian): texts, right-to-left, and Persian digits. */
public final class L {
    public static final int EN = 0, AR = 1, FA = 2;
    static final String[] CODES = {"en", "ar", "fa"};
    static final String[] NAMES = {"English", "العربية", "فارسی"};
    static final String[] PILL = {"EN", "ع", "فا"};

    private L() {}

    public static int lang(Context c) {
        String code = c.getSharedPreferences("rate_prefs", Context.MODE_PRIVATE).getString("lang", "en");
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return i;
        return EN;
    }

    public static void setLang(Context c, int lang) {
        c.getSharedPreferences("rate_prefs", Context.MODE_PRIVATE).edit()
                .putString("lang", CODES[lang]).commit();
    }

    public static boolean rtl(Context c) {
        return lang(c) != EN;
    }

    public static int direction(Context c) {
        return rtl(c) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
    }

    /** Persian gets Persian digits and separators; English and Arabic keep 0-9. */
    public static String num(Context c, String s) {
        if (lang(c) != FA || s == null) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') ch = (char) ('۰' + (ch - '0'));
            else if (ch == ',') ch = '٬';
            else if (ch == '.') ch = '٫';
            b.append(ch);
        }
        return b.toString();
    }

    // ---- texts: {English, Arabic, Persian} --------------------------------------------

    static final String[] TITLE = {"Exchange Rates", "أسعار الصرف", "نرخ ارز"};
    static final String[] UPDATED = {"Updated %s", "آخر تحديث %s", "به‌روزرسانی %s"};
    static final String[] TAP_REFRESH = {"Tap refresh to get the rates", "اضغط تحديث لجلب الأسعار", "برای دریافت نرخ‌ها، دکمهٔ به‌روزرسانی را بزنید"};
    static final String[] UPDATING = {"Updating…", "جارٍ التحديث…", "در حال به‌روزرسانی…"};
    static final String[] ONE_USD = {"1 $ =", "1 دولار =", "۱ دلار ="};
    static final String[] TOMAN = {"Toman", "تومان", "تومان"};
    static final String[] IQD = {"IQD", "دينار", "دینار"};
    static final String[] GOLD21 = {"Gold 21 · mithqal", "ذهب عيار 21 · مثقال", "طلای ۲۱ عیار · مثقال"};
    static final String[] GOLD_SHORT = {"Gold 21", "ذهب 21", "طلای ۲۱"};
    static final String[] USD_LABEL = {"US Dollar", "دولار أمريكي", "دلار آمریکا"};
    static final String[] TOMAN_LABEL = {"Iranian Toman", "تومان إيراني", "تومان ایران"};
    static final String[] IQD_LABEL = {"Iraqi Dinar", "دينار عراقي", "دینار عراق"};
    static final String[] IQD_UNIT = {"IQD", "د.ع", "دینار"};
    static final String[] TOMAN_UNIT = {"Toman", "تومان", "تومان"};
    static final String[] RATES_UPDATED = {"Rates updated", "تم تحديث الأسعار", "نرخ‌ها به‌روز شد"};
    static final String[] NO_CONNECTION = {"No connection — showing the last rates", "لا يوجد اتصال — تُعرض آخر الأسعار", "اتصال برقرار نشد — آخرین نرخ‌ها نمایش داده می‌شود"};
    static final String[] COULDNT = {"Couldn't update:", "تعذّر تحديث:", "به‌روزرسانی نشد:"};
    static final String[] GOLD_WORD = {"Gold", "الذهب", "طلا"};
    static final String[] SHARE_RATES = {"Share rates", "مشاركة الأسعار", "اشتراک‌گذاری نرخ‌ها"};
    static final String[] SHARE_HEAD = {"💱 Exchange rates", "💱 أسعار الصرف", "💱 نرخ ارز"};
    static final String[] PER_MITHQAL = {"IQD / mithqal", "دينار / مثقال", "دینار / مثقال"};
    static final String[] NOTIF_TITLE = {"Exchange rates updated", "تم تحديث أسعار الصرف", "نرخ ارز به‌روز شد"};
    static final String[] NOTIF_CHANNEL = {"Rate updates", "تحديثات الأسعار", "به‌روزرسانی نرخ‌ها"};
    static final String[] W_FAILED = {"Couldn't update · tap to open", "تعذّر التحديث · اضغط للفتح", "به‌روزرسانی نشد · برای باز کردن بزنید"};
    static final String[] W_TAP = {"Tap ↻ to update", "اضغط ↻ للتحديث", "برای به‌روزرسانی ↻ را بزنید"};
    static final String[] LANGUAGE = {"Language", "اللغة", "زبان"};
    static final String[] ABOUT = {"About", "حول التطبيق", "درباره"};
    static final String[] ABOUT_TEXT = {
            "Toman rate: arzdigital.com\nDinar rate (Baghdad Al-Kifah) and gold 21: IQWealth (iraqsm.com)\n\n"
                    + "Rates update by themselves (change this in Settings). You get a notification when a rate changes.\n"
                    + "Long-press the dinar or toman rate to type it by hand.",
            "سعر التومان: arzdigital.com\nسعر الدينار (بورصة الكفاح، بغداد) وذهب عيار 21: IQWealth (iraqsm.com)\n\n"
                    + "تتحدث الأسعار تلقائيًا (يمكن تغيير ذلك من الإعدادات)، ويصلك إشعار عند تغيّر أي سعر.\n"
                    + "اضغط مطولًا على سعر الدينار أو التومان لإدخاله يدويًا.",
            "نرخ تومان: arzdigital.com\nنرخ دینار (بورس الکفاح بغداد) و طلای ۲۱ عیار: IQWealth (iraqsm.com)\n\n"
                    + "نرخ‌ها خودکار به‌روز می‌شوند (از تنظیمات قابل تغییر است) و با تغییر هر نرخ، اعلان دریافت می‌کنید.\n"
                    + "برای وارد کردن دستی نرخ دینار یا تومان، روی آن نگه دارید."};
    static final String[] OK = {"OK", "حسنًا", "باشه"};
    static final String[] CANCEL = {"Cancel", "إلغاء", "لغو"};
    static final String[] SAVE = {"Save", "حفظ", "ذخیره"};
    static final String[] ENTER_AMOUNT = {"Type an amount first", "اكتب مبلغًا أولًا", "اول یک مبلغ وارد کنید"};
    static final String[] MANUAL_TITLE = {"Toman for 1 $", "التومان مقابل 1 دولار", "تومان برای ۱ دلار"};
    static final String[] MANUAL_IQD_TITLE = {"Dinar for 1 $", "الدينار مقابل 1 دولار", "دینار برای ۱ دلار"};
    static final String[] SETTINGS = {"Settings", "الإعدادات", "تنظیمات"};
    static final String[] AUTO = {"Auto update", "التحديث التلقائي", "به‌روزرسانی خودکار"};
    static final String[] AUTO_SUB = {"Update the rates in the background", "تحديث الأسعار في الخلفية", "به‌روزرسانی نرخ‌ها در پس‌زمینه"};
    static final String[] EVERY = {"Update every", "التحديث كل", "به‌روزرسانی هر"};
    static final String[][] INTERVAL_CHIPS = {
            {"15 min", "30 min", "1 hour", "3 hours"},
            {"15 دقيقة", "30 دقيقة", "ساعة", "3 ساعات"},
            {"۱۵ دقیقه", "۳۰ دقیقه", "۱ ساعت", "۳ ساعت"}};
    static final String[] BG_TITLE = {"Background updates", "التحديث في الخلفية", "به‌روزرسانی در پس‌زمینه"};
    static final String[] BG_OK = {"Battery: unrestricted ✓", "البطارية: بدون قيود ✓", "باتری: بدون محدودیت ✓"};
    static final String[] BG_LIMITED = {"Battery saver can stop automatic updates", "توفير البطارية قد يوقف التحديث التلقائي", "صرفه‌جویی باتری ممکن است به‌روزرسانی خودکار را متوقف کند"};
    static final String[] ALLOW = {"Allow", "السماح", "اجازه"};
    static final String[] OPEN = {"Open", "فتح", "باز کردن"};
    static final String[] BG_PROMPT_TITLE = {"Keep rates updating", "استمرار تحديث الأسعار", "به‌روز ماندن نرخ‌ها"};
    static final String[] BG_PROMPT_TEXT = {
            "To update and notify you automatically, the app must be allowed to run in the background without battery limits.",
            "ليتم التحديث وإرسال الإشعارات تلقائيًا، يجب السماح للتطبيق بالعمل في الخلفية دون قيود البطارية.",
            "برای به‌روزرسانی و اعلان خودکار، برنامه باید بتواند بدون محدودیت باتری در پس‌زمینه اجرا شود."};
    static final String[] LATER = {"Later", "لاحقًا", "بعداً"};
    static final String[] CHART_TITLE = {"Price Index", "مؤشر الأسعار", "شاخص قیمت"};
    static final String[] VIEW_CHART = {"📈  Price Index", "📈  مؤشر الأسعار", "📈  شاخص قیمت"};
    static final String[][] CHART_TABS = {
            {"Dinar", "Toman", "Gold 21"},
            {"الدينار", "التومان", "ذهب 21"},
            {"دینار", "تومان", "طلای ۲۱"}};
    static final String[][] RANGES = {
            {"Day", "Week", "Month", "Year"},
            {"يوم", "أسبوع", "شهر", "سنة"},
            {"روز", "هفته", "ماه", "سال"}};
    static final String[] PER_USD_IQD = {"IQD per 1 $", "دينار لكل 1 دولار", "دینار برای ۱ دلار"};
    static final String[] PER_USD_TOMAN = {"Toman per 1 $", "تومان لكل 1 دولار", "تومان برای ۱ دلار"};
    static final String[] HIGH = {"High", "الأعلى", "بیشترین"};
    static final String[] LOW = {"Low", "الأدنى", "کمترین"};
    static final String[] NO_DATA = {"No data for this period yet", "لا توجد بيانات لهذه الفترة بعد", "هنوز داده‌ای برای این بازه نیست"};
    static final String[] NOTIFY = {"Notifications", "الإشعارات", "اعلان‌ها"};
    static final String[] NOTIFY_SUB = {"Alert me when a rate changes", "نبّهني عند تغيّر أي سعر", "وقتی نرخی تغییر کرد خبرم کن"};
    static final String[] SOUND = {"Notification sound", "صوت الإشعار", "صدای اعلان"};
    static final String[] SOUND_SUB = {"Play a sound with the alert", "تشغيل صوت مع التنبيه", "پخش صدا همراه اعلان"};
    static final String[] PER_1000_IQD = {"1,000 IQD =", "1,000 دينار عراقي =", "۱٬۰۰۰ دینار عراق ="};
    static final String[] UPDATE_TITLE = {"App update", "تحديث التطبيق", "به‌روزرسانی برنامه"};
    static final String[] UPDATE_CURRENT = {"Installed version: %s", "النسخة الحالية: %s", "نسخهٔ فعلی: %s"};
    static final String[] UPDATE_LATEST = {"You have the latest version ✓", "لديك أحدث نسخة ✓", "آخرین نسخه را دارید ✓"};
    static final String[] UPDATE_AVAILABLE = {"New version %s is available", "تتوفر نسخة جديدة %s", "نسخهٔ جدید %s موجود است"};
    static final String[] UPDATE_BUTTON = {"Update", "تحديث", "به‌روزرسانی"};
    static final String[] UPDATE_CHECK = {"Check for updates", "البحث عن تحديث", "بررسی به‌روزرسانی"};
    static final String[] UPDATE_CHECKING = {"Checking…", "جارٍ البحث…", "در حال بررسی…"};
    static final String[] UPDATE_DOWNLOADING = {"Downloading… %d%%", "جارٍ التحميل… %d%%", "در حال دانلود… %d%%"};
    static final String[] UPDATE_FAILED = {"Download failed — try again", "فشل التحميل — حاول مرة أخرى", "دانلود ناموفق بود — دوباره امتحان کنید"};
    static final String[] UPDATE_CHECK_FAILED = {"Couldn't check for updates", "تعذّر البحث عن تحديث", "بررسی به‌روزرسانی ممکن نشد"};
    static final String[] UPDATE_ALLOW = {
            "Allow this app to install updates, then come back and tap Update.",
            "اسمح لهذا التطبيق بتثبيت التحديثات، ثم ارجع واضغط تحديث.",
            "به این برنامه اجازهٔ نصب به‌روزرسانی بدهید، سپس برگردید و به‌روزرسانی را بزنید."};
    static final String[] UPDATE_NOTIF_TITLE = {"Update available", "يتوفر تحديث جديد", "به‌روزرسانی جدید"};
    static final String[] UPDATE_NOTIF_TEXT = {"Version %s — tap to update", "النسخة %s — اضغط للتحديث", "نسخهٔ %s — برای به‌روزرسانی بزنید"};
    static final String[] UPDATE_CHANNEL = {"App updates", "تحديثات التطبيق", "به‌روزرسانی برنامه"};
    static final String[] BAD_RATE = {"That doesn't look like a dollar rate", "هذا لا يبدو سعر دولار", "این عدد شبیه نرخ دلار نیست"};
    static final String[] SCREENSHOT_FAILED = {"Couldn't make the screenshot", "تعذّر إنشاء لقطة الشاشة", "ساخت تصویر ممکن نشد"};

    public static String t(Context c, String[] text) {
        return text[lang(c)];
    }
}
