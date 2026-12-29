# Development log

## 2026-11-26 — Phase 1 (complete)
Written: Gradle setup, 8 modules, 3-screen navigation, Room (songs table), DataStore
(appearance), Persian/English with RTL, unit tests, CI workflow.

Verified on GitHub Actions: unit tests (core/common, core/storage), lintDebug and
assembleDebug pass. Room schema version 1 is committed.

Device check (reported by the owner, 2026-11-26): everything worked.
No instrumented tests yet.

## 2026-11-26 — Phase 2 (complete)
Written: library scan with live updates, legacy Persian tag repair, Room v2, all library
sections, search, sort, multi-select, playlists, favorites, history, duplicates, one Media3
player in a MediaSessionService, queue, shuffle, repeat, speed, sleep timer, audio focus,
headphone unplug, state restore, mini player and a plain Now Playing screen.

Not included yet, with reasons:
- Albums, artists and genres are derived from songs; separate tables are not needed so far.
- The audio processing tap is added with its first consumer (visualizer, Phase 4).
- Restarting playback from a Bluetooth button after the app process has ended.
- With shuffle on, "Play next" does not guarantee the item plays next.
- Sleep timer has fixed durations only. Equalizer is Phase 6.

Verified on GitHub Actions (run 45794484663): 20 unit/Robolectric tests, lintDebug,
assembleDebug, and an emulator test on API 28 and 34 (launch, scan, play, next, pause,
saved queue, history).

Needs a real device: notification and lock screen controls, background playback, Bluetooth
and headphone events, audio interruptions, restore after restart, sleep timer, a large
library, and the screens in both languages.

Device check (reported by the owner, 2026-11-26): everything worked.

## 2026-11-27 — Phase 3 (complete)
Written: theme contract, Dark Modern and Glass UI (navigation, mini player, home, portrait
and landscape players), theme gallery with live previews, saved selection, reset, and
Auto / Portrait / Landscape orientation with a switch button on the player.

Not included yet: lyrics and visualizers (Phase 4), configurable backgrounds (Phase 5),
landscape customization and equalizer (Phase 6), the other eight themes (Phase 7).

Verified on GitHub Actions (run 45947049306): 24 unit/Robolectric tests, lintDebug,
assembleDebug, and two emulator tests on API 28 and 34. The new one opens both themes'
players, switches portrait/landscape and checks that the same queue keeps playing.

Fixed during verification: a type error in the sleep-timer flow, and a race in the playback
device test (it paused before the second song had started).

Needs a real device: appearance of both themes in both languages and light/dark, theme
gallery previews, landscape on small and large screens, and Auto rotation.

APK signed with the Phase 2 debug key built in run 45948415501.

Device check (reported by the owner, 2026-11-27): everything worked.

## 2026-11-27 — Phase 4 (complete)
- Lyrics: LRC and plain text, highlight and auto-scroll, tap a line to seek, import from a
  file (UTF-8, UTF-16 or Windows-1256), editor, timing shift, removal.
- Nine visualizer styles with color, intensity, speed and sensitivity settings.
- Not included: online lyrics providers and their cache (Phase 9), lyrics read from audio
  tags or from files beside the song, visualizers as backgrounds (Phase 5).

Verified on GitHub Actions: 37 unit/Robolectric tests (including the database 2 to 3
upgrade), lintDebug, assembleDebug, and three emulator tests on API 28 and 34. The new one
checks lyrics in both themes across rotation and that the audio tap hears a test tone.

Needs a real device: visualizer appearance and timing against the sound (also over
Bluetooth), battery use, importing real LRC files, Persian lyrics and keyboard entry.


Device check (reported by the owner, 2026-11-27): Phase 4 approved.

## 2026-11-28 — Phase 5 (complete)
- Background Studio: fourteen styles as layers (up to six), each with switch, opacity,
  intensity, speed, colors and order; eleven shared settings; seven built-in and any number
  of saved presets; optional change with the next song; battery saver and frame-rate limit.
- Off by default: until switched on, each theme keeps its own background. When on, the
  player uses the theme's dark colors so text stays readable.
- Database 4 adds saved presets; the upgrade keeps existing data.
- Not included: custom shaders (drawing uses the hardware-accelerated Compose canvas),
  backgrounds on screens other than the player, import or export of presets.

Verified on GitHub Actions: 54 unit/Robolectric tests, lintDebug, assembleDebug, and four
emulator tests on API 28 and 34. The new one checks that every style changes the picture in
both themes, saves a preset, rotates the player and changes background with the song.

