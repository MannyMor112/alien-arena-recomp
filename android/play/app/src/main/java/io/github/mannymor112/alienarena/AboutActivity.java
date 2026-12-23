package io.github.mannymor112.alienarena;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Credits, licences, GPL source offer and privacy summary. Reachable from the launcher. */
public class AboutActivity extends Activity {
    static final String SOURCE_URL = "https://github.com/MannyMor112/recomp-games/releases/tag/games-v1";
    static final String PRIVACY_URL = "https://mannymor112.github.io/recomp-games/alien-arena-privacy.html";
    static final String LICENCES_URL = "https://mannymor112.github.io/recomp-games/alien-arena-licences.html";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("About Alien Arena");
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        final int pad = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xff0c1014);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int l = pad, t = pad, r = pad, bt = pad;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets in = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                l += in.left; t += in.top; r += in.right; bt += in.bottom;
            } else {
                l += insets.getSystemWindowInsetLeft(); t += insets.getSystemWindowInsetTop();
                r += insets.getSystemWindowInsetRight(); bt += insets.getSystemWindowInsetBottom();
            }
            v.setPadding(l, t, r, bt);
            return insets;
        });

        TextView tv = new TextView(this);
        tv.setTextColor(0xffe8edf2);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTextIsSelectable(true);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
        tv.setText(
            "ALIEN ARENA 7.71.3 — ARM64 ANDROID FAN RECOMPILATION\n\n"
            + "This is an unofficial fan recompilation of the shipped x86-64 Debian Linux game binary to ARM64, "
            + "running with a small compatibility runtime and gl4es. It is not an emulator. It is not affiliated with "
            + "or endorsed by COR Entertainment, LLC.\n\n"
            + "GAME CREDITS\n"
            + "ALIEN ARENA and its original content are © 2007–2008 COR Entertainment, LLC. "
            + "Design: John Diamond with input from the community. Programming: John Diamond, Victor Luchits, "
            + "Shane Bayer, Jan Rafaj, Tony Jackson, Kyle Hunter. Models and skins: John Diamond, Alex Perez, Shawn Keeth. "
            + "Maps and textures: John Diamond. Sounds and music: John Diamond, Sound Rangers, WhiteLipper, Wooden Productions. "
            + "Linux port: Shane Bayer. Debian packaging: Andres Mejia. A longer credits list is in the game's CREDITS menu "
            + "and in the Debian package's copyright file.\n\n"
            + "GAME DATA LICENCE (alien-arena-data)\n"
            + "Game data (models, maps, textures, sound, etc.) © COR Entertainment, LLC. It is only permissible to "
            + "distribute the game data as a whole, and with the intention of being used with Alien Arena. It is not "
            + "permissible to distribute individual portions or items of the game data without express consent from "
            + "COR Entertainment. This app ships the complete Debian alien-arena-data set (plus the FreeFont and "
            + "Aenigma fonts it links to).\n\n"
            + "GPL SOURCE OFFER\n"
            + "The Alien Arena engine is free software licensed under the GNU General Public License, version 2 or later "
            + "(GPL-2.0-or-later). The recompilation runtime, lifted ARM64 code, gl4es patches and Android project are "
            + "provided under the same GPL-2.0-or-later terms. Corresponding source for this build (aa-source-build" + buildNumber() + ".tar.gz):\n"
            + LICENCES_URL + "\n" + SOURCE_URL + "\n\n"
            + "THIRD-PARTY LIBRARIES\n"
            + "SDL2 2.30.9 (zlib licence); OpenAL Soft 1.23.1 (LGPL-2.0-or-later); gl4es 1.1.6 (MIT); "
            + "FreeType 2.13.3 (FreeType Licence / GPLv2); libpng 1.6.43 (libpng licence); libjpeg-turbo 2.1.5 "
            + "(IJG / BSD-3-Clause); libogg 1.3.5 and libvorbis 1.3.7 (BSD-3-Clause); LLVM libc++ (Apache-2.0 with "
            + "LLVM exception); zlib 1.2.13 (zlib licence); GNU FreeFont (GPL-3.0-or-later with font exception); "
            + "Aenigma fonts (see Debian fonts-aenigma copyright). Full notices:\n"
            + LICENCES_URL + "\n\n"
            + "PRIVACY\n"
            + "No account, ads, analytics or purchases. The app does not collect or share personal data with the "
            + "developer. All game data is included in the app's Play Asset Delivery pack and unpacked on first launch. "
            + "Online multiplayer is not supported in this build; the INTERNET permission is kept for the game's "
            + "local network initialisation. Privacy policy:\n"
            + PRIVACY_URL + "\n"
        );
        Linkify.addLinks(tv, Linkify.WEB_URLS);
        root.addView(tv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sv.addView(root);
        setContentView(sv);
        root.requestApplyInsets();
    }

    /** Read from the package, so the source offer always names the archive of the installed build. */
    private String buildNumber() {
        try {
            return String.valueOf(getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode());
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "?";
        }
    }
}
