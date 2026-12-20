# NOVA 1.2.3

<!-- nova-summary
en: Queue and search fixes, more reliable local playlists, and better desktop layouts
ru: Исправления очереди и поиска, локальных плейлистов и интерфейса на ПК
-->

* Fixed queue selection, local playlist handling, and favorites in search.
* Improved desktop empty and sign-in screens in small windows and cleaned up the idle player.
* Includes the 1.2.2 changes below, which were not previously published.

<details>
<summary><b>NOVA 1.2.2</b></summary>

* **Sleep timer.** Quick presets (15, 30, 45, 60 min) and "End of track": playback pauses when the current track
  finishes. The timer now keeps running when the player is closed, and shows what is left.
* **Listening statistics.** Library → Recently played → Statistics: plays and time listened for the last week, month or
  all history, top 10 tracks (tap to play) and top artists. Counted on this device from the last 500 plays; nothing is
  sent anywhere.
* **Backup.** Settings → Backup: save settings, local playlists and listening history to a file, and restore them on
  this or another device (with a confirmation that shows what is inside). Device-specific values (folders, Group Jam key,
  remote-control identity) are never exported or overwritten.
* **Updates over Wi‑Fi only** (Android, on by default). On mobile data the update is not downloaded by itself; the
  update dialog still offers it, and tapping Update always downloads.
* **Keyboard shortcuts list** in Settings → Desktop (PC).
* **Glass on PC:** settings sections grouped with colored icons in the settings window; the player capsule gets a round
  cover, a contrast round Play button and its actions in one capsule.
* **Themes:** Millennium and Modern were removed from the list. If one of them was selected, NOVA is used.

</details>

<details>
<summary><b>NOVA 1.2.1</b></summary>

* **Glass on PC.** With the Glass theme the desktop layout changes too: the sidebar is a separate rounded panel with the
  current page on a colored pill, and the player floats as a rounded capsule over the content, which scrolls (and, with
  "Blurred", shows blurred) beneath it. Before, Glass on PC only changed the colors. Other themes look as before.
* **"Recent" circles removed** from the top of Home in Glass.
* **Lower memory use.** Covers kept in memory are capped at 64 MB (before, up to about a fifth of the app's memory
  ceiling, around 200 MB on PC). Covers that drop out are read again from the disk cache, not downloaded.

</details>

<details>
<summary><b>NOVA 1.2.0</b></summary>

* **New theme: Glass.** Settings → Appearance → Themes. A modern look in the spirit of today's messengers, and it changes
  the phone layout too, only while Glass is selected (NOVA stays the default and looks as before):
  * the mini player and the tabs float above the content as two rounded glass capsules, with real blur of what scrolls
    beneath them; the current tab sits on a colored pill and every tab is named;
  * Home shows your latest plays as round covers ("Recent"), tap one to play it again;
  * Library switches between Playlists, Albums, Artists and the rest with one segmented control, and list items are
    rounded cards;
  * Settings starts with your profile (service logo, name) and groups the sections with colored icons;
  * the player is tinted with the colors of the cover, with a large round Play button and Lyrics, Queue and More in one
    capsule underneath.
* Six accent colors (Blue by default; Violet, Pink, Orange, Green, Teal), plus corner radius and density, in
  Glass → Customize. On weak phones choose Glass → "Solid": the capsules stay, without the blur.
* Performance: the blur is drawn only by Glass and only under the two capsules; every other theme draws nothing extra.
* For theme makers: `tokens.app.glass` and `tokens.app.layout` (theme schema 1.6.0).

</details>

<details>
<summary><b>NOVA 1.1.9</b></summary>

* **Volume on PC fixed.** While music was playing, the volume could drop to zero by itself, both on NOVA's own slider
  and on NOVA's slider in the Windows volume mixer, and with the slider at zero the track could still be heard. NOVA now
  keeps the volume you set and applies it again whenever a new track starts, and it no longer takes the volume the
  audio engine reports while it switches tracks for your choice. A change made in the Windows mixer is still kept.