Found by that test and fixed: with two identical saved presets the automatic change had
nothing to switch to.

Needs a real device: appearance of each style, smoothness, heat and battery use, readability
of the player over bright covers, and reaction to music.

Device check (reported by the owner, 2026-11-28): Phase 5 approved.

## 2026-11-28 — Phase 6 (complete)
- Landscape layout per theme: two or three columns, eight panels that can be shown, hidden,
  dragged or moved from a menu, column widths, panel heights, switches for favorite, shuffle,
  repeat and the moving background, named profiles, restore of the theme's design.
- Equalizer: ten bands, nine presets, own presets, bass boost, stereo widening and an
  only-with-headphones switch, built into the playback chain.
- Database 5 adds saved layouts and equalizer presets; the upgrade keeps existing data.
- Not included: free placement outside columns, a layout for portrait, per-song or per-device
  equalizer settings, the device's own virtualizer effect.

Verified on GitHub Actions: 71 unit/Robolectric tests, lintDebug, assembleDebug, and six
emulator tests on API 28 and 34. The new ones edit a layout in both themes (menu and drag),
save and restore it, rotate, and check on the real playback that cutting the bands lowers the
measured level of the test tone and that switching off restores it.

Needs a real device: how the presets sound, clicks while moving sliders, headphone and
Bluetooth detection, comfort of dragging, and layouts on the owner's screen size.

Device check (reported by the owner, 2026-11-28): Phase 6 approved.

## 2026-12-05 — Phase 7, step 1 (awaiting verification)
- Botanical and Lime themes replace Dark Modern and Glass UI; a stored old choice falls back
  to Botanical. Landscape layouts saved for the old themes are no longer shown.
- Accent colour per theme, chosen on the Skin screen, which also has light/dark/system.
- Not yet: Arch and Night Blue themes, settings redesign. The preview's search, categories and
  Explore/Favorites tabs are not part of these themes.

## 2026-12-05 — Phase 7, settings redesign (awaiting verification)
- Settings is now grouped rows (icon, name, value, arrow) with dialogs for sleep timer,
  player orientation, language and about. Battery and notification rows open system pages.
- Light/dark moved to the Skin screen. The user reported only that settings looked unchanged
  in 0.7.0, which had not touched it.

## 2026-12-05 — Phase 7, Purple Arch and Night Blue (awaiting verification)
- The user reported that the 0.7.1 APK did not install; cause unknown. CI now prints the
  package version and signing certificate of each APK.
- Purple Arch and Night Blue themes added; four themes in all.
- Checked in CI: 0.7.0, 0.7.1 and 0.7.2 share one signing certificate (SHA-256 1daa82c0…);
  0.6.0 was signed with a different one, so it cannot be updated in place.

## 2026-12-06 — Phase 8, video creator (awaiting verification)
- Requested by the user: cover and title, synced lyrics and the studio background; 9:16, 1:1
  and 16:9; a chosen part or the whole song. No visualizer.
- The first build, on a new branch, was signed with a new key: Actions caches are scoped to a
  branch, so `debug-keystore-v1` is only found on phase7-themes (or after it exists on main).
  Releases for the owner are built on phase7-themes until a permanent key is set up.

## 2026-12-07 — Fixes after Phase 8 (awaiting verification)
- Search: the box showed text that had travelled through a background-thread flow, so letters
  typed quickly (Persian and English) were lost. The box now keeps its own text.
- Cover from gallery: Change cover in a song's menu; stored per album in the app's files and
  used by every list, the player, backgrounds and videos. The notification keeps the original.
- Video: also reachable from the lyrics panel.

## 2026-12-09 — Phase 9, online music (awaiting verification)
- All four kinds were requested: radio, free music, podcasts and a pasted address.

## 2026-12-10 — Phase 10, release checks (awaiting verification)
- The release build (R8 shrinking) is built in CI and started on both emulators.
- Release signing reads a permanent key from environment secrets when present.
- 2026-12-11: the release APK closed itself when playing on the user's phone, though it ran fine
  on both emulators (a tone file). Release builds now keep readable names, and the app shows
  the last crash text on its next start so the cause can be found.

