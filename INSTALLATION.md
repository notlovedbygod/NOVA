# Installing NOVA

Downloads: the GitHub Releases page of this repository, or the artifacts of a green run of the **NOVA build**
workflow (Actions tab). Verify files against the `SHA256SUMS-*.txt` next to them.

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

## First launch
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
