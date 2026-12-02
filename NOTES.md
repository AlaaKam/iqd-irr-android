# NOTES — IQD ⇄ IRR (Android)

Working notes for continuing this project in a new chat. Keep the **Changelog** at the bottom updated after every change.
The iPhone version lives in a separate repository: [AlaaKam/iqd-irr-ios](https://github.com/AlaaKam/iqd-irr-ios) (its own `NOTES.md`).

> Never put the signing key (`release.keystore`), its password, or any other secret in this repository or in this file.

## What the app does

A one-screen rates app plus a home-screen widget for people dealing in **Iraqi dinar, Iranian toman and US dollar**:

- **Rates card** (in this order): 🇮🇶 1 $ = X IQD · 🇮🇷 1 $ = X Toman · 🥇 Gold 21 (IQD per mithqal). A green ▲ / red ▼ next to each rate shows the direction of its last change.
  - Tap a rate → its chart. Long-press the dinar or toman rate → type it by hand.
- **Converter**: three boxes in the order USD → IQD → Toman. Typing in any box fills the other two (through the dollar). Thousands separators are added while typing.
- **Fixed box** under the converter: "1,000 IQD = X Toman" at today's rates, with the toman amount written in Arabic words (English digits), e.g. "179 ألف و612 تومان". The converter card is kept the same height as the rates card.
- **Price Index** page (مؤشر الأسعار / شاخص قیمت — formerly "Charts"): Dinar / Toman / Gold tabs on top, Day / Week / Month / Year buttons below the chart, change ▲/▼ with %, high/low, drag a finger to read a value. Works offline from history saved on the phone.
- **Sharing**: share button at the top = text (Telegram/WhatsApp); 📷 button next to "US Dollar" = picture of the rates + converter with the typed amount (buttons hidden).
- **Languages**: English / العربية / فارسی, chosen in **Settings** (no longer on the home screen); switches instantly with right-to-left layout. Persian uses Persian digits; English and Arabic use 0-9. The widget, notification and shared text follow the chosen language.
- **Font**: Hooj (F37 Hooj Arabic, trial) for English and Arabic; Persian keeps the system font (Hooj has no Persian letters).
- **Settings** (⚙️): language; auto update on/off; interval 15 min / 30 min / 1 hour / 3 hours; notifications on/off; notification sound on/off; **Background updates** card with the battery-limit status and phone-brand buttons.
- **In-app updates** (Android only, like Hamsa): the app checks the latest release's `version.json` (on opening and with background updates, at most every 6 h). A notification "Update available" opens Settings → **App update**, which shows the version and what's new; **Update** downloads the APK with progress, checks its SHA-256, and opens Android's installer. First time only, Android asks to allow "install unknown apps" for this app. About moved to the bottom of Settings.
- **Background updates & notifications**: a notification with a custom sound appears only when a rate **changes**; each new one replaces the previous.
- **Phone-brand helpers**: detects Huawei, Honor, Xiaomi/Redmi/Poco, Samsung, Oppo/Realme/OnePlus, Vivo/iQOO and shows that brand's own steps and buttons that open its auto-start / battery screens.
- Credit line at the bottom: "Designed and programmed by AK" (gradient, small).

## Project structure

No Gradle — built with the plain Android SDK tools (see *How to build*).

| Path | What it is |
|---|---|
| `AndroidManifest.xml` | Package `com.tomanusd.rate`, version, permissions, activities, widget, alarm/boot receiver, job service, share provider |
| `build.sh` | Builds and signs `IQD-IRR-Rates.apk` (aapt2 → javac → dx → zipalign → apksigner) |
| `.github/workflows/release-apk.yml` | GitHub Actions: on a new `versionCode`, builds + signs the APK and publishes release `v<code>` (marked latest) with `IQD-IRR-Rates.apk` and `version.json` |
| `release-notes.json` | "What's new" per version code, in en/ar/fa — shown in Settings and the update notification |
| `HOW-TO-INSTALL.md` | Short install guide for users (install, background setup per phone brand, widget, features) |
| `assets/fonts/hooj.otf` | Hooj font (trial) |
| `res/layout/` | `activity_main` (home), `activity_chart`, `activity_settings`, `widget_rate` + `widget_rate_rtl` (widget, LTR/RTL) |
| `res/drawable/`, `res/color/`, `res/values/` | Shapes, gradients, icons (vector), colors, styles, ids, app name |
| `res/mipmap-*/` | Launcher icon (legacy PNGs + adaptive icon foreground) |
| `res/raw/notify_sound.mp3` | Notification sound |
| `res/xml/rate_widget_info.xml` | Widget size/settings |
| `test/ParseTest.java` | Unit test for the arzdigital rate parser (plain Java, no Android needed) |
| `icon-preview.png` | The app icon at 512 px |

Java sources (`src/com/tomanusd/rate/`):

| File | Role |
|---|---|
| `MainActivity` | Home screen: rates card, converter, 1,000-IQD box, refresh, text/screenshot share, manual rates, first-run background prompt |
| `ChartActivity`, `ChartView` | Charts page and the custom-drawn line chart with drag-to-read |
| `SettingsActivity` | Settings page (language, toggles, interval chips, background/brand card, app update, About) |
| `AppUpdate` | In-app update: reads version.json, download with progress + SHA-256 check, install permission, hands the APK to the installer |
| `Words` | Toman amounts in Arabic words ("2 مليون و345 ألف تومان") |
| `RateWidget` | Home-screen widget (rates, arrows, update time, ↻ button) |
| `RateFetcher` | Fetches + parses the toman rate from arzdigital.com (pairs toman/dollar amounts on the page) |
| `IraqFetcher` | Dinar rate and gold 21 from iraqsm.com JSON |
| `Updater` | Fetches the three rates in parallel; saves them and adds them to history |
| `BackgroundUpdate` | What every automatic update does (fetch → widget → notify on change → backfill) |
| `Scheduler`, `AlarmReceiver`, `UpdateJob` | Background scheduling: Doze-safe alarm + backup periodic job; restart after reboot/app update |
| `Notifier` | Notification (two channels: with sound / silent; Android 8+ APIs called by reflection) |
| `History` | SQLite history (`history.db`): all points for 40 days, then one per day |
| `Backfill` | One-time download of past daily rates for the charts |
| `Rates` | Saved current rates, previous values (arrows), share text |
| `Prefs` | Settings storage (auto, notify, sound, interval minutes, flags) |
| `L` | All texts in English / Arabic / Persian, RTL, Persian digits |
| `Num` | Number parsing/formatting (Persian/Arabic digits, separators, dates) |
| `Fonts` | Applies Hooj (EN/AR) or the system font (FA) to all texts |
| `Power` | Battery-limit exemption + per-brand background-setting screens and steps |
| `ShareProvider` | Shares the screenshot PNG with other apps, and the downloaded update APK with Android's installer |

## How to release an update (normal way: GitHub Actions)

1. Make the change; bump `android:versionCode` (+1) and `android:versionName` in `AndroidManifest.xml`.
2. Add a `release-notes.json` entry for the new code (`en`, `ar`, `fa`).
3. Push to `main`. **Release APK** builds, signs and publishes release `v<code>`; apps see it within ~6 h (or at once from Settings → App update → Check for updates).

One-time setup — two repository secrets (GitHub → repo **Settings → Secrets and variables → Actions → New repository secret**):
- `KEYSTORE_B64` — the `release.keystore` file as base64 text (macOS/Linux: `base64 -i release.keystore`; Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore"))`)
- `KS_PASS` — the keystore password
Without them the workflow stops with a clear error and publishes nothing. Never commit the keystore or put its password in any file.

Update check URL (in `AppUpdate.INFO_URL`): `https://github.com/AlaaKam/iqd-irr-android/releases/latest/download/version.json` — later this can point to the user's own server.

## How to build locally

Linux, no Gradle, no Android Studio:

```bash
sudo apt-get install android-sdk-build-tools android-sdk-platform-23 apksigner dalvik-exchange
cp /path/to/release.keystore .           # private key, kept outside GitHub (.gitignore blocks it)
KS_PASS='<keystore password>' ./build.sh # the script stops and asks for KS_PASS if it isn't set
```

- Output: `IQD-IRR-Rates.apk` in the project folder (git-ignored).
- **Signing**: updates must be signed with the same `release.keystore`, otherwise Android refuses to install them over the existing app (users would have to uninstall and lose their chart history). If no keystore is present the script creates a *new* one — only do that for a brand-new app.
- Bump `android:versionCode` / `android:versionName` in `AndroidManifest.xml` for each release.
- Parser test: `javac -d /tmp/t src/com/tomanusd/rate/RateFetcher.java src/com/tomanusd/rate/Num.java test/ParseTest.java && java -cp /tmp/t ParseTest`.

## Where the rates come from

| Rate | Source | Notes |
|---|---|---|
| Toman per $1 (free market) | **arzdigital.com** converter page `https://arzdigital.com/convert/ir-toman/united-states-dollar/?amount=29340000` | HTML page, parsed by `RateFetcher.parse`. Fallback in the app: loads the page in a hidden WebView and reads its text |
| IQD per $1 (Baghdad Al-Kifah street rate, not the official CBI rate) | **IQWealth** `https://iraqsm.com/data/fx.json` → `parallel.sell` | Free, no key, attribution required (shown in About). Feed refreshes about every 15 min in the daytime |
| Gold 21K per mithqal (IQD) | **IQWealth** `https://iraqsm.com/data/gold.json` → `gramByCarat[karat=21].mithqalIqd` | Calculated daily |
| Chart history (one-time) | Toman: `https://api.priceto.day/v1/history/irr/usd?from=YYYY-MM-DD` (tgju, rials ÷ 10) · Dinar: `https://iraqsm.com/data/fx-history.json` (since 27 Aug 2026) · Gold: `gold.json → history` (7 days) | Loaded once on first open, then the app stores its own data |

**Update frequency**: automatic every 15 min / 30 min / 1 hour / 3 hours (Settings; default 1 hour), on opening the app if the last update is over 5 minutes old, and on the widget's ↻ button.

## Minimum Android version and why

- **minSdk 21 (Android 5.0)**: Material theme, vector drawables, JobScheduler.
- **targetSdk 34**: Android 14+ refuses to install apps that target very old versions.
- **Compiled against API 23** because that is the newest `android.jar` available from Ubuntu's packages (Google's download host was blocked in the build environment). Newer APIs (notification channels, `Notification.Builder(context, channel)`) are called by reflection, and constants like `PendingIntent.FLAG_IMMUTABLE` are written as literal values.

## Problems we hit and how we fixed them

- **arzdigital.com resets connections from cloud servers** → couldn't inspect the page; wrote a tolerant parser (pairs nearby toman/dollar amounts, biggest agreeing group wins) + hidden-WebView fallback + manual long-press entry.
- **No `d8` / Google SDK downloads** → used Ubuntu's `dalvik-exchange` (dx) and Java 8 bytecode (no lambdas).
- **Background updates only ran when the app was opened** (Doze, app standby, and OEM battery managers — especially Huawei) → Doze-safe `setAndAllowWhileIdle` alarm + backup periodic job, restart on boot/app update, battery-limit exemption prompt, and per-brand helper screens/steps.
- **Changing the update interval didn't take effect** (an existing job was kept) → new job IDs per version, old IDs cancelled, job rescheduled when the interval differs.
- **mithqaly.com** (considered for the dinar rate) is behind a Cloudflare bot check → not used; iraqsm.com used instead.
- **Notification sound can't change after a channel is created** (Android 8+) → two channels: with sound and silent.
- **Signing key in a public repo** → key kept out of git; `build.sh` reads the password from `KS_PASS`.

## Known issues / not yet verified

- Never tested on a real device by the developer side — the user is testing. Verify: toman rate vs arzdigital in a browser, language switching/RTL, screenshot share, chart drag, notification sound, widget refresh.
- Toman chart history comes from tgju (priceto.day) but live updates from arzdigital; if they differ, the chart shows a step where the app's own data starts.
- Phone-brand screens change between OS versions; a button that can't find its screen falls back to the app's **App info** page. Ask users for the phone model if a button opens the wrong place.
- Gold history starts with only 7 days.
- Hooj is a **trial** font: personal use only; buy a license before publishing.
- Widget and notifications use the system font (Android doesn't allow custom fonts there).

## Ideas for future improvements

- **Own server (VPS, where Hamsa runs)** — agreed plan for later: host `version.json` there (control when updates are offered), then a **rates API** (server fetches every few minutes; all apps read from it; fixes to scraping without app updates; full chart history). First test whether arzdigital.com answers from the VPS (it refuses many data-center IPs).
- Mac version (see iOS repo notes): iPhone widgets on Mac, or a Mac app with menu-bar rates + widget.
- Rate alerts (notify when the dinar goes above/below a value).
- More cities (Erbil, Basra…) — iraqsm offers them on a paid API plan.
- A second toman source as a fallback if arzdigital changes its page.
- Build the APK on GitHub Actions with the keystore stored as an encrypted repository secret.

## Changelog

- **2026-12-02 · v7** — "Charts" renamed **Price Index** (مؤشر الأسعار); fixed **1,000 IQD → toman** box with Arabic words; smaller converter, same height as the rates card; language and About moved to Settings; **in-app updates** (version.json, download with progress, SHA-256 check, installer) + GitHub Actions release workflow (`release-apk.yml`, secrets `KEYSTORE_B64` / `KS_PASS`).
- **2026-11-29** — Added NOTES.md.
- **2026-11-28 · v6** — Background helpers for Huawei, Honor, Xiaomi/Redmi/Poco, Samsung, Oppo/Realme/OnePlus, Vivo/iQOO.
- **2026-11-28 · v5** — Charts page (Day/Week/Month/Year), saved history + one-time backfill, intervals 15/30/60/180 min, Doze-safe alarm + boot restart, battery prompt.
- **2026-11-27 · v4** — Hooj font, settings page, dinar first, ▲/▼ arrows, long-press manual dinar rate, credit line.
- **2026-11-27 · v3** — English/Arabic/Persian with RTL and Persian digits, text + screenshot share, hourly updates, notify only on change.
- **2026-11-27 · v2** — Iraqi dinar + gold 21 from iraqsm.com, new icon and design, notification with custom sound, share, widget.
- **2026-11-27 · v1** — Toman ⇄ dollar from arzdigital, converter, widget.
