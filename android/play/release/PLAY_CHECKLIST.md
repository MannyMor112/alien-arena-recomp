# Google Play release checklist — Alien Arena build 6

Prepared 23 December 2026 for package `io.github.mannymor112.alienarena`.
Status labels: **built** = artifact exists; **verified** = automated checks passed;
**device-run** = tested on the owner's Galaxy S23; **published** = live in Play Console.

## 1. Release facts

| Item | Value |
|---|---|
| App | Alien Arena 7.71.3 — unofficial ARM64 fan recompilation |
| Application ID | `io.github.mannymor112.alienarena` (permanent; new namespace for the Play release) |
| Version code / name | `6` / `7.71.3-build6` |
| Min / target SDK | 29 / **36** (Android 10+; meets Play API 36 requirement since 2026-08-31) |
| ABI | `arm64-v8a` only |
| Native libs | 11 `.so` files, all ELF LOAD `p_align = 0x4000` (16 KB) |
| Game data | Install-time Play Asset Delivery module `aa_data` (4,904 files, complete Debian `alien-arena-data` + fonts) |
| Signing | Release AAB signed with upload key `aa-upload` (Play App Signing recommended) |
| Upload key keystore | `android/play/keystore/aa-upload.jks` (PKCS12, RSA 4096, valid 10,000 days) |
| Upload key properties | `android/play/keystore.properties` (storeFile/storePassword/keyAlias/keyPassword) |
| Build output | `build/android/play/alien-arena-build6.aab` |
| Source offer | https://github.com/MannyMor112/alien-arena-recomp + `aa-source-build6.tar.gz` release asset |
| Privacy policy | https://mannymor112.github.io/recomp-games/alien-arena-privacy.html |
| Licence notices | https://mannymor112.github.io/recomp-games/alien-arena-licences.html |

