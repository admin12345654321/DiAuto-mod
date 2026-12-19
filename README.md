# DiAuto 0.3.12-mod1

A modified fork of **[shihabal3amri/DiAuto](https://github.com/shihabal3amri/DiAuto)** — the wireless/USB Android Auto receiver for BYD DiLink head units.

Upstream base: `e11553c` (v0.3.12), AGPL-3.0.

---

## What this fork changes

### 1. Wider device range

| | Upstream | Here |
| --- | --- | --- |
| minSdk | 16 / 21 (flavours) | **26 — Android 8.0** |
| targetSdk | 36 | 36 (the APK installs and runs on Android 17; AGP 8.13 does not know API 37 as a build target) |
| ABIs | arm64-v8a, armeabi-v7a, x86, x86_64 | **arm64-v8a, armeabi-v7a** |
| versionCode / versionName | 112 / 0.3.12 | **113 / 0.3.12-mod1** |

The x86 images were dropped — every DiLink-class head unit is ARM, and they only doubled the download.

**32-bit note:** the repository ships FFmpeg prebuilts for `arm64-v8a` only. On `armeabi-v7a` CMake skips them automatically, so HEVC falls back to the hardware decoder there; `arm64-v8a` keeps the software fallback.

### 2. Per-app volume boost (new feature)

The problem it solves: some head-unit apps — Amap's car edition is the usual example — are already at 100% of their own volume slider and still too quiet. Their playback gain is low; the car's volume knob is a different thing.

The fix is a `LoudnessEnhancer` attached to **audio session 0**, i.e. the global output mix, so every app's audio passes through it. **No root required.**

- Global gain: **0 … +20 dB**, in 0.1 dB steps.
- Each package can carry its own gain; the active profile follows whichever app is in the foreground (`UsageStatsManager`). Without usage access every app simply uses the global value.
- Runs in a foreground service and restores itself after boot while the switch is on.
- `Apply to all apps` writes one profile for everything; long-press a row to drop a single profile.
- The status line shows whether it is running, the current foreground package and the gain actually applied — or the reason the platform refused to create the effect.

Entry point: **Settings → App volume boost**.

#### Using it (Amap example)

1. Turn on **Boost output loudness**.
2. Set the global gain to about **+8 … +12 dB** (above that it clips easily).
3. Press **Allow Usage access** and grant it to DiAuto — or over ADB:
   ```
   adb shell appops set com.andrerinas.headunitrevived GET_USAGE_STATS allow
   ```
4. Find Amap in the list and push its slider higher than the global value.
5. From then on the Amap profile is applied while it is in the foreground and other apps get their own.

#### Known limits

- `LoudnessEnhancer` can only add gain, never attenuate.
- Whether it works at all depends on the unit's AudioFlinger allowing a third-party effect on the output mix. If the status line says the effect could not be created, this unit does not — the Shizuku/root route would be needed instead (not implemented).
- This is extra loudness on the whole output, not another notch on an app's own volume key; only one profile is active at a time, which on a head unit matches reality — one app is playing.
- Android Auto audio arrives over the AAP stream and has its own pre-existing Media / Assistant / Navigation offsets in Settings; the two are independent.

---

## Building

JDK 17, Android SDK Platform 36 + Build-Tools 36.0.0, NDK `29.0.14206865`, CMake `3.22.1`.

```bash
# local.properties
sdk.dir=/path/to/android-sdk

# key.properties (root, for signing)
storeFile=../headunit-release-key.jks
storePassword=******
keyAlias=headunit-revived
keyPassword=******

./gradlew :app:assembleGithubRelease
# app/build/outputs/apk/github/release/com.andrerinas.headunitrevived_0.3.12-mod1.apk
```

`gradle.properties` in this fork is tuned for a 4 GB build machine (single JVM, `kotlin.compiler.execution.strategy=in-process`, two workers) and `lint.checkReleaseBuilds` is off because `lintVital` does not fit in that heap. Raise `org.gradle.jvmargs` on a bigger machine.

The full diff against upstream is in [`DiAuto-0.3.12-mod1.patch`](DiAuto-0.3.12-mod1.patch).

---

## Installing

Releases published from this fork are signed with a self-made key, so they cannot be installed over an official DiAuto build:

1. Uninstall the official DiAuto (its settings and pairing go away).
2. Install the APK from the releases page, or `adb install -r <apk>`.

---

## Licence

Upstream DiAuto is **AGPL-3.0** (see `LICENSE`), and this fork keeps it. If you distribute a build of this fork — to a friend, on a forum, in a shop — you have to make this source available under the same licence.

DiAuto is not affiliated with Google or BYD. Android Auto is a trademark of Google LLC.
