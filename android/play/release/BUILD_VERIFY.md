# Build 5 bundle verification — Alien Arena 7.71.3 (Play)

Status labels: **built** = artifact exists; **verified** = automated checks passed. This file records local
verification only. The Play build has **not** been uploaded or device-run at the time of writing.

- Date: 22 December 2026
- Artifact: `build/android/play/alien-arena-build5.aab`
- Size: `939,299,526` bytes (`895.8 MiB`)
- SHA-256: `44b3d721f2bbb36bcf198f117603790e663383d05a0d800fa9d3b417c7698ffc`

## Gates run

| Check | Result | Label |
|---|---|---|
| `bundletool validate --bundle=alien-arena-build5.aab` | exit 0; no errors/warnings | verified |
| AAB manifest package/version/SDK | `io.github.mannymor112.alienarena`, versionCode `5`, versionName `7.71.3-build5`, minSdk `29`, targetSdk `36` | verified |
| Asset pack `aa_data` | type `asset-pack`, delivery `install-time`, `split="aa_data"`, fusing included | verified |
| Base module contents | `payload.txt`, dex, 11 arm64-v8a `.so` libs, resources; compressed `8.8 MiB` (uncompressed `19.8 MiB`) | verified |
| Asset pack contents | 4,904 files under `aa_data/assets/data/`, complete `alien-arena-data` + linked fonts; compressed `885.7 MiB` (uncompressed `1872.0 MiB`) | verified |
| Payload manifest | `base/assets/payload.txt`: payload id `000a65daaf80ca4b`, 4,904 entries; matches asset-pack file count | verified |
| Native library alignment | all 11 `.so` files in `base/lib/arm64-v8a/` are `EM_AARCH64` with `PT_LOAD p_align = 0x4000` (16 KB), checked both in the AAB and in the generated `base-arm64_v8a.apk` | verified |
| BundleConfig optimization | `uncompressNativeLibraries.enabled = true`, `alignment = PAGE_ALIGNMENT_16K` | verified |
| Release signature | upload key `CN=MannyMor112, OU=Alien Arena Play Upload, O=MannyMor112, C=US`; certificate SHA-256 `70:85:DC:80:64:E5:58:E7:2C:18:37:9F:74:57:20:74:E4:64:1A:D5:C9:2F:E3:91:96:B3:28:74:E2:51:2F:A4` | verified |
| APK set generation | `bundletool build-apks` produced `base-master.apk`, `base-arm64_v8a.apk`, `aa_data-master.apk`; all three verify with `apksigner` against the same upload certificate | built / verified |
| Download-size estimate | `bundletool get-size total` -> `MIN,MAX = 939.78 MB,939.78 MB` (Play Console performs its own upload calculation) | verified (local estimate) |
| Install / gameplay on device | not run on build 5 (build 4 was device-run on the S23) | pending |

## Commands

```bash
# from projects/alien-arena/
bash android/play/scripts/build_16k_libs.sh
bash android/play/scripts/stage_inputs.sh

cd android/play
ANDROID_HOME=/opt/android-sdk ANDROID_SDK_ROOT=/opt/android-sdk ./gradlew :app:bundleRelease --no-daemon
cp app/build/outputs/bundle/release/app-release.aab ../../../build/android/play/alien-arena-build5.aab
```

Verification commands (bundletool 1.18.2 jar was downloaded locally as `bundletool.jar`):

```bash
java -jar bundletool.jar validate --bundle=alien-arena-build5.aab
java -jar bundletool.jar dump manifest --bundle=alien-arena-build5.aab
java -jar bundletool.jar dump manifest --bundle=alien-arena-build5.aab --module=aa_data
java -jar bundletool.jar dump config --bundle=alien-arena-build5.aab
java -jar bundletool.jar build-apks --bundle=alien-arena-build5.aab --output=alien-arena-build5.apks \
  --ks=keystore/aa-upload.jks --ks-key-alias=aa-upload \
  --ks-pass=pass:<storePassword> --key-pass=pass:<keyPassword>
java -jar bundletool.jar get-size total --apks=alien-arena-build5.apks --human-readable-sizes
```

The 11 libraries in the AAB and in the generated `base-arm64_v8a.apk` were extracted and checked with
`pyelftools` (`PT_LOAD p_align` and `e_machine`):

```
libSDL2.so             align=[16384] EM_AARCH64 OK
libalienarena.so       align=[16384] EM_AARCH64 OK
libc++_shared.so       align=[16384] EM_AARCH64 OK
libfreetype.so         align=[16384] EM_AARCH64 OK
libgl4es.so            align=[16384] EM_AARCH64 OK
libjpeg.so             align=[16384] EM_AARCH64 OK
libogg.so              align=[16384] EM_AARCH64 OK
libopenal.so           align=[16384] EM_AARCH64 OK
libpng16.so            align=[16384] EM_AARCH64 OK
libvorbis.so           align=[16384] EM_AARCH64 OK
libvorbisfile.so       align=[16384] EM_AARCH64 OK
```

## Notes / remaining device checks

- `bundletool` stores `aa_data` assets uncompressed inside the locally generated `aa_data-master.apk`, so the
  `.apks` archive is ~1.9 GB on disk; the bundle itself and Play's compressed download calculation remain under
  the 1.5 GB individual asset-pack limit (AAB compressed `aa_data` = 885.7 MiB; local download estimate
  939.78 MB total).
- Gradle's `stripReleaseDebugSymbols` printed "Unable to strip ... packaging them as they are" because the staged
  libraries were already stripped by `scripts/stage_inputs.sh` (and NDK strip could not process the pre-stripped
  inputs); this is harmless, and sizes match the staged stripped libraries.
- Still to verify on the owner's S23 from a Play internal-testing install: first-run unpack from Play Asset
  Delivery (`getAssets().open("data/...")`), "Ready. Tap Play.", main menu, Practice offline, touch controls,
  and the About & licences screen.