* Also contains the seek bar fix from 1.1.8 (that build was not published), see below.

</details>

<details>
<summary><b>NOVA 1.1.8</b></summary>

* **Seek bar fixed again.** The thumb could still stay at a wrong place (for example at 40 % while the time said
  00:36 of 02:20). Now it shows where your finger is only while the finger is on the bar; the moment you let go it
  goes to the place you sought, and otherwise always follows the playing time. A touch that turned into a scroll or a
  swipe of the player can no longer leave it behind.

</details>

<details>
<summary><b>NOVA 1.1.7</b></summary>

* **Your service's logo at the top of Home.** The picture next to your name is now the logo of the music service NOVA
  uses (Spotify, YouTube Music, SoundCloud…), so you can see at a glance where the music comes from. Tap it to open
  the Profile, as before.
* **Fewer buttons at the top of Home (phones).** By default only the Support button is there. Devices and Group Jam
  can be turned back on in Settings → Appearance → Home screen → Header buttons.
* **NOVA CEO in Support.** The Support window and Settings → Support now also link to the developer's page.

</details>

<details>
<summary><b>NOVA 1.1.6</b></summary>

* **YouTube Music and SoundCloud out of the box.** Both now come with NOVA, next to Spotify. Open the Profile (your
  name at the top of Home): YouTube Music has "Log in", which makes it the active service and opens Google's sign-in
  page right away; SoundCloud has "Use" (it needs no account: charts, search, artists, albums, playlists). Spotify
  stays the default; switching back is one tap. Nothing to install or set up.
* Both are community plugins (AGPL), shipped as pinned builds. NOVA's YouTube Music build never writes your Google
  session to the app log and takes its updates from NOVA releases only.
* If Google refuses the sign-in inside the app ("This browser or app may not be secure"), that is Google's rule for
  embedded browsers and NOVA can't change it.

</details>

<details>
<summary><b>NOVA 1.1.5</b></summary>

* **Your name instead of "Good afternoon".** The top of Home now shows the name and picture of the account you are
  signed in with; signed out (or with no music service), it says NOVA.
* **Profile.** Tap your name or picture: the Profile shows who is signed in to which service, with Log in / Log out,
  and every installed music service. Tap one to make it the active service (NOVA uses one at a time); "Add a service"
  opens Plugins, where services such as YouTube Music or SoundCloud can be installed from community plugins. Those
  plugins are made by other people, not by NOVA, so how well they work depends on them.
* **Updates without reinstalling (Android, Windows).** When a new version is out, NOVA downloads it in the background
  and then asks: Android shows "Install" (and a notification if NOVA is closed), and the new version installs over
  the old one, keeping your settings and sign-in; from the second update on Android 12+ it usually needs no extra
  confirmation. On Windows, "Restart" installs it quietly without the setup wizard and opens NOVA again; "Later"
  installs it quietly the next time you close NOVA, like Discord. Turn it off in Settings → Updates → Download
  updates automatically. Starts working with the update after 1.1.5 (1.1.5 itself still installs the old way).

</details>

<details>
<summary><b>NOVA 1.1.4</b></summary>

* **Seek bar fixed.** If a swipe (scrolling the player down to the lyrics, or swiping it closed) started on the seek
  bar, the bar froze at the point the finger touched and stayed there while the time kept going, until the next
  track. Now such a swipe neither seeks nor freezes the bar; dragging and tapping the bar seek as before. Same fix in
  the desktop player.

</details>

<details>
<summary><b>NOVA 1.1.3</b></summary>

* **New "Now playing" screen on phones.** The player now fills the whole screen: a large cover, the title and artists
  with a plain heart under it, the progress bar and bigger playback buttons at the bottom. The queue opens from the
  icon at the top, next to ⋯. When the track has lyrics, scroll down: synced lyrics follow the song (tap a line to jump
  there), otherwise the plain text is shown; the icon in the corner opens them full screen. Without lyrics the player
  is a single screen. Desktop is unchanged.
