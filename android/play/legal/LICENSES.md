# Alien Arena 7.71.3 (ARM64 fan recompilation) — Credits, licences and source offer

This document lists the provenance and licences of the components in the Google Play build 5
(`io.github.mannymor112.alienarena`, versionCode 5, versionName `7.71.3-build5`).
Full licence texts are in [`licenses/`](licenses/).

## 1. Alien Arena game and data

### Engine / game code

- **ALIEN ARENA 7.71.3**, © 1997–2001 id Software, Inc. and © 2007–2008 COR Entertainment, LLC.
- Licence: **GNU General Public License, version 2 or later (GPL-2.0-or-later)**.
- Source package: Debian `alien-arena` 7.71.3+dfsg-3 (upstream `https://svn.icculus.org/alienarena`).
- Shipped binary lifted for this port: `alien-arena_7.71.3+dfsg-3_amd64.deb`,
  `/usr/lib/games/alien-arena/alienarena`, SHA-256 `7f9476eb…cbc34398`.
- Original credits: Design: John Diamond with input from the community. Programming: John Diamond,
  Victor Luchits, Shane Bayer, Jan Rafaj, Tony Jackson, Kyle Hunter. Models and skins: John Diamond,
  Alex Perez, Shawn Keeth. Maps and textures: John Diamond. Sounds: John Diamond, Sound Rangers.
  Music: John Diamond, WhiteLipper, Wooden Productions and SoundRangers. Linux port: Shane Bayer.
  FreeBSD port: "Ale". Gentoo portage: Paul Bredbury. Debian packaging: Andres Mejia and Michael Gilbert.
  Community contributions from QuakeSrc.org include MrG, Psychospaz, Jalisko, Heffo, Chayfo, Dukey,
  Jitspoe, Knightmare and Carbon14.

### Game data (`alien-arena-data`)

- **Game data** (models, maps, textures, sounds, music, etc.) © 2007–2008 **COR Entertainment, LLC**.
- Source package: Debian non-free `alien-arena-data` 7.71.3+ds-1 (all 4,904 files, including the linked
  GNU FreeFont and Aenigma font files).
- Licence (`alien-arena-data`) from the Debian copyright file, verbatim:

  > It is only permissible to distribute the game data (models, maps, textures, sound, etc) as a whole,
  > and with the intention of being used with Alien Arena. It is not permissible to distribute individual
  > portions or items of the game data without express consent from COR Entertainment.

- The app distributes the complete data set as a whole, for use with Alien Arena. No individual portion is
  sold separately.
- Note: part of the data is stored in the `aa_data` install-time Play Asset Delivery module; together with
  the app it is the same complete `alien-arena-data` set.

### Fonts bundled with the data

- **GNU FreeFont** (`fonts-freefont-ttf` 20120503-10), © 2002–2012 GNU FreeFont contributors:
  **GPL-3.0-or-later with Special Font Exception**. Full text in `licenses/GPL-3.0.txt` and the Debian
  copyright file.
- **Aenigma fonts** (`fonts-aenigma` 0.0.20080511+dfsg-4), © 1995–2008 Brian Kent:
  redistribution and modification permitted with attribution ("madduck special license" in the Debian
  copyright file).

### Fan recompilation disclaimer

This is an **unofficial fan recompilation** of the shipped x86-64 Linux binary. It is not affiliated with,
sponsored by or endorsed by COR Entertainment, LLC. ALIEN ARENA and its original content are copyright
COR Entertainment, LLC. All trademarks and trade names belong to their respective owners.

## 2. Recompilation runtime and source offer

The recompilation runtime, lifted ARM64 code (derived from the GPL-2.0-or-later game binary), gl4es patches,
and Android/Play project are distributed under **GPL-2.0-or-later**, matching the engine.

**Corresponding source for build 5:**

- Source and build instructions: https://github.com/MannyMor112/alien-arena-recomp
- Source archive and release assets: https://github.com/MannyMor112/recomp-games/releases/tag/games-v1
- The recompilation pipeline: https://mannymor112.github.io/arm64-game-port/

The corresponding source includes the runtime C sources, lifted LLVM IR, generated glue, build scripts,
gl4es 1.1.6 and its patches, the Android Play project (Java, Gradle, asset-pack layout), the licence files,
and the scripts/build instructions needed to reproduce the libraries from the original Debian packages.
The original upstream Alien Arena source is available from Debian (`alien-arena` source package) and
`https://svn.icculus.org/alienarena`.

## 3. Third-party libraries in the app

| Component | Version | Licence | Copyright / notice |
|---|---|---|---|
| SDL2 | 2.30.9 | zlib | © 1997–2024 Sam Lantinga and contributors (`licenses/SDL2-zlib.txt`) |
| SDL2 Java Android classes | 2.30.9 | zlib | vendored from SDL2, HIDDeviceManager patched for no-hidapi libSDL2 (`licenses/SDL2-zlib.txt`) |
| OpenAL Soft | 1.23.1 | LGPL-2.0-or-later | © 1996–2023 OpenAL Soft contributors (`licenses/OpenAL-Soft-LGPL-2.0.txt`); dynamically linked as `libopenal.so`; source at https://github.com/kcat/openal-soft/tree/1.23.1 |
| gl4es | 1.1.6 | MIT | © 2016–2018 Sebastien Chevalier; © 2013–2016 Ryan Hileman (`licenses/gl4es-MIT.txt`); source and 10 local patches in the source archive |
| FreeType | 2.13.3 | FTL / GPL-2.0-or-later | © 1996–2024 The FreeType Project (`licenses/FreeType-LICENSE.txt`) |
| libpng | 1.6.43 | libpng licence (PNG Reference Library) | © 1995–2024 PNG Reference Library contributors (`licenses/libpng-LICENSE.txt`); not linked into the current `libfreetype.so` if PNG support is disabled, notice retained |
| libjpeg-turbo | 2.1.5 | IJG / BSD-3-Clause / zlib | © 1991–2020 Thomas G. Lane, Guido Vollbeding, Darrell Commander and contributors (`licenses/libjpeg-turbo-LICENSE.md`) |
| libogg | 1.3.5 | BSD-3-Clause | © 2002 Xiph.Org Foundation (`licenses/libogg-COPYING.txt`) |
| libvorbis | 1.3.7 | BSD-3-Clause | © 2002–2024 Xiph.Org Foundation (`licenses/libvorbis-COPYING.txt`) |
| libc++ (`libc++_shared.so`) | LLVM/NDK r27c | Apache-2.0 with LLVM exception | © 2003–2024 LLVM Project; see `licenses/Android-NDK-NOTICE.txt` |
| zlib | 1.2.x (platform) | zlib | © 1995–2024 Jean-loup Gailly and Mark Adler; provided by Android system `libz.so` |
| Android NDK / compiler-rt / LLD | r27c | Apache-2.0 with LLVM exception / MIT | see `licenses/Android-NDK-NOTICE.txt` |

`libopenal.so` is dynamically linked against `libc++_shared.so`; the LGPL-2.0-or-later requires that users can
replace the library with a compatible modified version. Dynamic linking and the relinkable shared-object form
are used; the source archive includes the build scripts and the exact OpenAL Soft version/options.

## 4. Build notes

- The shipped Debian binary is the input to the recompiler; Alien Arena's C source was not compiled into
  the app. Debian `-dbgsym` symbols and names are used only for human debugging.
- All native libraries in the Play bundle are arm64-v8a and have 16 KB-aligned ELF LOAD segments
  (`p_align = 0x4000`) for Android 15+ 16 KB page-size devices.
