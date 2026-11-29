# IQD ⇄ IRR (Android)

Android app and home-screen widget: Iraqi dinar (Baghdad Al-Kifah street rate), Iranian toman (arzdigital.com)
and gold 21 (IQWealth / iraqsm.com), with a converter, charts with saved history, hourly-or-faster background
updates, notifications with sound, English / Arabic / Persian, and phone-brand background-setting helpers
(Huawei, Honor, Xiaomi, Samsung, Oppo/Realme/OnePlus, Vivo).

Install steps for users: see [HOW-TO-INSTALL.md](HOW-TO-INSTALL.md).

## Build (Linux, no Gradle)

```bash
sudo apt-get install android-sdk-build-tools android-sdk-platform-23 apksigner dalvik-exchange
cp /path/to/your/release.keystore .      # the private signing key, never committed
KS_PASS='your-keystore-password' ./build.sh
```

The script compiles resources with aapt2, Java with javac against API 23, dexes with dx, then aligns and signs.
Updates must be signed with the same `release.keystore`, or Android won't install them over the existing app.

`test/ParseTest.java` checks the arzdigital rate parser (`javac` + `java`, no Android needed).