* **Cover colors.** Settings → Appearance → Now playing background: "Plain" (default) or "Cover colors", which tints
  the player and the lyrics card with the color of the current cover.
* Local files no longer show the lyrics of the previously played track.

</details>

<details>
<summary><b>NOVA 1.1.2</b></summary>

* **Discord: "Download NOVA" button (Windows).** With Settings → Desktop → Discord Rich Presence on, the
  "Listening to NOVA" status now has a button that opens the download page https://notlovedbygod.github.io/NOVA/,
  so friends who see what you listen to can get NOVA in one click. The label follows the app language
  ("Скачать NOVA" in Russian). Discord shows the button to other people; your own client doesn't show it to you.

</details>

<details>
<summary><b>NOVA 1.1.1</b></summary>

* **Arrange Home.** Settings → Appearance → Home screen lists Home's sections in their current order. Drag a section
  by its handle to move it, "Hide" removes it from Home, and the hidden ones are listed below with "Add back" (a section
  comes back at its old place). Two switches hide the carousel at the top and the category chips. "Reset" restores
  Spotify's own order. Sections Spotify adds later appear at the end. The order applies to Home itself ("All"); category
  pages keep Spotify's order. Same page on Android, iPhone and Windows.
* **New bottom bar on phones.** The mini player and the navigation now form one solid panel along the bottom edge:
  no frames or floating cards, a thin progress line between the player and the tabs, plain heart and play/pause
  icons, and only the current tab is named. The panel is lower, so more of the page is visible. Desktop is unchanged.
* Themes: format 1.5.0 adds `floatingPlayer.root.progressAtBottom` and `plainControls` (themes/README.md).

</details>

<details>
<summary><b>NOVA 1.1.0</b></summary>

* **Listening history.** Library → History lists the tracks you played, newest first, grouped by day (Today,
  Yesterday, then dates) with the time of each play. A track counts once you have actually heard 30 seconds of it
  (pauses and skipping ahead don't count; for tracks shorter than that, most of the track). Playing the same track
  again right away updates its time instead of adding a copy. Tap a track to play it again; the search button filters
  by title, artist or album; "Clear history" removes everything after a confirmation. Up to 500 plays are kept.
  The history stays on this device and is never sent anywhere. Settings → Playback → "Save listening history" turns
  it off (on by default).
* **Launch screen.** On start NOVA shows its logo for a moment while the Spotify plugin restores your sign-in
  (at most 3 seconds), so the Library and Home no longer ask Spotify for data before the session is ready. On Android
  the system launch screen is now dark instead of white. If Spotify itself rejects the saved session, sign out and in
  again in Settings → Plugins.

</details>

<details>
<summary><b>NOVA 1.0.9</b></summary>

* **Update downloads in the background (Android).** While an update downloads, the window has an "In background"
  button (closing the window or pressing Back does the same; only "Cancel" stops the download). You can leave NOVA:
  a notification shows the progress and has a Cancel button, and tapping it brings the window back. When the
  download is done and NOVA is not on screen, a "Tap to install" notification opens the system installer. A failed
  download is reported by a notification too. Without the notification permission the download still runs; the
  window shows its state when you return. Windows: the same button hides the window while the download goes on.
* Leftovers of an interrupted download are removed on the next start.

</details>

<details>
<summary><b>NOVA 1.0.8</b></summary>

* **Spotify after idle.** The Library and other screens could fail with `401 Missing/invalid/expired access token`
  after the phone had been idle or NOVA was in the background: the Spotify plugin renewed its sign-in token only on a
  timer, which the phone pauses. It now renews the token before a request when it is about to expire, and retries
  once with a new token if Spotify rejects it. Bundled Spotify plugin 1.1.2 (installed automatically over 1.1.1).
  If the error stays after this update, sign out of Spotify in Settings → Plugins and sign in again: then the
  Spotify session itself has expired.

| File | SHA-256 |
|---|---|
| Bundled `spotify.smplug` (plugin 1.1.0 + NOVA patches 0001–0003, packaged as 1.1.2) | `9a81fea8cb4f3b05fad5d631812c333ac3708fdebcd564530816a1ff39d51800` |

</details>

<details>
<summary><b>NOVA 1.0.7</b></summary>

* **Settings split into sections.** On phones the long settings list is now a short list of sections (Plugins,
  Language and Region, Appearance, Playback, Group Jam, Caching, Downloads, Support, About) with an icon and a
  one-line summary each. A section opens as its own page with a back button; the system back gesture returns to the
  list. Plugins and Group Jam open their own screens as before. Large screens keep the sidebar.
* **Seek bar after a track ends.** When a track ended on its own, the bar could stay near the end while the time
  showed 00:06. The bar now follows the same length as the time labels (the player's, or the track's until the player
  knows it) and forgets the previous track's position.

</details>

<details>
<summary><b>NOVA 1.0.6</b></summary>

* **Update check fixed.** When GitHub's request limit was used up (common on mobile networks, where many phones share
  one IP address), NOVA used an old saved release list and reported "You have the latest version". It now reads the
  latest version from the release itself, which has no such limit, and says "Couldn't check for updates" if that
  fails too. In this fallback the update window shows a link to the notes instead of the list.