> **Important:** Keep `aa-upload.jks` and its password backed up. The upload key is needed for every future
> update to this Play listing; if lost, request an upload-key reset in Play Console (Play App Signing keeps the
> app signing key safe on Google's side). Do not reuse the old debug keystore from build 4.

## 2. What changed from build 4 (public sideload APK)

- New permanent package ID `io.github.mannymor112.alienarena` (build 4 used `org.recomp.aa`, debug signed).
- Target SDK raised from 33 to **36**, min SDK 29 unchanged.
- Game data moved out of the base APK into an **install-time Play Asset Delivery** asset pack `aa_data`
  (`getAssets().open("data/...")` transparently reads install-time pack assets; no Play Core Java dependency).
- All native libraries rebuilt/relinked for **16 KB page sizes**:
  `libalienarena.so`, `libSDL2.so`, `libgl4es.so`, `libc++_shared.so`, `libopenal.so`, `libjpeg.so`,
  `libfreetype.so`, `libpng16.so`, `libogg.so`, `libvorbis.so`, `libvorbisfile.so`.
- Launcher/getting-started: added **About & licences** screen with COR credits, data licence, GPL source
  offer, third-party notices and privacy summary; system-bar insets handled for Android 15+ edge-to-edge.
- Launcher help text updated; Log share subject fixed ("Alien Arena").
- Build 6 over build 5: touch functions exported for the new package (build 5 lacked them: **never upload it**), light hit effect by
  default, settings saved in the background, Back = Esc on Android 16, gl4es patch 11, source offer names the installed build.
- Release-signed AAB with upload key; Play App Signing will re-sign distribution APKs.

## 3. Build and verify (from `projects/alien-arena/`)

```bash
# 1. (re)build all 16 KB native libraries into build/android/play16k/lib
bash android/play/scripts/build_16k_libs.sh

# 2. stage hardlinked data + payload.txt + stripped 16 KB libs, and check ELF alignment
bash android/play/scripts/stage_inputs.sh

# 3. build release-signed Android App Bundle
cd android/play
ANDROID_HOME=/opt/android-sdk ANDROID_SDK_ROOT=/opt/android-sdk ./gradlew bundleRelease

# 4. copy/inspect the bundle (see release/BUILD_VERIFY.md for verification output)
```

Then run `BUNDLETOOL=bundletool.jar bash android/play/scripts/verify_bundle.sh FILE.aab 6` and `bash android/run_apk_bionic.sh FILE.aab`. By hand: verify the AAB with `bundletool validate`, `bundletool dump manifest`, and a local `build-apks` install
test on a physical ARM64 device (or internal testing track):

```bash
# bundletool (download jar separately; e.g. bundletool-all-1.18.x.jar)
java -jar bundletool.jar validate --bundle=alien-arena-build6.aab
java -jar bundletool.jar dump manifest --bundle=alien-arena-build6.aab
java -jar bundletool.jar build-apks --bundle=alien-arena-build6.aab \
  --output=alien-arena-build6.apks --ks=keystore/aa-upload.jks --ks-key-alias=aa-upload \
  --ks-pass=file:keystore.properties  # or pass passwords via env/file
adb install-multiple ... # or use `bundletool install-apks`
```

Checklist before upload:

- [x] `bundletool validate` passes (manifest, asset pack `aa_data` type `install-time`, no warnings).
- [x] AAB manifest: `package="io.github.mannymor112.alienarena"`, `versionCode="6"`,
      `versionName="7.71.3-build6"`, `minSdkVersion="29"`, `targetSdkVersion="36"`.
- [x] AAB contains base libs only under `base/lib/arm64-v8a/` and game files only under
      `aa_data/assets/data/` (base compressed 8.8 MiB, well under the 200 MB limit; pack compressed 885.7 MiB,
      under 1.5 GB; local `bundletool get-size` estimate 939.78 MB).
- [x] Every `.so` in the AAB has LOAD alignment `0x4000` (16 KB), also checked in the generated
      `base-arm64_v8a.apk`.
- [x] Base assets contain `payload.txt` with 4,904 entries; `payload.txt` id matches the pack data
      (`000a65daaf80ca4b`, 4,904 files in `aa_data`).
- [x] AAB is signed with upload key (`jarsigner -verify` / `apksigner verify --print-certs` on built APKs);
      upload-key cert SHA-256 `70:85:DC:80:64:E5:58:E7:2C:18:37:9F:74:57:20:74:E4:64:1A:D5:C9:2F:E3:91:96:B3:28:74:E2:51:2F:A4`.
- [ ] Install from the AAB (not the old sideload APK) on a physical device: first-run unpack shows
      "Ready. Tap Play.", game reaches the main menu, **Practice offline** plays on a map against bots,
      touch controls and launcher options work.
- [ ] Confirm **About & licences** opens and links are reachable.
- [x] Do not commit the AAB/APK binaries or game data to git (release assets only).

Local automated verification output is in [`BUILD_VERIFY.md`](BUILD_VERIFY.md).

## 4. Publish GPL/source and public pages before production

The GPL-2.0-or-later engine and lifted code require corresponding source availability to recipients:

- [x] Create/push public source repository `MannyMor112/alien-arena-recomp` (tracked `projects/alien-arena`
      sources + Play project + licences + README; no game data, no original `.deb` if redistribution excluded;
      the Debian source package is public anyway).
- [x] Create source archive `aa-source-build6.tar.gz` containing the tracked sources, build/IR inputs or
      regeneration instructions, `licenses/`, and this Play project; upload it to the public release
      (`recomp-games` release `games-v1`, or a dedicated `aa-play-build6` release linked from the licence page).
- [x] Update `https://mannymor112.github.io/recomp-games/alien-arena-licences.html` if the source URL changes.
- [ ] Upload the signed AAB as a backup asset to the release (optional; Play Console will host the canonical
      bundle) and record its SHA-256 below.
- [x] Push the updated public download page (privacy + licence pages, source link) to `recomp-games/main`.

## 5. Play Console upload steps (owner action — no Play credentials in this workspace)

1. Sign in to Google Play Console with the developer account that will own the app (one-time US$25
   registration if not already registered).
2. **Create app**: name **Alien Arena: Offline FPS**; default language English (US); **Game**; **Free**.
3. **Play App Signing**: accept enrollment. Upload key = `android/play/keystore/aa-upload.jks`
   (alias `aa-upload`, passwords in `android/play/keystore.properties`). Google will generate and hold the
   app signing key. Save the upload certificate fingerprint printed by Play Console.
4. **Store listing**: copy `listing/PLAY_STORE_LISTING.md` and `listing/descriptions/`; upload
   `listing/icon-512.png`, `listing/feature-graphic-1024x500.png`, and the 4 screenshots.
5. **App content**: complete privacy policy, app access, ads=No, content rating questionnaire, target
   audience 13+ (not children), data safety **No data collected / No data shared**, government/financial/
   health/news = No. See `listing/PLAY_STORE_LISTING.md` for suggested answers.
6. **Release → Testing → Internal testing**: create a release, upload `alien-arena-build6.aab`
   (release notes in `release/RELEASE_NOTES.txt`), add your own email as tester, save and roll out.
   Install via the opt-in URL on the physical Galaxy S23 (must uninstall the old debug build 4 first if
   package IDs differ; they do: new ID).
7. **Closed testing**: if required for a personal account created after 2023-11-13, add at least 12 testers,
   keep them opted in for 14 continuous days, then apply for production access.
8. **Production**: promote the tested release, review **App bundle explorer** (target API 36, 16 KB page
   size check, asset delivery pack `aa_data` install-time, download size), then submit for review.
9. **After publication**: update the public download page with the Play link (optional); keep the AAB and
   upload key backed up; tag the source repository `play-build6`.

## 6. Known limitations to disclose in release notes / testing

- Offline practice vs bots only; online multiplayer/master server not supported in this build.
- ARM64-v8a only; Android 10+; OpenGL ES 2.0 required.
- First launch copies ~1.9 GB of game data from the Play Asset Delivery pack to app-private storage; allow
  ~4 GB free space and wait for "Ready. Tap Play."
- Touch controls have had limited device testing (build 4 was device-run on the S23); gather feedback from
  testers on layout, look sensitivity and UI size.
- Performance varies by phone GPU; not benchmarked on the S23.

## 7. Artifact checksums (fill after build)

| File | Size | SHA-256 |
|---|---:|---|
| `alien-arena-build6.aab` | 939,306,331 B | `2da23676d8b8bac6d5f21823f5b6b1a07ee39619693ab5789807aa6cdd6b437a` |
| `aa-source-build6.tar.gz` | see the digest on the release page | (an archive cannot contain its own hash) |
| `aa-upload.jks` | 4,382 B | `48696117d6d366879636c19a1248d2f4a67a9f5e5bcb77c76ecb06b66c27dec7` |
