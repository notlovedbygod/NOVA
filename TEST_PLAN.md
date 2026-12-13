# Test plan

Results of each run are recorded in TEST_RESULTS.md; nothing is marked passed without a run.

## 1. Automated (every CI run, `./gradlew :composeApp:jvmTest`)
Upstream's suite (common + JVM tests: theme engine, plugin security, safe zip, cookie policy, Jam sync, local
library, strings, …) plus NOVA's tests:

| Test | Covers |
|---|---|
| `BundledPluginActionTest` (commonTest) | install on first run; select only when no metadata provider is selected; never reinstall after removal; silent upgrade only without new capabilities / cookie domains; no downgrade |
| `NovaThemeTest` (jvmTest) | NOVA compiles with **zero warnings** for every accent × radius × density, dark and light, compact and wide; accents change the primary color; flat interaction; NOVA is the default selection; `deepMerge` semantics |
| `ThemeSelectionTest` (edited) | unset selection → NOVA; legacy ids → Millennium; explicit NOVA kept |
| `BuiltInThemesTest`, `ThemeGalleryTest`, `StringsXmlEscapesTest` (upstream) | built-in theme validity, gallery renders, string resources still valid after the rename |

Integration tests that need external services (`JAM_TEST_URL`, `THEME_BENCH`, `THEMES_DIR`) are skipped unless
their variable is set, as upstream.

## 2. Build verification
| Target | Command | Where |
|---|---|---|
| Android debug APK | `:composeApp:assembleStableDebug` | local + CI |
| Android release APK / AAB | `:composeApp:assembleStableRelease :composeApp:bundleStableRelease` | CI |
| Windows installer | `:composeApp:packageGraalvmExe` | CI (`windows-latest`) |
| Spotify plugin | `tools/nova/build-spotify-plugin.sh` | local |

## 3. Manual checklist (device / desktop)
1. Fresh install: app name NOVA, NOVA icon, NOVA theme (dark by default on a dark system).
2. Settings → Plugins: Spotify listed, version 1.1.2, selected for metadata; NewPipe selected for audio.
3. Sign in to Spotify through the WebView; Home loads sections; search returns tracks/albums/artists/playlists.
   Open an artist that has no biography (fixed crash: `biography.text` null).
4. Open an album, artist and playlist; play a track (audio via NewPipe); queue, seek, next/previous, shuffle, repeat.
5. Lyrics view shows synced lyrics (LRCLib).
6. Library: liked songs, saved albums/artists/playlists, local files tab.
7. Settings → Appearance: switch accent / radius / density; switch to Millennium and back; light/dark/system.
8. Remove the Spotify plugin, restart: it is not reinstalled.
9. Android: notification controls, background playback, rotation, phone and tablet layouts.
10. Windows: tray icon tooltip "NOVA", media keys, window resize from compact to wide.
11. Offline start: app opens, shows the error/empty states instead of crashing.
12. Android widgets: the picker shows four NOVA widgets (Mini player 4×1, Square 2×2, Now playing 4×2, Cover 4×4).
    Idle: "Nothing playing", any tap opens the app. While playing: cover, title, artist; the buttons control
    playback and the play icon follows the state. Resize one through all sizes: the layout changes and buttons that
    don't fit disappear. Long-press → reconfigure (Android 12+; before that, the settings open on add): every
    background, opacity 0–100, each accent (Cover follows the track, Material You the wallpaper), each corner style,
    cover as background, album, like (signed in: the heart fills and the track appears in Liked tracks), shuffle and
    repeat (repeat-one icon). "Save" applies; backing out keeps the widget. Swiping NOVA out of recents returns all to
    idle.
13. Support: sidebar/home "Support NOVA", Settings → Support and the weekly reminder open
    https://dalink.to/notlovedbygod.

