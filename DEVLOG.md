# DEVLOG: Alien Arena 7.71.3 (x86-64 Linux -> ARM64 Linux -> Android Galaxy S23)

Run 5 of the skill (v0.7). First game that talks to **X11/GLX directly** (no SDL) and uses **desktop OpenGL 1.x/2.x**
(GLSL 1.20 with fixed-function built-ins): the skill's "avoid / unproven" column in references/11 s1 and s4.

## 2026-12-10 00:40 UTC - Target acquisition (Debian bookworm, contrib + non-free data)
- Label: executed (host inspection)
- Evidence: `alien-arena_7.71.3+dfsg-3_amd64.deb` (863,156 B, SHA-256 `17cf3b0c5e008fcca690834a1398f6759f43f1c68dcd6aa534179d62e9dd25c8`);
  `alien-arena-data_7.71.3+ds-1_all.deb` (766,655,844 B, SHA-256 `a3fdaf2b0b9e969149642300f0781f7cfdd3ed33f49be38afe58e89531a21b70`, 1.9 GB unpacked);
  binary `usr/lib/games/alien-arena/alienarena` (2,077,840 B, SHA-256 `7f9476eb009ace067e91dbe9add57a3bb0bb587099e2cc8c2e89cf64cbc34398`):
  ET_DYN PIE, stripped, entry 0x157e0, `.text` 0x14ea0..0x18fa2f, `.plt` 16 B + `.plt.got` 8 B, no TLS, BSS 197 MB (span 0xbe18e00).
  NEEDED: libX11, libXxf86vm, libcurl-gnutls, libvorbisfile, libfreetype, libz, libstdc++, libjpeg62, libm, libgcc_s, libc.
  No SDL. libGL.so.1 and libopenal.so.1 are **dlopened** (Quake 2 `qgl`/`qal` design: dlsym of ~400 GL + 93 AL names).
  dbgsym: not published for this package (404). Upstream source (`alien-arena_7.71.3+dfsg.orig.tar.xz`) fetched to `build/upstream/` for reading only.
- Next: Stage A.

## 2026-12-10 00:43 UTC - Stage A
- Label: built (static analysis)
- Command: `python3 -u scripts/stage_a_wz.py aa` (copied from WZ; `scripts/aaconf.py` replaces `wzconf.py`)
- Evidence: 338,274 insns (est. 107 MB IR), 4,039 FDEs, 44 PIC jump tables (all `cmp` bounded, all targets OK),
  0 `lock`, 0 `pause`, 41 x87, 0 AVX, 124 mid-function jumps (0 > 2 MiB), LSDA: 151 FDEs, 0 catch sites (88 cleanup-only),
  `_setjmp` called from 2 functions (0x69de0, 0x6a150: Quake `Com_Error` abort frames).
- Decision: one image only. C++ use is ODE physics (`new`/`delete`, typeinfo vtables, no catch, no `__dynamic_cast`):
  rule 11 (lift libstdc++) not needed; native libstdc++ / libc++ provides `_Znwm` etc.

## 2026-12-10 00:45 UTC - Chunked lift (2 chunks, -O1)
- Label: built
- Command: `python3 scripts/plan_chunks.py 800000 && python3 scripts/lift_chunks.py prep && lift_chunks.py run {0,1} --opt -O1` (in parallel)
- Evidence: 2 chunks (719,892 / 799,894 code bytes), `failed chunks: []` each, ~10 min wall. Objects 22.7 MB + 19.7 MB.
- Mistake (T-class, process): `gen_plt_targets.py` was not run before the lift, so the per-chunk estack audit did not
  know `__stack_chk_fail` (noreturn) and reported 507+387 FAILs. Re-run after generating `plt-targets.tsv` with the
  noreturn fixpoint: c00 OK 2154 / NORETURN 99 / FAIL 3, c01 OK 1763 / NORETURN 1 / FAIL 0. The 3 remaining sit on
  jump-table dispatch loops (0x54d40, 0x7f660) and one bare `ret` (0x28290): analyzer limitation, not yet seen at run time.

## 2026-12-10 00:55 UTC - x86 reference: dedicated server under qemu-x86_64
- Label: executed (qemu-x86_64)
- Evidence: the binary `freopen`s stdout/stderr to /dev/null when they are not a TTY (`sys_unix.c` main), and the
  `logfile` cvar did not produce a file within the run -> run under `script -qfec` (pty). Needs `$HOME/.local/share`
  to exist (mkdir is not recursive: "Home data directory error"). Reuses WZ's bookworm x86 root (all libs present).
  `+set dedicated 1 +map dm-dynamo`: init, `InitGame`, server init, ACE bot node table -> `oracle/reference/g4_ded_dynamo.x86.tty`.

