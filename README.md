# Alien Arena 7.71.3 — ARM64 Android fan recompilation

Unofficial recompilation of the shipped x86-64 Linux binary of **Alien Arena 7.71.3** to ARM64, with a small
compatibility runtime and **gl4es** (desktop OpenGL → GLES2). The shipped game binary is the input to the
recompiler — Alien Arena's C source is not compiled into the app (it is used only as reference and as the
optional desktop x86 reference).

- Public download page: <https://mannymor112.github.io/recomp-games/>
- Play-ready project: [`android/play/`](android/play/) (Google Play build 5, `io.github.mannymor112.alienarena`)
- Privacy policy: <https://mannymor112.github.io/recomp-games/alien-arena-privacy.html>
- Credits, licences and GPL source offer: <https://mannymor112.github.io/recomp-games/alien-arena-licences.html>
- **Corresponding source archive for build 5:** `aa-source-build5.tar.gz` on
  <https://github.com/MannyMor112/recomp-games/releases/tag/games-v1>

## Licence

- Alien Arena engine: © 1997–2001 id Software, Inc., © 2007–2008 COR Entertainment, LLC —
  **GPL-2.0-or-later** (see `COPYING` / `android/play/legal/licenses/GPL-2.0.txt`).
- Alien Arena game data (`alien-arena-data`): © 2007–2008 COR Entertainment, LLC; redistributed as a whole for
  use with Alien Arena under the Debian `alien-arena-data` licence. It is not part of this source repository;
  the Play build puts all 4,904 files (including the linked GNU FreeFont and Aenigma fonts) into the
  install-time asset pack `aa_data`.
- Recompilation runtime and Android/Play project: **GPL-2.0-or-later**.
- Third-party libraries and full notices: [`android/play/legal/LICENSES.md`](android/play/legal/LICENSES.md).

This is an unofficial fan recompilation, not affiliated with, sponsored by or endorsed by COR Entertainment, LLC.

## Repository layout

| Path | Content |
|---|---|
| `src/` | C runtime (loader, import resolver, X11/GLX on SDL2, OpenAL/GL shims, setjmp/longjmp via interpreter, Android entry) + generated glue (`src/gen/`) |
| `scripts/` | Stage-A analysis helpers, lifting chain (`lift_chunks.py` + pass scripts), gl4es patch scripts, duplicate/estack checkers |
| `android/` | NDK build scripts (`ndk_env.sh`, `build_android.sh`), legacy build-4 APK project (`aa_apk/`), and the Play project `play/` |
| `android/play/` | Gradle project: `app/` base module + `aa_data/` install-time Play Asset Delivery pack, Java sources, legal notices, listing graphics, release checklist |
| `analysis/aa/` | Stage-A facts about the binary (functions, jump tables, callbacks, code pointers, GL/X11/OpenAL census) |
| `oracle/` | Small x86 reference transcripts used for host parity checks |
| `PROJECT_STATE.md`, `DEVLOG.md`, `RETRO.md` | Decisions, gates, evidence log and lessons |

The complete `alien-arena-data` set (~1.9 GB), the Debian `.deb` inputs, build outputs, the lifted IR and
native libraries are not committed here. The release archive contains the lifted LLVM IR (`final.ll`), the
image blobs and the third-party/Debian source tarballs needed to rebuild without network ambiguity.

## Rebuilding the Android/Play build

Requirements: Linux x86-64 or ARM64 host with LLVM/clang 14 (or NDK r27c for only the Android stage), JDK 17+,
Android SDK platform 36 + build-tools 36.0.0, NDK r27c (`ANDROID_NDK_HOME`), CMake ≥ 3.22, and
`projects/alien-arena/originals` populated with the Debian packages:

```
alien-arena_7.71.3+dfsg-3_amd64.deb      (/usr/lib/games/alien-arena/alienarena binary input)
alien-arena-data_7.71.3+ds-1_all.deb     (/usr/share/games/alien-arena data tree)
fonts-freefont-ttf_20120503-10_all.deb   (linked fonts)
fonts-aenigma_0.0.20080511+dfsg-4_all.deb
```

Lift and link the ARM64 image (if starting from source, see `scripts/` and `PROJECT_STATE.md`):

```bash
bash scripts/build_gl4es.sh android          # gl4es 1.1.6 + 10 local patches
```

Build the 16 KB page-size-compatible native libraries and the Play bundle (from this directory):

```bash
# 1. Build/relink all 11 arm64-v8a libs into build/android/play16k/lib (ELF LOAD p_align = 0x4000)
bash android/play/scripts/build_16k_libs.sh
# 2. Stage the hardlinked game data, payload manifest and stripped libs; verifies 16 KB alignment
bash android/play/scripts/stage_inputs.sh
# 3. Build the release-signed AAB
cd android/play
cp keystore.properties.example keystore.properties   # or create keystore/aa-upload.jks first
ANDROID_HOME=/opt/android-sdk ./gradlew :app:bundleRelease
# -> app/build/outputs/bundle/release/app-release.aab
```

Build facts and verification commands are in
[`android/play/release/PLAY_CHECKLIST.md`](android/play/release/PLAY_CHECKLIST.md). The upload key is not
committed; keep a backed-up copy outside git.

## Host tests (optional)

The ARM64 Linux host runtime and x86 reference were used to check parity (see `RETRO.md` and `DEVLOG.md`):
image lift (`scripts/lift_chunks.py`), link (`scripts/build_aa.sh`), and host runs (`scripts/run_client_host.sh`,
`scripts/run_client_x86ref.sh`). These are not required to build the Play bundle.