14. In-app update (needs a published release newer than the installed one): the update dialog appears on start;
    "Update" shows download progress; Android asks to install and updates in place (data kept); Windows starts the
    setup and NOVA closes; a corrupted download is rejected ("didn't match its checksum"); no network → error with
    "Retry" / "Open download page"; iOS: AltStore/SideStore with the NOVA source offers the update.
    Background download (Android): during the download tap "In background" (or Back), go to the home screen: the
    notification shows progress; its Cancel stops the download; tapping it reopens the window; when done outside the
    app a "Tap to install" notification opens the installer; with notifications denied the download still finishes.

15. Collections: on a playing playlist / album page "Pause" pauses and "Play" resumes (no restart); same on a card's
    button. "+" shows "N tracks added to the queue" and the page of the added collection does not switch to "Pause"
    while another track plays. A card's "…" menu: Play next, Add to queue, and for saved items Remove from library
    (the card disappears from the Library tab, a notice confirms).
16. Settings (phone): the list shows the sections with a summary; each opens as a page with a back button; the system
    back gesture returns to the list (and a second back leaves Settings); Plugins and Group Jam open their own screens;
    rotating the phone inside a section keeps it open.
17. Seek bar: let a track end on its own; in the next track the thumb and the time (e.g. 00:06 / 02:06) stay in step.

Items 3–6 need a Spotify account; 9–10 and 12 need a device / Windows machine. Neither was available in the environment
that produced this fork (see TEST_RESULTS.md).

18. Listening history: play a track for over 30 s → it appears in Library → History under Today with the time;
    skipping after 10 s or seeking ahead doesn't add it; repeat-one doesn't fill the list with copies; tapping a row
    plays it; the filter finds by title/artist/album; "Clear history" asks, then empties the list; with Settings →
    Playback → "Save listening history" off nothing new is added; the list survives an app restart.

19. Launch screen: a cold start shows the NOVA logo with a spinner for up to 3 s (Android: dark system splash before
    it), then Home/Library load without "log in" flashes or a Spotify 401; with Spotify signed out it still opens after
    3 s; returning from the background doesn't show it again; first install goes straight to onboarding.

20. Home screen settings (phone and Windows): Settings → Appearance → Home screen lists Home's sections; dragging one by
    the handle changes its place on Home; "Hide" removes it from Home and lists it under Hidden; "Add back" puts it
    back where it was; the carousel and Categories switches hide those; "Reset" restores Spotify's order; category
    chips (Music, Podcasts…) still show their own rows; the order survives a restart.

21. Bottom bar (phone): mini player and tabs form one panel at the bottom edge, with the progress line between them;
    only the current tab shows its name; tapping/swiping up the mini player opens the full player; the last item of
    long lists isn't hidden behind the panel; the panel sits correctly above gesture and 3-button navigation.

22. Discord (Windows): with Settings → Desktop → Discord Rich Presence on, play a track; seen from another Discord
    account, the "Listening to NOVA" status has a "Download NOVA" button (Russian UI: "Скачать NOVA") that opens
    https://notlovedbygod.github.io/NOVA/. Your own client doesn't show your buttons (Discord's rule).
23. Phone "Now playing": the player fills the screen with no empty area at the bottom (also on a small phone); the
    queue icon at the top opens the queue; swiping down from the top still closes the player. With a track that has
    synced lyrics, scrolling down shows them following the song, tapping a line jumps there, the corner icon opens
    them full screen; with plain lyrics the text is shown; without lyrics nothing scrolls. A local file doesn't show
    the previous track's lyrics.
24. Settings → Appearance → Now playing background → "Cover colors": the player and the lyrics card take the cover's
    color and change with the next track; "Plain" brings back the app background.
25. Seek bar: in the phone player, start a swipe down (close) or up (scroll to lyrics) with the finger on the right part
    of the seek bar; let the track play: the bar follows the time and the track didn't jump. Dragging the bar and
    tapping it still seek.