## 2026-12-10 00:58 UTC - setjmp/longjmp for lifted code (new capability)
- Label: built
- Symptom: WZ's runtime stubs `_setjmp` (returns 0) and makes `__longjmp_chk` fatal. Quake's `Com_Error(ERR_DROP)`
  (disconnect, missing map, bad demo) longjmps to `Qcommon_Frame`'s abort frame: fatal would end the game on any drop.
- Fix: reuse the C++ exception path (03 s5). `pass_eh.py` also wraps the functions listed in `analysis/aa/sjlj-funcs.txt`
  (the 2 `_setjmp` callers) with `__wz_eh_tramp` (native `setjmp` frame). `__x86raw__setjmp` stores rbx/rbp/r12-r15,
  rsp after the call, the return pc and the native frame into the x86 `jmp_buf`; `__x86raw___longjmp_chk` restores
  them, sets rax = val and `longjmp`s to the frame, which continues the function in the interpreter from the return pc
  until it returns (`__x86_interp_eh`). `pass_eh: wrapped 2` (c00). Not yet exercised at run time.

## 2026-12-10 01:00 UTC - Runtime seam: Xlib/GLX on SDL2, gl4es, virtual libGL/libopenal
- Label: built
- New: `src/aa_x11.c` (49 Xlib/XF86VidMode overrides + 11 glX functions on SDL2; real LP64 Xlib struct layouts from
  vendored headers `src/x11inc/`), `src/gl_thunks.c` (dlopen("libGL.so.1") / dlopen("libopenal.so.1") -> virtual
  handles; dlsym -> THUNK window slots backed by gl4es / native OpenAL; Khronos registry for ABI class), `src/aa_shims.c`
  (libjpeg source-manager trampolines: native libjpeg calls the game's x86 `crjpg_*` callbacks; `jpeg_resync_to_restart`
  arrives as an IMPV address and is mapped back to the native function; curl offline; glibc `sysconf` numbering).
- gl4es 1.1.6 (`build/third_party`, SHA-256 `dca1d897...`) built as `libgl4es.so` with `NOX11 EGL_NO_X11 NO_GBM
  DEFAULT_ES=2 NO_INIT_CONSTRUCTOR`, initialised in `glXCreateContext` after SDL creates a GLES2 context
  (`scripts/build_gl4es.sh host|android`; 1,244 exported entry points).
- G3D-1: 394/396 GL names in the binary are Khronos commands; the 2 others (`glMTexCoord2fARB/3fARB`) are the game's
  own qgl pointer names. 12 new SSE intrinsics (`cmpleps cmpltps cmpltsd cmpnltsd psubusb rcpps rsqrtss movlpd movhpd
  movq xmm,xmm movsd xmm,xmm ldmxcsr`): 154 canonical forms, 0 gaps. Known differences: `rcpps`/`rsqrtss` exact
  (x86: 12-bit approximations); `ldmxcsr` (crtfastmath FTZ/DAZ) ignored.
- Checked the consumer first (rule 17, `gl_glx.c`): input uses warp-to-centre with a `static last_mouse_x` updated only by
  MotionNotify, so `XWarpPointer` must queue a MotionNotify at the target like a real server; XGrabPointer = in game,
  XUngrabPointer = menus (exported as `aa_grabbed` for the touch layer).

## 2026-12-10 01:05 UTC - G1 link, G2 reach main, G4 dedicated-server log
- Label: linked / functionally tested (native ARM64 Linux)
- Command: `bash scripts/build_aa.sh` -> `build/run/alienarena-arm64` (12.3 MB); `check_dup_defs`: 5,178 strong globals, 0 duplicates; no TEXTREL.
- Bug (NEW, R-class): SIGSEGV at 0x69691bf before main. `LD_DEBUG=libs`: the loader resolves native DATA imports
  (C++ typeinfo vtables) in `preinit_array`; they were not in the global scope, so `cd_dlsym` dlopened libstdc++ (and
  freetype, jpeg, ...) from preinit, before library initialisers ran, and libstdc++'s init crashed.
  Fix: link libstdc++ as NEEDED (`--no-as-needed -lstdc++`) so the vtables resolve via RTLD_DEFAULT.
- G4: `+set dedicated 1 +map dm-dynamo` under a pty: 20/20 lines identical to x86 after path normalisation except
  `using zlib version 1.2.11` (host native zlib) vs `1.2.13` (Debian). Evidence `oracle/g4_ded_dynamo.arm64.tty`.
- Next: client on llvmpipe (SDL offscreen + EGL + gl4es), frames; then Android.

