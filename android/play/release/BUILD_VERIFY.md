# Build 7 bundle verification - Alien Arena 7.71.3 (Play)

**built**, gates below pass; **executed** under emulated Android 14 bionic. Not uploaded, not device-run. Build 6
(app ID `io.github.mannymor112.alienarena`) is device-run on the S23; build 7 changes only the app ID and version.

- Date: 23 December 2026. File: `build/android/play/alien-arena-build7.aab`, 939,306,291 bytes
- SHA-256: `3580de5e50feb6267dc1b0ff58541f8e8f26c237fa38a9790e7d939f7e484200`

| Check (`android/play/scripts/verify_bundle.sh FILE.aab 7`) | Result |
|---|---|
| `bundletool validate` (1.18.2) | PASS |
| Manifest | `alien.arena`, versionCode 7, `7.71.3-build7`, min 29, target 36, not debuggable |
| Upload-key signature | PASS, certificate SHA-256 `70:85:DC:80:64:E5:58:E7:2C:18:37:9F:74:57:20:74:E4:64:1A:D5:C9:2F:E3:91:96:B3:28:74:E2:51:2F:A4` |
| Native libraries in the bundle | 11, AArch64, all LOAD segments 0x4000 |
| JNI exports for the app's Java, read from the bundle | PASS |
| Game data vs `payload.txt` | 4,904 of 4,904 files, sizes equal |
| Compressed size | base 9.2 MB (limit 200), `aa_data` 928.8 MB (limit 1,500) |
| G7: `android/run_apk_bionic.sh FILE.aab` | 2/2, output identical to x86 (dedicated server; no video) |

## Build 5 must not be uploaded
`alien-arena-build5.aab` passed validate, signature, alignment and data checks, but its library exports the touch functions only for the
old package `org.recomp.aa`. The same script reports: `missing=['AAActivity.nativeInput', 'AAActivity.nativeGrabbed']`. The first touch
in the game would throw `UnsatisfiedLinkError`.

## Still to check on a phone
First-run unpack, menu, practice match, touch, Back = Esc, light hit effect, settings kept after swiping the app away, About screen.