</details>

<details>
<summary><b>NOVA 1.0.5</b></summary>

* **Android widget you can set up.** Four widgets in the picker (4×1 Mini player, 2×2 Square, 4×2 Now playing,
  4×4 Cover); any of them adapts its layout when resized. Long-press → reconfigure (Android 12+; on older versions
  the settings open when the widget is added) sets, per widget: background (dark, light, like the system, glass,
  cover color), background opacity, accent color (five NOVA colors, from the cover, or Material You on Android 12+),
  corners, cover as background, and what to show (cover, artist, album, like button, shuffle and repeat). Buttons
  that don't fit the widget are hidden, least important first.
* **Pause works on playlist and album pages.** The button showed "Pause" but started the collection again. It now
  pauses and resumes (also on the cards and on Liked tracks).
* **"+" (add to queue) says what it did** ("12 tracks added to the queue"), and adding a collection to a queue that
  is already playing no longer marks that collection as the one playing.
* **"…" menu on album and playlist cards:** Play next, Add to queue and, for saved ones, Remove from library.

</details>

<details>
<summary><b>NOVA 1.0.4</b></summary>

* **The bundled Spotify plugin is updated only with NOVA.** Its own update check pointed at the original plugin's
  releases, which would have replaced NOVA's patched build (and brought back cookie logging and the artist-page
  error). A Spotify plugin you installed yourself from elsewhere still updates as before.
* **English and Russian only.** The other 20 translations were incomplete for NOVA's own screens and are removed.
  If you had chosen one of them, NOVA follows the system language (English unless it is Russian); your other
  settings are kept.

</details>

<details>
<summary><b>NOVA 1.0.3</b></summary>

* **Update window redesigned:** the NOVA logo, the new and the installed version and a few lines on what's new
  instead of the full release notes (those are one tap away: "All changes on GitHub"). The text is readable in the
  dark theme again.
* Release notes can carry a short summary per language for this window (an HTML comment, invisible on GitHub; see
  `AppReleaseNotes.kt`).

</details>

<details>
<summary><b>NOVA 1.0.2</b></summary>

* **Settings → About** shows the installed version (with build number and platform) and has a **Check for updates**
  button. It asks GitHub right away (past the daily cache), also offers a release you once chose to ignore, and works
  with automatic checks turned off.
* Releases carry only what users and the updaters need: the APK, the Windows installer, the iOS IPA, the AltStore
  source and the Android/Windows checksum files.

