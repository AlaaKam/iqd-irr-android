package com.tomanusd.rate;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

/**
 * Battery-saver exemption, plus each phone brand's own "let this app run in the background"
 * screens and steps (Huawei, Honor, Xiaomi/Redmi/Poco, Samsung, Oppo/Realme/OnePlus, Vivo/iQOO).
 */
public final class Power {
    private Power() {}

    // ---- standard Android battery limit --------------------------------------------------

    public static boolean unrestricted(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    /** Shows Android's "Let app always run in background?" prompt (falls back to the battery list). */
    public static void askUnrestricted(Activity a) {
        if (Build.VERSION.SDK_INT < 23) return;
        if (!open(a, new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                Uri.parse("package:" + a.getPackageName())))) {
            open(a, new Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"));
        }
    }

    // ---- phone brands ------------------------------------------------------------------------

    /** One button: a brand settings screen, tried in order until one exists on this phone. */
    public static final class Action {
        final String[] label;          // English, Arabic, Persian
        final String[][] screens;      // {package, activity}
        final boolean xiaomiExtras;    // Xiaomi's battery screen wants the app's name and package

        Action(String[] label, boolean xiaomiExtras, String[]... screens) {
            this.label = label;
            this.screens = screens;
            this.xiaomiExtras = xiaomiExtras;
        }

        public String label(Context c) { return label[L.lang(c)]; }

        /** Opens the brand screen; if none exists, this app's own settings page. */
        public void open(Activity a) {
            for (String[] s : screens) {
                Intent i = new Intent().setComponent(new ComponentName(s[0], s[1]));
                if (xiaomiExtras) {
                    i.putExtra("package_name", a.getPackageName());
                    i.putExtra("package_label", a.getString(R.string.app_name));
                }
                if (i.resolveActivity(a.getPackageManager()) != null && Power.open(a, i)) return;
            }
            appInfo(a);
        }
    }

    public static final class Vendor {
        final String[] title, steps;
        public final Action[] actions;

        Vendor(String[] title, String[] steps, Action... actions) {
            this.title = title;
            this.steps = steps;
            this.actions = actions;
        }

        public String title(Context c) { return title[L.lang(c)]; }
        public String steps(Context c) { return steps[L.lang(c)]; }
    }

    private static final String[] APP_INFO = {"App info", "معلومات التطبيق", "اطلاعات برنامه"};

    static final Vendor HUAWEI = new Vendor(
            new String[]{"Huawei: App launch", "هواوي: تشغيل التطبيقات", "هواوی: اجرای برنامه"},
            new String[]{
                    "1. Open App launch and find this app.\n2. Turn off \"Manage automatically\".\n3. Turn on Auto-launch, Secondary launch and Run in background.",
                    "1. افتح «تشغيل التطبيقات» وابحث عن التطبيق.\n2. أوقف «الإدارة التلقائية».\n3. فعّل التشغيل التلقائي والتشغيل الثانوي والتشغيل في الخلفية.",
                    "۱. «اجرای برنامه» را باز کنید و این برنامه را پیدا کنید.\n۲. «مدیریت خودکار» را خاموش کنید.\n۳. اجرای خودکار، اجرای ثانویه و اجرا در پس‌زمینه را روشن کنید."},
            new Action(new String[]{"App launch", "تشغيل التطبيقات", "اجرای برنامه"}, false,
                    new String[]{"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                    new String[]{"com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"},
                    new String[]{"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"}));

    static final Vendor HONOR = new Vendor(
            new String[]{"Honor: App launch", "هونر: تشغيل التطبيقات", "آنر: اجرای برنامه"},
            HUAWEI.steps,
            new Action(new String[]{"App launch", "تشغيل التطبيقات", "اجرای برنامه"}, false,
                    new String[]{"com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                    new String[]{"com.hihonor.systemmanager", "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity"},
                    new String[]{"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                    new String[]{"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"}));

    static final Vendor XIAOMI = new Vendor(
            new String[]{"Xiaomi: Autostart & battery", "شاومي: التشغيل التلقائي والبطارية", "شیائومی: اجرای خودکار و باتری"},
            new String[]{
                    "1. Autostart: turn it on for this app.\n2. Battery saver: choose \"No restrictions\".\n3. Optional: in Recents, long-press the app's card and tap the lock.",
                    "1. التشغيل التلقائي: فعّله لهذا التطبيق.\n2. توفير البطارية: اختر «بلا قيود».\n3. اختياري: في التطبيقات الأخيرة اضغط مطولًا على بطاقة التطبيق واقفلها.",
                    "۱. اجرای خودکار: برای این برنامه روشن کنید.\n۲. صرفه‌جویی باتری: «بدون محدودیت» را انتخاب کنید.\n۳. اختیاری: در برنامه‌های اخیر، کارت برنامه را نگه دارید و قفل کنید."},
            new Action(new String[]{"Autostart", "التشغيل التلقائي", "اجرای خودکار"}, false,
                    new String[]{"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                    new String[]{"com.miui.securitycenter", "com.miui.appmanager.ApplicationsDetailsActivity"}),
            new Action(new String[]{"Battery saver", "توفير البطارية", "صرفه‌جویی باتری"}, true,
                    new String[]{"com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"}));

    static final Vendor SAMSUNG = new Vendor(
            new String[]{"Samsung: Battery", "سامسونج: البطارية", "سامسونگ: باتری"},
            new String[]{
                    "1. App battery: choose \"Unrestricted\".\n2. Background usage limits: add this app to \"Never sleeping apps\" and make sure it isn't in \"Sleeping\" or \"Deep sleeping apps\".",
                    "1. بطارية التطبيق: اختر «غير مقيد».\n2. حدود الاستخدام في الخلفية: أضف التطبيق إلى «التطبيقات التي لا تدخل في السكون أبدًا» وتأكد أنه ليس ضمن التطبيقات النائمة أو النائمة بعمق.",
                    "۱. باتری برنامه: «بدون محدودیت» را انتخاب کنید.\n۲. محدودیت‌های استفاده در پس‌زمینه: این برنامه را به «برنامه‌هایی که هرگز نمی‌خوابند» اضافه کنید و مطمئن شوید در فهرست خواب یا خواب عمیق نیست."},
            new Action(APP_INFO, false),
            new Action(new String[]{"Sleeping apps", "التطبيقات النائمة", "برنامه‌های خواب"}, false,
                    new String[]{"com.samsung.android.lool", "com.samsung.android.sm.battery.ui.usage.CheckableAppListActivity"},
                    new String[]{"com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"},
                    new String[]{"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"},
                    new String[]{"com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity"}));

    static final Vendor OPPO = new Vendor(
            new String[]{"Oppo / Realme / OnePlus: Auto launch", "أوبو / ريلمي / ون بلس: التشغيل التلقائي", "اوپو / ریلمی / وان‌پلاس: اجرای خودکار"},
            new String[]{
                    "1. Auto launch: turn it on for this app.\n2. App info → Battery: allow background activity.",
                    "1. التشغيل التلقائي: فعّله لهذا التطبيق.\n2. معلومات التطبيق ← البطارية: اسمح بالنشاط في الخلفية.",
                    "۱. اجرای خودکار: برای این برنامه روشن کنید.\n۲. اطلاعات برنامه ← باتری: فعالیت در پس‌زمینه را مجاز کنید."},
            new Action(new String[]{"Auto launch", "التشغيل التلقائي", "اجرای خودکار"}, false,
                    new String[]{"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                    new String[]{"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                    new String[]{"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
                    new String[]{"com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"}),
            new Action(APP_INFO, false));

    static final Vendor VIVO = new Vendor(
            new String[]{"Vivo / iQOO: Background", "فيفو / iQOO: الخلفية", "ویوو / iQOO: پس‌زمینه"},
            new String[]{
                    "1. Auto-start: turn it on for this app.\n2. Battery → Background power: allow high background power use.",
                    "1. التشغيل التلقائي: فعّله لهذا التطبيق.\n2. البطارية ← استهلاك الخلفية: اسمح بالاستهلاك العالي في الخلفية.",
                    "۱. اجرای خودکار: برای این برنامه روشن کنید.\n۲. باتری ← مصرف پس‌زمینه: مصرف بالا در پس‌زمینه را مجاز کنید."},
            new Action(new String[]{"Auto-start", "التشغيل التلقائي", "اجرای خودکار"}, false,
                    new String[]{"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                    new String[]{"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"},
                    new String[]{"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"}),
            new Action(APP_INFO, false));

    /** This phone's brand helper, or null for brands that only need the standard battery setting. */
    public static Vendor vendor() {
        String m = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase();
        if (m.contains("honor")) return HONOR;
        if (m.contains("huawei")) return HUAWEI;
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) return XIAOMI;
        if (m.contains("samsung")) return SAMSUNG;
        if (m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) return OPPO;
        if (m.contains("vivo") || m.contains("iqoo")) return VIVO;
        return null;
    }

    public static void appInfo(Activity a) {
        open(a, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + a.getPackageName())));
    }

    private static boolean open(Activity a, Intent i) {
        try {
            a.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