## 2026-12-10 01:10 UTC - Client on host: Mesa llvmpipe GLES2 + gl4es (SDL offscreen)
- Label: executed / functionally tested (native ARM64 Linux)
- Command: `scripts/run_client_host.sh OUT FRAMES EVERY [game args]` (frames via `RECOMP_GL_DUMP_DIR`, `scripts/ppm2png.py`)
- Bugs found and fixed, in order:
  1. (NEW, R-class) my `dlerror` shim always returned a string; the game's `get_dlsym` treats non-NULL dlerror as
     failure -> all 93 OpenAL symbols "failed". dlerror is now NULL unless the last dl* call failed, then cleared.
  2. (NEW, A-class) gl4es probes the hardware with its own EGL context and releases it; SDL still thinks our context is
     current and skips `MakeCurrent` -> every GL call afterwards had no context (garbage shader logs, crash in gl4es).
     Fix: `SDL_GL_MakeCurrent(win, NULL)` + re-bind after `initialize_gl4es()`.
  3. (NEW, shader class) GLSL 1.20 -> ES 1.00 gaps that gl4es does not convert, fixed by exact rewrites of the binary's
     shader text in a `glShaderSourceARB` wrapper (`src/gl_thunks.c`, counts logged with `RECOMP_SHADER_TRACE`):
     `uniform mat3x4 bonemats[70]` (no non-square matrices in ES) -> `vec4 bonemats[210]` + explicit row-vector products,
     with `glUniformMatrix3x4fv` -> `glUniform4fv(count*3)`; `sampler2DShadow`/`shadow2DProj` -> the game's own
     `AMD_GPU` path (sampler2D + manual compare); 12 implicit int->float sites (`time * 2`, `* 7`, `useShell == 0`,
     `/LIQUID`, `lim`...); `ftransform ()` (space) not recognised by gl4es; the lighting library's `varying vec3 EyeDir`
     in post-process / fragment-only programs. Result: 0 compile / 0 link errors over all ~140 programs.
  4. gl4es 1.1.6 bugs, patched in `scripts/build_gl4es.sh` + `scripts/gl4es_patch4.py` (documented there):
     p1 `fpe_FragmentShader` wrote to an unallocated buffer when a vertex-only program was linked first (NULL strcpy);
     p2 the generated fragment stage reads `Color/SecColor/FogSrc` but custom vertex shaders output `_gl4es_FrontColor/...`
     -> link error on strict GLES ("no matching output"); mapped to `gl_Color/gl_SecondaryColor/gl_FogFragCoord` so
     gl4es' own converter renames and declares them once (first try declared them myself -> duplicate declaration);
     p3 link-time default fog mode LINEAR (the game only uses linear fog);
     p4 vertex-only programs get a fragment stage generated from the DRAW-TIME fixed-function state (texture env, fog,
     alpha test), cached per state, vertex shader re-converted with the needed texcoords (`need_notexarray`).
  5. Offline curl stub returned HTTP status 0 = "still downloading": map load hung on `maps/dm-deathray.lightmap`.
     Now 404 -> the game falls back exactly like an offline desktop.
- The long one (grey/white patches in game, ~1.5 h): pixels were exactly the fog colour (RGB 102 = 0.4). Wrong theories
  logged: JPEG decode (traced: fine), fog parameters (glGetFloatv: 0.4/50/3500 arrive intact), FPE fog formula, uniform
  upload. Decisive steps: (a) the LIFTED binary with Mesa **desktop** GL instead of gl4es (`RECOMP_DESKTOP_GL=1`)
  rendered correctly -> CPU side fine, translation at fault; (b) a draw probe (`RECOMP_GL_DRAWPROBE`: read the frame
  after every draw, log draws that add fog-colour pixels with their x86 call site, program and FBO) -> program 58 at x86
  0x8a379 = a vertex-only mesh program whose gl4es fragment stage was generated at link time with `texturing=0` and
  fog: map models drawn untextured and fully fogged. Fixed by gl4es p4. Random spawn points made early A/B screenshots
  misleading (`RECOMP_FAKE_TIME` alone does not make spawns repeat).
- Evidence: in-game frames of dm-deathray at 320x240 with 0 fog-colour pixels in the final image (2 spawns), menu + HUD +
  weapon model + world; ~5.7 fps at 640x480 on llvmpipe (software).

## 2026-12-10 01:40 UTC - x86 desktop-GL reference harness (G3D-3)
- Label: executed (qemu-x86_64)
- New: `src/x86ref/aa_x86ref.c` = the same `aa_x11.c` compiled for x86-64 (`-DAA_X86REF`) as `LD_PRELOAD` (Xlib) and
  `+set gl_driver` (glX*; GL from x86 Mesa via NEEDED), `scripts/run_client_x86ref.sh`. The SHIPPED binary renders with
  `llvmpipe (LLVM 15.0.6) 4.5 Compatibility Profile Mesa 22.3.6` at ~0.1-1.7 fps.