If you have 1.0.1, NOVA offers this update by itself on start (Android and Windows install it from the app; iOS
through the AltStore / SideStore source).

</details>

<details>
<summary><b>NOVA 1.0.1</b></summary>

First public release of NOVA, a redesigned fork of Spotube 6.1.0 (`29cf840c`). 1.0.1 fixes opening Spotify artists
that have no biography (`JsonDecodingException … biography.text`), found in 1.0.0 testing.

### New
* **NOVA design system** as the default look on every screen: dark-first, AA-contrast light mode, five accents
  (Aurora, Ember, Lagoon, Bloom, Sky), adjustable corner radius and density, flat surfaces (no shadows), floating
  dock, gradient primary actions. Settings → Appearance keeps Millennium, Modern and installed themes available.
* **Spotify metadata plugin bundled and preselected** (sonic-liberation/spotube-plugin-spotify 1.1.0, NOVA-patched
  to stop logging session cookies and to open artists without a biography; shipped as 1.1.1). Sign in with your Spotify account; audio comes from the YouTube (NewPipe)
  plugin. Removing the plugin is respected: it is never reinstalled.
* Home header greets by time of day; sidebar wordmark.
* Short first-run start: two steps (NOVA welcome → sign in to Spotify), skippable; replaces upstream's five-step
  welcome with donation and manual plugin pages.
* Two Android home-screen widgets in the NOVA style: **Now playing** (4×2: cover, track, previous / play-pause /
  next) and **Mini player** (4×1). They update only when the track or play state changes (no polling).
* iOS: unsigned IPA for sideloading (AltStore / SideStore / Sideloadly), NOVA name, icon and launch screen;
  built on manual release runs. Not tested on a device.
* Discord Rich Presence (desktop) shows "Listening to NOVA" (NOVA's own Discord application).
* **In-app updates.** When a newer release is out, "Update" downloads it inside NOVA, checks it against the
  release's `SHA256SUMS-*.txt` and starts the installer: Android shows its install confirmation (allow
  "Install unknown apps" for NOVA the first time); Windows runs the setup and closes NOVA. iOS installs through an
  AltStore / SideStore source (see INSTALLATION.md); other platforms open the release page. Works from 1.0.1 on:
  1.0.0 has to be updated by hand once. Not yet tested end to end (it needs a newer published release).
* Support buttons point to NOVA's own donation page (DonationAlerts) instead of the upstream Spotube links.
* Own identity: name, icons, application id `io.github.notlovedbygod.nova`, desktop data directory `NOVA` — installs
  next to Spotube without sharing data. In-app update checks follow this repository's releases.

### Unchanged from Spotube 6.1.0
Plugins, playback, queue, lyrics, library, local files, downloads, Group Jam, scrobbling, themes engine.

### Known limitations
* The Spotify plugin uses Spotify's unofficial web-player API and a remotely fetched TOTP secret; it may break
  or conflict with Spotify's terms (see PLUGIN_INTEGRATION.md). Live Spotify calls were not tested in the
  development environment (no account).
* (Fixed in 1.0.4) The plugin's own update check pointed at upstream releases, which still log the session cookie.
* Windows installer and Android release builds are unsigned unless built with signing secrets (BUILD_*.md).

### Checksums
| File | SHA-256 |
|---|---|
| Bundled `spotify.smplug` (plugin 1.1.0 + NOVA patches 0001–0002, packaged as 1.1.1) | `d86c27a07f3c3e0b42368dec3c436744344672d3b17ac7f1e2672508ff67c28a` |

Release binaries ship with `SHA256SUMS-android.txt` and `SHA256SUMS-windows.txt` generated by CI.

### Credits
Based on Spotube by Kingkor Roy Tirtho and contributors (AGPL-3.0). Spotify plugin by Sonic Liberation
(AGPL-3.0-or-later). See THIRD_PARTY_NOTICES.md.

</details>