## 0.10.0 — Vault
- New vault for songs, locked by a PIN (4–8 digits) or a pattern (≥4 dots). Songs moved in are hidden everywhere in the app (library, search, favorites, recents, playlists, home) because `LibraryRepository.songs` and `playlistItems` filter by the `vault` table (Room 5→6). `songsByIds` stays unfiltered so the player and video still work.
- The secret is stored only as a salted PBKDF2WithHmacSHA256 hash (`VaultLock`); five wrong tries in a row start a growing wait (30 s … 15 min), persisted.
- The vault locks again when the app stops or the screen is left, and uses FLAG_SECURE.
- Limits, by design: files stay in MediaStore (other apps can see them); no recovery if the secret is forgotten except clearing app data.

## 0.10.1 — Lyrics styles
- Synced lyrics can now be shown in four styles, chosen from the lyrics menu (kept in SharedPreferences "lyrics_style"): Classic (the old centred list), Bold lines (big left-aligned lines, active one solid, others dim and blurred by distance; blur needs Android 12+, older versions just dim), Glow (active line bright on slowly moving coloured light taken from the theme), Marker (translucent marker sweeping across the active line, timed between its time tag and the next; no word timing exists in LRC, so the sweep is spread evenly). Unsynced lyrics always use Classic.

## 0.10.2 — Find lyrics online
- "Find lyrics online" in the lyrics panel (empty state and ⋮ menu) asks LRCLIB (free, no key) for timed lyrics using only title, artist, album and length: exact lookup first, then a search that accepts only timed entries within 5 s of the song's length. Result is saved like an imported file (timed text preferred, plain text as fallback). Not found / offline are reported with a toast. Coverage of Persian and rare songs is limited by the database.

## 0.10.3 — Player: no straight bar, cover change, clean lyrics
- Arch and Botanical themes: the straight seek bar is gone. Arch keeps its arc (progress) and takes taps/drags on an invisible strip level with the arc's lowest point; Botanical's waveform is itself the seek control. Elapsed/remaining times stay (new `TimeRow`).
- All four themes: tapping the cover opens a chooser (gallery picture / restore original) that uses `CustomCovers` per album.
- Lyrics ⋮ menu: "Hide controls" removes the timeline and transport in the portrait lyrics view for a cleaner page.

## 0.10.4 — Player background follows the app
- The studio background's theme colours (used when a song has no cover) were taken from the scheme's primary/tertiary/secondary, which looked purple against Botanical's grey. They are now shades of the theme's own background and accent.

## 0.11.0 — Lyric video styles, calmer player
- Video export has a style row: Glass (Apple-like, big glowing active line, others fading), Clean (Spotify-like, left-aligned lines, past lines dimmer), Minimal (header + thin progress line on top) and Classic (old layout). Styles need timed lyrics, otherwise Classic is used. Header with small cover, title/artist; progress bar with elapsed/remaining. Lines glide with a smooth scroll (`lyricFocus`/`lyricAlpha` in core/common, tested). No real blur: distant lines just fade.
- Player: speed, sleep timer, equalizer, background studio, video maker and orientation moved into one "⋯" button opening a bottom sheet (`MoreSheet.kt`) in all four themes.

## 0.11.1 — Background picture, cover change in more places
- New `BackgroundPhoto` (core/design): one gallery picture kept in app storage, used as the player's background (under the studio layers, dimmed 38%) and, optionally, as the video background (cropped to fill, dimmed). Picked from the player's ⋯ sheet ("Background picture") and from the video screen.
- The ⋯ sheet also has "Cover picture" (same chooser as tapping the cover). The video screen has "Change cover" (per album, via `CustomCovers`) and a switch to use or ignore the background picture; changes reload the preview.
- A studio background with zero transparency covers the picture; raise its transparency to see it.

## 0.12.0 — Simpler app, smoother
- Background styles cut from 14 to 6 (Dynamic, Blur, Solid, Mesh, Aurora, Waveform); drawing code of the removed ones deleted. Saved scenes skip removed styles; a scene made only of removed styles becomes the default. Built-in presets: Concert, Northern night, Deep water, Gallery, Calm.
- Studio: only Transparency shows by default; the other ten sliders are behind "Show advanced settings".
- Settings: "Online tab" row hides/shows the tab in the navigation bar (`UiPrefs`, SharedPreferences "ui_prefs"); default on.
- Player screen: nothing added.
- Smoothness: hand-written baseline profile for the app's own code (`app/src/main/baseline-prof.txt`), cover images no longer re-wrapped on every recomposition. No device profiling was possible, so the gain is expected, not measured.

