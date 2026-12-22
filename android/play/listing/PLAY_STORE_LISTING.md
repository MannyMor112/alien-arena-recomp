# Google Play store listing — Alien Arena (ARM64 fan recompilation)

All text is UTF-8 plain text; files are in `listing/` and `listing/descriptions/`.

## App identity

| Field | Value |
|---|---|
| App name (max 30 chars) | **Alien Arena: Offline FPS** (24 chars) |
| Package / application ID | `io.github.mannymor112.alienarena` (permanent) |
| Version name | `7.71.3-build5` |
| Version code | `5` |
| Category | **Games → Action** (tags: FPS, Shooter, Action, Offline) |
| Price | Free |
| Ads | **No** |
| In-app purchases | **No** |
| Account required | **No** |
| Offline | **Yes** (online multiplayer not supported in this build) |
| Target audience | Ages 13+ (not designed for children) |
| Developer | MannyMor112 |
| Privacy policy URL | https://mannymor112.github.io/recomp-games/alien-arena-privacy.html |
| Licences & source URL | https://mannymor112.github.io/recomp-games/alien-arena-licences.html |
| Source repository | https://github.com/MannyMor112/alien-arena-recomp |

## Store listing copy

### Title (24 / 30 characters)

```
Alien Arena: Offline FPS
```

### Short description (77 / 80 characters)

```
Unofficial ARM64 recompilation. Offline arena FPS vs bots. No ads or account.
```

### Full description (1,851 / 4,000 characters)

See `listing/descriptions/full-description.txt` (copy verbatim into Play Console).

## Graphics

| Asset | Play requirement | File |
|---|---|---|
| App icon | 512 × 512 px, 32-bit PNG, no transparency | `listing/icon-512.png` |
| Feature graphic | 1024 × 500 px, PNG/JPEG, no transparency | `listing/feature-graphic-1024x500.png` |
| Phone screenshots | 2–8, 16:9 or 9:16, 320–3840 px | `listing/screenshots/` (4 × 1920 × 1080 PNG) |
| 7-inch / 10-inch tablet screenshots | optional but recommended | reuse the same 16:9 screenshots |

Screenshot files, in order:

1. `01-main-menu.png` — game main menu (Practice Offline, Game Options, Credits)
2. `02-arena-firefight.png` — in-game arena firefight
3. `03-arena-action.png` — alien arena environment and HUD
4. `04-touch-controls-device.png` — real Galaxy S23 screenshot with touch overlay

Notes:
- The app icon is the upstream 256 px Alien Arena icon scaled with Lanczos to 512 px.
- Screenshots 1–3 are gameplay captures rendered by the app/recompilation on the ARM64 Linux host
  (llvmpipe/gl4es) at 1170 × 540, fitted with a blurred backdrop to 1920 × 1080 for Play's 16:9 requirement.
  Screenshot 4 is a real phone screenshot (owner's Galaxy S23) showing the touch overlay.
- Do not add misleading badges ("#1", "Official", awards). The description clearly says "unofficial fan
  recompilation".

## Play Console setup checklist

- [ ] Create the app with name **Alien Arena: Offline FPS**, default language English (US), **Free**,
      **App** (not game? choose **Game**).
- [ ] Package name `io.github.mannymor112.alienarena` is verified automatically from the uploaded AAB.
- [ ] Set category **Games → Action**; tags FPS / Shooter / Action / Offline.
- [ ] Add store listing copy, icon, feature graphic, and 4 phone screenshots.
- [ ] Paste privacy policy URL (`https://mannymor112.github.io/recomp-games/alien-arena-privacy.html`).
- [ ] Complete **App content**:
  - Privacy policy: yes, URL above.
  - App access: all functionality available without special access (no login; no restrictions).
  - Ads: **No ads**.
  - Content rating questionnaire: answer truthfully. Suggested answers based on the game content:
    violence **Yes** (first-person shooter, sci-fi weapons, robots/aliens, blood decals and a red pain
    effect), blood **Yes** (moderate, stylised), sexuality/nudity **No**, language **No/mild** (check the
    game's own taunts/console text), controlled substances **No**, gambling **No**, interactive elements
    **No** (offline bots only; no online chat/UGC/sharing in this build). Expected rating: ESRB **Teen**,
    PEGI **12**, USK **12** — confirm the generated rating in Play Console.
  - Target audience: **13+** (not primarily designed for children; not enrolling in Families).
  - Data safety: **No data collected and no data shared**. No ads/analytics SDKs. Data is processed
    locally on-device only (game data, settings, local log). Declare no data types collected; encryption
    and deletion questions are not applicable because nothing is collected. Note: the app declares the
    `INTERNET` permission for the engine's network initialisation; it is offline single-player.
  - Government apps: No. Financial features: No. Health: No. News: No.
- [ ] Set up **Play App Signing** (recommended; Google generates the app signing key, this project's
      `aa-upload.jks` is the upload key).
- [ ] Upload the AAB to **Internal testing**, then **Closed testing**, then **Production**.
- [ ] Complete the closed test requirement if applicable to the developer account: personal accounts
      created after 13 Nov 2023 need **12 testers opted in for 14 continuous days** before production
      access is granted. Add test instructions and release notes from `release/`.
- [ ] Publish the GPL source repository and source archive link before production (see
      `release/PLAY_CHECKLIST.md`).