- Evidence: menu and dm-deathray in-game frames (frame 420): dark scene, subtle fog, no patches; also reports
  glGetError 0x502 (so that error is the game's own, not introduced). Not a pixel comparison: spawns are random and the
  x86 run picks a higher graphics preset (its /proc/cpuinfo parse succeeds; ours prints "Reading /proc/cpuinfo failed"
  and auto-selects PERFORMANCE - reasonable for a phone).

## 2026-12-10 02:00 UTC - Android: libs, .so, APK, G7 (emulated Android 14 bionic)
- Label: built / executed (emulated bionic, linker64 native)
- Libraries: reused run 4's bionic SDL2 2.30.9 (JNI-complete), openal-soft 1.23.1 (OpenSL), vorbis, ogg, freetype,
  png16, libc++_shared; built libjpeg-turbo 2.1.5 (Debian's version, jpeg62 ABI, cmake under qemu) and gl4es.
- `android/build_android.sh` -> `libalienarena.so` (14.5 MB, image embedded, exports SDL_main + 2 JNI calls, closure
  222/0). App `org.recomp.aa`: LauncherActivity (unpacks 4,904 data files / 1,871 MB on first run, resumable),
  AAActivity (`:game` process, SDLActivity, env, ART window probe, display mode, surface scale), TouchLayer (FPS
  controls), LogActivity. APK 942 MB (data deflated except jpg/ogg/png/tga), check_jni 54 natives present.
- G7 found 3 Android-only defects before the phone did:
  1. (NEW, R-class) glibc `__fread_chk(ptr, ptrlen, size, n, FILE*)` vs bionic `__fread_chk(buf, size, count, FILE*,
     buf_size)`: same name, different argument order; the import resolved to bionic's and `n` became the FILE* -> SIGSEGV
     in fread. Shim added; all other `_chk` imports checked (same order).
  2. `__fdelt_chk` (glibc FD_SET fortify) and `std::__throw_length_error` (libstdc++ mangling) absent in bionic/libc++:
     shims. Found by a static import-vs-provider diff (`comm` of impv.tsv against bionic + APK libs + overrides).
  3. My rig's data subset lacked `data1/pics/colormap.pcx`, the file the game uses to accept the CWD as its data dir.
- Result: `android/run_apk_bionic.sh` from the APK: g4_ded PASS (13 lines identical to x86), g4_sjlj PASS (14 lines:
  "Cannot find maps/nosuchmap.bsp" -> longjmp -> dm-dynamo loads) = setjmp/longjmp functionally tested on bionic too.

## 2026-12-10 02:36 UTC - Sound (host), diagnostics for device build 1
- Label: functionally tested (native ARM64 Linux)
- openal-soft wave writer: menu music 9.1 s, 9 s above -50 dBFS, peak -31.2 dBFS (`wav_level.py` PASS); console shows
  "OpenAL Soft 1.1 ALSOFT 1.23.1".
- `isatty(1|2)` reports a terminal when RECOMP_LOG_FILE is set (the game otherwise freopens stdout to /dev/null, which
  would leave the device log without the game console). gl4es built with stdio logging (not logcat) for the same
  reason. The log now records the native GLES renderer and `GL_MAX_VERTEX_UNIFORM_VECTORS` (risk: the skinning shader
  needs ~250 active vec4s; Adreno may expose 256).
- Next: owner installs build 1 on the S23.

## 2026-12-10 02:50 UTC - Delivery of device build 1 + host input-path test
- Label: built (delivery) / functionally tested (host input path)
- `deliver_private_release.sh MannyMor112/PortingExperiment aa-apk-build1 build/android/aa-debug.apk
  alien-arena-recomp-build1.apk` -> https://github.com/MannyMor112/PortingExperiment/releases/tag/aa-apk-build1,
  sha256 61ee5622a860a94e00008f8aac96379a1aaf94fb515b85bf78077c58e85bd87b (downloaded back: identical).
- Input path below the touch layer (`RECOMP_INPUT_SCRIPT`, X events as the Android TouchLayer injects them): absolute
  pointer + left click on PRACTICE OFFLINE -> submenu; click Very Easy -> dm-deathray loads, bots join, warmup
  countdown, `grab: in game (relative look)`. TouchLayer.java itself: not executed anywhere yet (device only).
- Next: owner installs build 1; report from aa.log (Log button) - first lines to check: `native GLES` (uniform limit),
  shader errors, fps lines.

## 2026-12-10 09:10 UTC - Device build 1 result (owner's S23) + build 2
- Label: device-run (owner's log, SM-S911B, Android 17 / sdk 37, Adreno 740)
- Device-run OK up to the crash: ART window [B, B+0x500000000) free; loader maps the x86 image; x86 main; gl4es on
  Adreno (GLES 3.2 native, GLES2 backend), `max vertex uniform vectors 256` (skinning shader needs ~250: inside the
  limit, not yet seen drawing); TTF, ODE, ragdolls; OpenAL Soft on device; "Alien Arena Initialized"; practice
  server starts, dm-deathray loads, client connects, level name "Deathray Deluxe" printed.
- Crash: `FORTIFY: vsnprintf: size 18446744073709551615 > SSIZE_MAX` -> SIGABRT. x86 site 0x32036 =
  `__sprintf_chk(buf, 1, (size_t)-1, fmt, ...)` (objdump: `mov $-1,%rdx`). Our raw shim passed the glibc object size
  (-1 = unknown) to bionic vsnprintf, whose FORTIFY aborts above SSIZE_MAX. glibc accepts it. Class: same family as
  `__fread_chk` (glibc-vs-bionic ABI/contract, NEW sub-case: "size = -1 accepted by glibc, rejected by bionic FORTIFY").
  G7 did not catch it: neither dedicated-server case reaches this client-only call.
- Fix: `cd_x86_vsnprintf` clamps n to 1 GiB (src/x86va.c). Other `_chk` imports bind to bionic's own `_chk`
  functions with the same argument order, which compare count <= dst_len and accept -1.
- Also: `UDP_OpenSocket: socket: Operation not permitted` = manifest had no INTERNET permission (local practice uses
  the in-process loopback, so not the crash). Added INTERNET (LAN play possible; still untested).
- Cosmetic: console lines carry `ESC[0m` between words since isatty(1) = 1 (game colour codes). Left as is.
- Build 2: G7 2/2 PASS from the APK (sha256 15c23054...). Delivered `aa-apk-build2`
  (https://github.com/MannyMor112/PortingExperiment/releases/tag/aa-apk-build2), downloaded back identical.
- Next: owner installs build 2 (data already unpacked, same package -> update keeps it), Play, Practice Offline.

## 2026-12-10 11:45 UTC - Build 2 device result (plays) + build 3 (lens flares, phone UI, look speed)
- Label: device-run (owner, S23, build 2): practice match on dm-deathray in 3D with HUD, bots, frags/deaths, touch
  controls ("controls are great"). Owner screenshot. Three problems reported:
  1. "Lighting weird": translucent grey/white squares around lamps. 2. Look sensitivity too low. 3. Options UI tiny,
     and the in-game top bar (ESC/SCORE/CON/KBD) covered the first option rows (mouse speed slider), so it could not
     be changed.
- (1) Reproduced on the host (llvmpipe + gl4es, 1170x540): the owner's exact scene appeared in one run. Single-pixel
  draw probe (new mode `RECOMP_GL_DRAWPROBE=x,y,frame,1`): pixel inside a square changed by `glDrawArrays` from x86
  0x9451e, program 139 = the game's **lens-flare** program (vertex-only GLSL: `lensflare_vertex_program`,
  additive `GL_SRC_ALPHA, GL_ONE`). Note: `+set r_lensflare 0` did NOT remove them because the auto-selected
  graphics preset (performance.cfg: `r_lensflare 1`) runs after the command line - that A/B was invalid.
  Cause (gl4es 1.1.6, NEW gl4es bug 5): `realize_glenv` refreshes `fpe_state->texture[i].textype/texformat` from the
  bound textures only when NO GLSL program is bound; patch 4's draw-time fragment stage for vertex-only programs reads
  that state, so it inherited "texture off" from the last fixed-function draw -> untextured additive quads.
  Fix: `scripts/gl4es_patch5.py` (refresh also when the bound program is vertex-only). Host: no squares in 40 frames
  of two 360-degree turns through lit areas (functionally tested, qualitative; same spawn not reproducible, the
  game's spawn/timing is not deterministic across runs).
  Still different from desktop GL (Mesa) on the host: floors lack the shiny specular look and the scene is a little
  darker under gl4es. Open (not reported by the owner as a problem yet).
- (2) TouchLayer look factor was 1.0 view px -> 1 X pointer px (x game `sensitivity` 3). Now launcher "Look speed"
  1/1.5/2/3/4x, default 2x.
- (3) The game sizes fonts from the render height (menu h/48, HUD h/65, console h/52, centre h/45; clamp 8..48 /
  16..64) and lays out option pages in font units. Launcher "UI size": game default / large (h/27, h/40, h/32, h/30,
  default) / huge (h/20...) passed as `+set fnt_*_size` (re-applied after config.cfg by Cbuf_AddEarlyCommands(true)).
  Host at 2340x1080: options pages scale ~1.8x and still fit (Player, Input pages checked; frames t_ui2..t_ui4).
  In menus ESC/KBD/CON moved to a column on the right edge (option pages leave it empty); in game the top bar stays.
- Process defect caught: the first build 3 APK carried the OLD gl4es (build_android_libs.sh stages libgl4es.so once;
  checksum of the stripped staged lib vs the APK entry differed). `build_apk.sh` now always copies the current gl4es
  build and refuses when gl4es sources are newer than it (class T17/T18: product must contain the change).
- Build 3: G7 2/2 PASS from the APK; delivered `aa-apk-build3` (sha256 f922347b..., downloaded back identical).
  TouchLayer/launcher changes: built only (device-run pending).

## 2026-12-10 15:10 UTC - Build 3 device result + build 4 (explosion distortion black squares: gl4es bugs 6-10)
- Label: device-run (owner, build 3): "rest works well" (UI size, look speed, menu buttons, no flare squares
  reported). One glitch: a black square at the screen centre when shooting (owner screen recording frame).
- Cause search (host, llvmpipe + gl4es, `+set cheats 1`, console `give all` / `use rocket launcher` typed through
  RECOMP_INPUT_SCRIPT, fire at a wall): black squares and near-full black frames reproduced; desktop-GL A/B
  (RECOMP_DESKTOP_GL) none. Draw probe mode 2 (new: `RECOMP_GL_DRAWPROBE=x,y,-1,2` = any frame, only draws that turn
  the pixel black) -> x86 0x979ed, program = "Framebuffer Distort" (R_GLSLDistortion -> Distort_RenderQuad: blit the
  screen region into distort_FBO, then a quad sampling it with gl_TextureMatrix). Shader-substitution diag (new
  `RECOMP_SHADER_SUB="old|new"`): solid red draws, the distortion texture samples fine, the framebuffer texture is
  black. Wrong first guess recorded: gl_TextureMatrix (removing it changed nothing). Then five gl4es defects, each
  found with temporary instrumentation and fixed as a patch script (applied in order 1-6, 8, 7, 9, 10 from a fresh
  tarball by build_gl4es.sh):
  6. MAX_LEVEL 0 ignored for the GLES min filter (game texture has only level 0, default mipmapped filter) - spec fix;
     not isolated (did not change the symptom alone).
  7. glCopyTexImage2D direct path never recorded the new texture's size: blit's temp texture had nwidth/nheight 0 ->
     texcoords /0. Instrumented: `n=0x0` -> after patch `n=84x84` etc.
  8. RGBA copy from an RGBX framebuffer (GLES2: INVALID_OPERATION) -> copy as RGB when GL_ALPHA_BITS = 0 - spec fix;
     not isolated.
  9. Blit temp texture filters only reach gl4es' lazy sampler state; gl4es_blitTexture draws with raw GLES -> default
     mipmapped filter, incomplete -> black. Instrumented: blit destination pixel 000000 -> real colours.
  10. Blit saved/restored unit 0's texture as `bound[ENABLED_TEX2D][0]` but the array is `bound[unit][target]` ->
     after every screen blit unit 0's 2D texture became 0. distort-dbg hook (new `RECOMP_DISTORT_DBG`): tex0=0 at the
     distortion draw although FBO 1 held the image -> after patch tex0=5.
  Patches 7/9/10 also affect the per-frame bloom (its screen-to-FBO blit was black too, i.e. bloom added nothing
  before; likely part of the "darker than desktop GL" note).
- Result (host, functionally tested): distortion draws 28, black 1 (the first distortion of the session only, frame
  238: FBO content black before that one draw; one frame). No black squares in the 3-frame-step sheet of the
  rocket sequence.
- Process slip: a muddled scratch copy left patches 7/8 applied 3-4x in the gl4es tree; fixed by re-extracting the
  tarball - every patch now applies cleanly from pristine source (reproducibility checked).
- Build 4: Android gl4es rebuilt from scratch (obj cleared), stripped lib checksum = APK entry, G7 2/2 PASS from the
  APK, delivered `aa-apk-build4` (sha256 c7d14448..., downloaded back identical).

## 2026-12-10 15:40 UTC - Owner frame from build 3: washed-out white scene (r2_140)
- Label: functionally tested (host A/B), device check pending
- Owner frame (build 3): scene blown out to white, weapon pink-white, while bots were firing at the player.
- Host reproduction of damage effects: rockets fired at the player's own feet (cheats, scripted console) ->
  pain flash (R_Flash -> r_fbFxType 2: blood effect + full-screen radial blur through the same screen blit) and
  near-explosion distortion. gl4es build-4 libs: several hazy/washed bright frames. **Desktop GL reference
  (RECOMP_DESKTOP_GL, same script): also washed bright/white-pink frames** (e.g. weapon rendered near-white) - so
  bright washed frames during damage are the game's own effect (flash + bloom), not a translation defect.
- Caveat: build 3 still had the broken screen blit (patches 7/9/10 missing: wrong texture on unit 0 after a blit),
  so the owner's exact frame may also contain that defect. Build 4 is the fair test.

## 2026-12-10 16:20 UTC - Build 4 device result + "red/black screen when shot"
- Label: device-run (owner, build 4): "it seems to work" (no black squares when shooting). New report: when shot,
  the screen is covered by a red/black effect and the owner cannot see.
- Host A/B (partial self-damage: rockets at the floor ahead, look-down 700 and 1100 mickeys; gl4es build-4 libs vs
  RECOMP_DESKTOP_GL, same script): red coverage per frame gl4es 75%/98% vs desktop GL 74%/96% at the same frames
  (264/266); contact sheets look alike (red wash + warp). => the game's own damage effects: Q2 damage blend
  (R_Flash, gl_polyblend, alpha up to 0.6) + "pain distortion fx" (cl_paindist: blood_ring overlay + radial blur,
  0.2 s per hit). Not a translation defect on the host; the device's darker/longer look is not verified (no device
  frame yet). User-facing switch: Game Options > Video > "pain distortion fx" (cl_paindist).

## 2026-12-22 — Public Android download page (built, public links verified)

- Owner asked for Alien Arena to be publicly offered for download. Created public repo
  `MannyMor112/recomp-games` (GitHub Pages https://mannymor112.github.io/recomp-games/,
  release `games-v1`) and uploaded `alien-arena-recomp-build4.apk` (942,289,136 B, sha256
  `c7d14448...2e60ba`); GitHub asset digest matches, public HEAD returns 200.
- Redistribution basis checked in Debian `alien-arena-data` copyright: data may be distributed
  as a whole and for use with Alien Arena (no individual portions without COR consent); the
  whole `alien-arena-data` set is inside the APK. Engine is GPL-2.0-or-later. Page credits COR
  Entertainment, the Debian packagers, contributors and fonts packages, with a takedown issue link.
- Main-repo `aa-apk-build4` stays private; only the dedicated public repo is public.

## 2026-12-22 15:25 UTC — Google Play build 5 prepared (built / verified, not uploaded or device-run)

- Request: "Please prepare the files for google play for alien arena". Added Gradle/AGP 8.11.1 project in
  `android/play/`: package `io.github.mannymor112.alienarena`, versionCode 5 / `7.71.3-build5`, minSdk 29,
  targetSdk 36, arm64-v8a. No AndroidX; launcher/getting-started/about/log UI + in-app touch layer + vendored
  SDL2 Java. Upload key `android/play/keystore/aa-upload.jks` (PKCS12 RSA-4096, cert SHA-256
  `70:85:dc:80:...:2fa4`) generated locally; `keystore.properties` kept untracked.
- Play Asset Delivery: install-time pack module `aa_data` (`packName "aa_data"`), all 4,904 files of the complete
  Debian `alien-arena-data` + linked fonts staged (hardlinks) under `aa_data/src/main/assets/data/` by
  `android/play/scripts/stage_inputs.sh`; base keeps `payload.txt` (payload id `000a65daaf80ca4b`, 4,904 entries).
  Launcher reads merged `AssetManager.open("data/...")` and unpacks to app-private `files/data/` as before.
- 16 KB page-size native libs: `android/play/scripts/build_16k_libs.sh` builds/reuses SDL2 2.30.9, gl4es 1.1.6,
  OpenAL Soft 1.23.1, FreeType 2.13.3, libpng 1.6.43, libjpeg-turbo 2.1.5, libogg 1.3.5, libvorbis 1.3.7 + NDK
  libc++_shared, and relinks `libalienarena.so` with `ALD=... -Wl,-z,max-page-size=16384`; all 11 libs checked
  `PT_LOAD p_align = 0x4000`, `EM_AARCH64`. Recorded/fixed script bugs: ROOT was one `..` too high (wrote under
  `projects/build/`), gl4es archive URL tag is `refs/tags/v1.1.6.tar.gz` (not `1.1.6`), libjpeg-turbo's bundled
  GNUInstallDirs resolved relative `CMAKE_INSTALL_LIBDIR=lib` against the source tree -> pass absolute `$OUT/lib`.
- Built release AAB with `./gradlew :app:bundleRelease`: `alien-arena-build5.aab`, 939,299,526 B, sha256
  `44b3d721f2bbb36bcf198f117603790e663383d05a0d800fa9d3b417c7698ffc`; base compressed 8.8 MiB, `aa_data`
  compressed 885.7 MiB (1,872 MiB uncompressed) -> limits: base <= 500 MB, asset pack <= 1.5 GB. `bundletool
  1.18.2 validate` exit 0; manifest verified package/version/min/target, asset pack `install-time`, payload
  count 4,904, all libs 16 KB aligned in AAB and generated `base-arm64_v8a.apk`; generated APK splits signed with
  same upload cert via `apksigner`; local `bundletool get-size total` estimate 939.78 MB. Details:
  `android/play/release/BUILD_VERIFY.md`.
- Source/legal/store files: `README.md`, `COPYING`, `scripts/make_source_archive.sh`, public source repo
  `MannyMor112/alien-arena-recomp`, source archive `aa-source-build5.tar.gz` (94,453,588 B, sha256
  `a79aac6a6c25b47e2cd91155e6b94fe752ff898e943b0b54dd9ccb166ed42db5`, uploaded to public release `games-v1`),
  Play listing copy/graphics/screenshots, `PRIVACY_POLICY.md`, `LICENSES.md`, licence texts,
  `PLAY_STORE_LISTING.md`, `PLAY_CHECKLIST.md`, `RELEASE_NOTES.txt`. Public pages added to `recomp-games`
  (`alien-arena-privacy.html`, `alien-arena-licences.html`, index link); both pages and updated index verified
  public HTTP 200.
- Labels: AAB **built / verified** by automated tools only. Not uploaded to Play Console and not device-run;
  build 4 remains the current device-run sideload release. Owner action: back up upload key, complete Play
  Console setup/data-safety/content rating, upload AAB, test internal testing on the S23.

## 2026-12-23 Build 6: hit effect, settings, Play bundle, skill v0.13
- **Owner report (build 4, device-run):** black square gone; the screen is covered red/black when shot. Cause: the original's own effect. `R_Flash`
  draws a full-screen tint (alpha 0.2-0.6) that starts again with every hit and also starts `cl_paindist` (blood ring + blur). Bug class A42.
- **Corrections to my earlier answer:** the tint lasts about a second per hard hit, not 0.2 s; and the in-game option was *not* kept, because the
  game writes `config.cfg` only on a clean quit (A41).
- **Fix:** with `cl_paindist` 0 (new Android default when the config lacks it) damage colours in `glColor4fv` get alpha x 0.3 (`src/gl_thunks.c`).
  Functionally tested on Linux (llvmpipe): 0.47 becomes 0.14 and fades; option on: 0.47 unchanged. Failed idea: an alpha floor of 0.12 made the fade jump up; removed.
- **Settings:** saved on `SDL_APP_WILLENTERBACKGROUND`. Functionally tested on Linux: background event, `kill -9`, restart, value kept.
- **gl4es patch 11** (`glGenerateMipmap` on a MAX_LEVEL 0 framebuffer texture): no black square at the first explosion (Linux). Patch 9's guard never matched, so
  it had been applied 4 times; guards fixed, tree rebuilt from the tarball (T33).
- **Build 5 bundle withdrawn:** JNI exports only for `org.recomp.aa` (A39). New `android/play/scripts/verify_bundle.sh`; it fails build 5 and passes build 6.
- **Back = Esc** on Android 16 through `OnBackInvokedCallback` (A40): built only.
- First build 6 attempt stopped on purpose: the About screen still named the build 5 source archive. It now reads the version from the package (T36).
- **Bundle:** 939,306,331 B, sha256 `2da23676d8b8bac6d5f21823f5b6b1a07ee39619693ab5789807aa6cdd6b437a`. Gates PASS, G7 2/2 PASS (executed). Not device-run, not uploaded.
- Skill: public repo v0.13 (reference 17, 11 s10, 15 bug classes, `kit/android-play/`).
- Next: owner runs build 6 on the phone, then uploads to internal testing.

### Delivery of build 6
- Private prerelease `aa-apk-build6`: `alien-arena-recomp-build6.apk` (950,572,530 B, sha256 `1fe77134...ad1cd9`; universal APK from the bundle, data recompressed,
  signed with the upload key) and the `.aab`. Both downloaded back identical. G7 on this APK: 2/2 PASS (executed). Not device-run.
- Public: `aa-source-build6.tar.gz` (sha256 `7bc3e560...d86556`) in `recomp-games` `games-v1`, licence page and source repo updated.
- The build 5 bundle was renamed to `alien-arena-build5-BROKEN-do-not-upload.aab`.

## 2026-12-23 Build 6 device result and public download
- **device-run** (owner, S23): "Works really well". General report; the hit effect, saved settings and Back key were not reported one by one.
- On the owner's request the build 6 APK is public in `recomp-games` `games-v1`; links updated on the download page and on the skill page. Build 4's asset stays online for old links.
- Next: Play internal testing.

## 2026-12-23 Build 7: app ID `alien.arena`
- Owner asked for the app ID `alien.arena`. No public Play listing uses it (HTTP 404; a reserved or unpublished ID would not show).
- Only `applicationId` and the version changed. The Java namespace stays `io.github.mannymor112.alienarena`, so the JNI exports still match (A39).
- `verify_bundle.sh` now checks the app ID too. Bundle sha256 `3580de5e50feb6267dc1b0ff58541f8e8f26c237fa38a9790e7d939f7e484200`: gates PASS (built).
- First APK attempt failed with a full disk; removed my local build 4 APK and build 6 bundle (identical copies are in the releases).
- G7 on the bundle and on the APK: 2/2 PASS each (executed). Private prerelease `aa-apk-build7`: APK sha256 `a66d2c1a...56f8fd` and the `.aab`, both downloaded back identical.
- Public: `aa-source-build7.tar.gz`, privacy and licence pages name `alien.arena`. The public APK stays build 6 until the owner has run build 7. Not device-run, not uploaded.