## 0.13.0 — Glass bar
- Player: "Glass view" switch in the ⋯ sheet (`UiPrefs.glassView`, off by default, upright only). `GlassPlayer` (core/theming): sharp full-screen background picture (or the cover), a capsule 42% wide whose inside shows a blurred copy of the same picture lined up with the screen, with round cover, title, favourite, seek bar, controls and a small lyrics list at the bottom.
- Video: new default style "Glass bar" (`VideoStyle.PANEL`), upright only (other shapes use Glass): the same capsule with progress line, controls and synced lyrics. Blur is a pre-blurred copy of the picture, not a live effect.
- A toast confirms that the background picture was set.

## 0.13.1 — Visualizer: two styles and cover only
- Visualizer styles cut from 9 to Bars and Circular; drawing code of the rest deleted. The style dialog has a "Cover only" choice (visualizer off, the cover shows in the square). A stored removed style switches the visualizer off (cover only).

## 0.13.2 — Lime theme removed
- The Lime theme and its module are gone; themes are Botanical, Arch and Night Blue. A stored Lime choice falls back to Botanical (`ThemeId.fromName`).

## 0.13.3 — Hand-set video length
- Video length choices got "Manual": a two-handled range slider over the whole song plus ±1 s nudges for the start and the end, with the chosen range and length shown. Shortest part 3 s (`videoClipBetween`, tested). Choosing Manual starts from the part shown before.

## 0.13.4 — Video screen chips wrap
- The chip rows of the video screen (style, length, pictures) wrap onto more lines instead of squeezing the last chip ("Manual") into a thin column.

## 0.14.0 — New logo
- Launcher icon is now an adaptive icon (with a monochrome layer for themed icons): two beamed music notes in the old amber (#FFB454) on the old dark background (#101218). Replaces the equalizer bars.

## 0.14.1 — User's gold logo, and online playback fix
- The launcher icon and the launch screen now use the supplied gold music-note logo (adaptive icon, black background; Android 12+ splash icon, older versions a centred logo on black). The amber note icon of 0.14.0 is gone.
- Online playback fix: `PlaybackService.onAddMediaItems` dropped every item that was not a device `content://media` song, so tapping a radio station, track, episode or link queued nothing. Web addresses (http/https) queued by this app itself are now accepted. The player also follows http→https redirects, which many radio streams use.

## 0.14.2 — Radio hardening
- Radio still failed after 0.14.1 while podcasts played. Added HLS (.m3u8) support (`media3-exoplayer-hls`), a browser-like user agent and longer timeouts for streams (some servers refuse the default agent), and stations whose address is a .pls/.m3u file are opened and their inner stream is played.

## 0.15.0 — Glass styles, new landscape player, cover carousel on Home
- Glass view has five styles, chosen with chips in the ⋯ sheet (`UiPrefs.glassStyle`): Bar (as before), Centered (title and sung line over the picture), Cards (player card + lyrics card), Frame (frosted card with a cut-out showing the picture) and Card (frosted card with a rounded cover). Card styles have a volume slider.
- New default landscape player for every theme (`HorizontalPlayer`): cover, title and controls left, big lyrics right, over a blurred, cover-coloured background. A landscape arrangement the listener made in the layout editor still wins.
- Home: the "Home" card is replaced by a cover carousel (`HomeCarousel`) from recently played (newest songs while nothing was played), with song count, shuffle all and rescan below it. Tapping the middle card plays from it; a side card first scrolls to the middle.

## 0.16.0 — Release key setup and backups
- CI decodes the permanent keystore from secrets (when set), builds the release apk and an `.aab` bundle, prints the release certificate, and publishes both on the Releases page. See `documentation/RELEASE_KEY.md`.
- Backup and restore (Settings): playlists, favorites and play counts are saved to / read from a JSON file picked by the listener. Songs are matched by title, artist and length (`backupKey`), then by id. Restoring only adds; play counts keep the larger value.

## 0.17.0 — Cleanup and video glass styles
- Glass view: the Frame style is gone (a stored Frame choice falls back to Bar); Cards and Card now size their cover to the screen height.
- Landscape player now follows the classic 16:9 video: cover with bar and buttons left; title, artist and the line before / being sung / after on the right.
- Video creator: length is always by hand (default first 30 s) and the length chips are gone; three new upright glass styles (centered, cards, card) next to the glass bar. Other shapes use Glass.
- Removed: the lyrics highlight-style entries and the video entries in the lyrics panel, the banners on top of Home (all themes), "Playback settings" (orientation) and "Customize layout" in Settings.
- Light mode colours of Botanical and Arch reworked (lighter surfaces, clearer text, outline colour); the Arch progress arch now hugs the cover (3 dp gap).