26. Home heading: signed in to Spotify, the top of Home shows your Spotify name and picture; after Log out it shows
    NOVA. Tap it: the Profile opens with the account, Log in / Log out works, the installed services are listed with a
    tick on the active one; tapping another service switches to it; "Add a service" opens Plugins.
27. Auto updates (needs a published release newer than the installed one): on start NOVA downloads it in the
    background; Android: the dialog offers Later / Install (with NOVA in the background, a "ready" notification),
    Install updates over the old version with data kept; Windows: Restart installs without the wizard and NOVA opens
    again; Later, then close NOVA: the next start is the new version. Settings → Updates → Download updates
    automatically off: only the old dialog appears.
28. Profile → YouTube Music → Log in: it becomes the active service and Google's sign-in opens; after sign-in Home
    shows your YouTube Music name and content. SoundCloud → Use: charts/search work without an account. Spotify →
    Log in/✓ switches back. On a fresh install Spotify is still the active service.
29. Home (phone): the picture next to the name is the active service's logo (Spotify / YouTube Music / SoundCloud),
    it changes when another service is picked in the Profile. Only the Support (heart) button is at the top right;
    Settings → Appearance → Home screen → Header buttons turns Devices and Group Jam on/off, and "Reset" turns them off.
30. Support window and Settings → Support: "NOVA CEO" opens https://notlovedbygod.github.io/bio/ in the browser.
31. Seek bar (phone player), over several tracks in a row: touch the bar and swipe down / scroll to lyrics, tap it,
    drag it, let tracks change on their own. After each, the thumb matches the time on the left (e.g. 00:36 of 02:20 is
    about a quarter of the bar); after a drag it stays where you let go and the time catches up within a second.
32. Settings → Appearance → Themes → Glass, on a phone, light and dark: the mini player and the tabs are two floating
    rounded capsules; lists scrolling under them are blurred; tabs switch; tapping the mini player opens the player and
    swiping it down closes it; the last list item can be scrolled above the capsules. Home has no "Recent" circles. Library: segmented tabs. Settings: profile on top, colored icon groups, tapping the
    profile opens the account sheet. Player: background in the cover's colors, round Play button, Lyrics/Queue/More
    capsule. Customize → Glass → Solid: no blur, capsules opaque. Scrolling stays smooth. Switch back to NOVA: the
    old layout returns unchanged.
33. Glass on PC (Windows), light and dark: the sidebar is a rounded panel with the current page on a pill; the player
    is a rounded capsule above the content with margins, the page scrolls under it (blurred with "Blurred", opaque
    with "Solid") and the last item can be scrolled above it; all player buttons, seek bar and volume work; the
    sidebar collapses/expands. NOVA theme: the old full-width player bar and sidebar return unchanged.
34. Memory on PC: open NOVA, browse Home, Library and a few playlists for two minutes; Task Manager stays well below
    the 300 MB seen with 1.2.0 and stops growing.
35. Sleep timer (player → ⋯ → Sleep timer): a preset (15 min) shows the time left and pauses at zero; "End of track"
    pauses when the current track ends; closing the player keeps the timer; Cancel stops it.
36. Library → Recently played → Statistics: Week / Month / All change the numbers; tapping a top track plays it.
37. Settings → Backup: Export saves a `.json`; Restore of that file shows the date, playlists and plays, and after
    confirming the local playlists and history are back (also on a second device). Folders and Group Jam stay as they were.
38. Android, auto-download on and "Wi‑Fi only" on, with a newer release published: on mobile data no download starts
    (the update dialog offers it; Update downloads); on Wi‑Fi it downloads by itself.
39. Windows: Settings → Desktop lists the keyboard shortcuts, and each listed shortcut works.
40. Windows with Glass: the settings window's sidebar shows grouped sections with colored icons and the open one
    highlighted; the player capsule has a round cover, a white/black round Play button and its icons in one capsule.
41. A device that had Millennium or Modern selected: after the update NOVA is shown and the theme list has only NOVA,
    Glass and installed themes.
