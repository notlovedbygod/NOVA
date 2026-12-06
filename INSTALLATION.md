# Installing NOVA

Downloads: the GitHub Releases page of this repository, or the artifacts of a green run of the **NOVA build**
workflow (Actions tab). Verify files against the `SHA256SUMS-*.txt` next to them.

Easiest: open the download page, https://notlovedbygod.github.io/NOVA/ . It always offers the latest
release and highlights your device. It is built by `.github/workflows/site.yml` (from `site/` and
`tools/nova/build_site.py`) whenever a release is published.

## Android (9.0+, API 28)
1. Download `NOVA-android-release.apk` (signed with the project key). CI runs without the signing key produce
   `NOVA-android-debug.apk` instead.
2. Open it and allow "Install unknown apps" for your browser/file manager when Android asks.
3. NOVA installs next to Spotube (different application id); it does not replace it.

An unsigned release APK (built without the signing secrets) can't be installed; use the debug APK then.

## Windows 10/11 (x64)
1. Download `NOVA-windows-x86_64-setup.exe`.
2. The installer is not code-signed: in SmartScreen choose **More info → Run anyway**.
3. Run the installer; NOVA appears in the Start menu.

## iPhone / iPad (iOS, sideloading)
NOVA isn't on the App Store. CI builds an **unsigned** `NOVA-ios-unsigned.ipa` (manual workflow runs only; not
tested on a device). Install it with a sideloading tool that signs it with your own Apple ID:
1. On a Windows PC or Mac install **AltStore** (altstore.io) or **Sideloadly**, or **SideStore** on the iPhone
   itself (sidestore.io; needs a one-time setup from a computer). Follow the tool's own setup guide.
2. Open `NOVA-ios-unsigned.ipa` with the tool and sign in with your Apple ID when asked.
3. On the iPhone: Settings → General → VPN & Device Management → trust your Apple ID; on iOS 16+ also turn on
   Settings → Privacy & Security → **Developer Mode**.
4. With a free Apple ID the app expires after **7 days** (AltStore/SideStore refresh it automatically when the
   phone sees the computer / runs the refresh); a free ID allows 3 sideloaded apps. A paid Apple Developer account
   ($99/year) lasts a year.

**Updates through AltStore / SideStore:** add the NOVA source once (AltStore: Browse → Sources → +; SideStore:
Sources → +) with
`https://github.com/notlovedbygod/NOVA/releases/latest/download/altstore-source.json`. NOVA then appears in that
source and new releases show up under Updates. The same source can install NOVA in the first place, instead of step 2.

There are no home-screen widgets on iOS yet (Android only).

## Updates
From 1.0.1 on, NOVA checks this repository's releases on start (Settings → turn off automatic update checks if you
don't want that). On Android and Windows **Update** downloads the new version, verifies its SHA-256 and starts the
installer (Android asks for confirmation and, the first time, for "Install unknown apps" permission for NOVA; Windows
closes NOVA and runs the setup). On iOS use the AltStore / SideStore source above. Android can only update in place
when the new APK is signed with the same key as the installed one.

## First launch
* A short start: the NOVA welcome screen, then **Sign in to Spotify** (skippable).
* NOVA starts with its own dark/light theme (Settings → Appearance lets you change accent, corner radius and density,
  or switch back to the Millennium or Modern looks).
* The **Spotify** metadata plugin is already installed and selected. Open **Settings → Plugins → Spotify → Sign in**
  (or tap the sign-in prompt on Home) and log in on Spotify's own page. NOVA never sees your password.
* Audio comes from the built-in YouTube (NewPipe) plugin; lyrics from LRCLib. No Spotify audio is played.
* You can disable, switch or remove the Spotify plugin in Settings → Plugins. Once removed, NOVA won't reinstall it.

## Uninstall
Android: uninstall from Settings → Apps (removes its data). Windows: Settings → Apps → NOVA → Uninstall. The
Windows uninstaller was not verified to remove user data; settings live in the per-user app-data folder `NOVA`
(`%LOCALAPPDATA%\NOVA` or `%APPDATA%\NOVA` depending on the AppDirs resolution) and can be deleted by hand.
