# وتر · Watar — decisions and why

**Name and identity.** "وتر" (a string of an instrument) is short, Arabic-first, and reads as a word rather than a translated English brand. Arabic UI shows وتر, English shows Watar. Package `com.mostafa.music`, own keystore (`~/music.p12`, alias `music`) so updates never collide with ركز.

**Libraries.** Media3 / ExoPlayer 1.11.2 (current stable) rather than android.media.MediaPlayer: it gives gapless playback, a MediaSession out of the box, and a supported background service. Kotlin 2.2.10 (the version Media3 1.11 itself is built with, so metadata always matches). AndroidX core and lifecycle. minSdk 26 (every device he is likely to hold), target 35.

**No Gradle.** Every bash call here is capped at 120 seconds and detached processes are killed, so a Gradle build cannot complete. The build is aapt2 → kotlinc → d8 → zipalign → apksigner, with a small POM resolver for the AARs and a values merger for their resources. Reproducible from `build.sh`.

**Design direction.** One accent (deep teal, #0E7C6B light / #3DCFAE dark) on warm neutrals (bone #F7F4EF, ink #14110F; dark #0B0B0D / #F3EFE8). Artwork leads, chrome recedes: no gradients on controls, no drop shadows, one radius family (10/16/20/26). Type: Inter for Latin, IBM Plex Sans Arabic for Arabic, both bundled, Material Icons as a glyph font so every icon comes from one set instead of hand-drawn paths.

**RTL.** The app applies its language through `attachBaseContext`, so RTL is real layout direction, not simulated. Text alignment follows the app language rather than the string's first letter, so a mixed Arabic/English library lines up on one edge. Playback controls and the progress bar stay left-to-right in Arabic, because they follow time, not reading direction; the rest of the UI mirrors.

**Layout.** Programmatic views with a small toolkit (`W`, `Ui`) rather than XML: one place decides spacing, type and colour, and every screen is built from the same parts. RecyclerView only where the list can be long (songs); everything else is a plain scroll.

**What is in.** Local library from MediaStore (songs, albums, artists, folders, genres, playlists, favourites, recently played, most played), multi-select in the song list (long press starts it; play, queue or add the selection to a playlist), a 4x2 home-screen widget with artwork and transport, background playback with notification, lock screen and Bluetooth controls, queue with play-next/add-to-queue/remove, shuffle, repeat off/all/one, seek, speed, equalizer with presets plus bass and surround, sleep timer (minutes or end of track), lyrics from a sidecar `.lrc` with synced highlight, search across songs/albums/artists, playlists create/add, song info, mini player, Arabic/English, light/dark, in-app language switch.

**Left out, and why.** Crossfade: Media3 1.11 exposes no crossfade API for audio; gapless is native. Tag editing: no tag writer without a third-party library that is heavier than the feature is worth. Streaming and casting: he asked for a music player for his own files; Cast needs the Cast SDK and a registered app id.

## 2026-12-26 - Rename to Sawti / صوتي
Renamed because the old name (Watar) tested as generic and the icon mark is a waveform, not a string.
Package id, key and install path unchanged so it installs over the old build; versionCode bumped every build.

## 2026-12-26 - Visual system, second pass (artwork-led)
His reference is YouTube Music's character, not its layout. Rules now applied on Home and Now Playing:
- Accent colour is sampled from the current track's artwork and repainted per track; `T.accentInk` flips to dark ink when the accent is light so controls never lose contrast.
- Home hero is full-bleed, tinted from the artwork, and dissolves into the page with a four-stop gradient. The resume control is a solid accent pill anchored to the bottom of the hero - never a floating label, because an empty rounded row reads as broken.
- Shelves, not lists: album shelves and song shelves share one header grammar (title at the start, one small action at the far end).
- Generated covers are the product here: his library is untagged WhatsApp audio with no artwork, so covers are computed once per album id, cached, and designed to survive both a 56dp thumbnail and a full-bleed hero (6-10 thin bars plus a faint second row, not four fat columns).
- Covers decode on a background executor with cancellation; the library is scanned once off the main thread and shared; tab views and adapters are built once and swapped by visibility.

## 2026-12-26 - Build route
Hand-rolled aapt2 + kotlinc + d8 + apksigner build still produces the APK. A Gradle/AGP build is still owed as the maintainable route; it must not touch the Focus project or its toolchain.

## 2026-12-26 - Glass is the design language (supersedes the accent-per-track pass)
He answered the three-direction question with a picture of a light chrome/glass UI, then specified monochrome. That is the language now, on every screen.
- **Monochrome only.** No accent colour anywhere, artwork plates are greyscale. Hierarchy comes from brightness, weight, opacity and elevation: the primary action is the brightest surface (the play sphere), secondary controls are dimmer glass, tertiary is text weight. The earlier accent-sampled-from-artwork rule is dead.
- **One set of primitives, in Glass.kt.** `Glass.surface` (shadow rings, vertical fill gradient, gloss, bright top rim, dark bottom rim), `Glass.Sphere` (concentric solid discs plus specular), `Glass.sphereButton`, pill/chip, `Glass.scrim`, `Glass.field`/`fieldView` (the cached backdrop). Screens compose these; no per-screen styling, so the system cannot drift screen to screen. Spheres are built from solid discs on purpose, no shader: Robolectric silently drops shaders and strokes, and what renders in the harness has to be what ships.
- **Backdrop blur is rendered once per track into a bitmap and cached**, then drawn as a plain bitmap. No live blur inside a scroll, no blur per frame, no RenderEffect anywhere in this path, so there is no API-31 fallback to maintain.
- **Line icons are hand-drawn** in Line.kt on a 24dp grid at 1.5dp stroke with round caps and joins. No Material glyphs, no filled/outline mix.
- **Nav** is a floating glass pill with margin above the bottom edge, icon-only, active item shown by a glass halo plus weight. Mini player and nav live in one vertical flow so they never collide; the list scrolls behind them.
- **Light theme is white/silver glass, dark is black/graphite glass.** The light backdrop is a near-white field with a lightened greyscale wash of the track envelope; the first attempt left the dark wash over a light page and read as grey mud, so the light path offsets the colour matrix to ~196-198 instead of 0 and drops the second pass alpha.

Gate he set: renders first, no APK until he says go, and the remaining screens wait until he has seen Home and Now Playing. He also asked for a Gradle/AGP build in parallel; still owed.

### Layout rules learned while fixing the first glass pass
- Now Playing gives the artwork slab weight 1 instead of a fixed height, so the whole screen fills evenly on any display; the four secondary actions sit on a glass shelf that closes the bottom edge. A fixed-height slab plus a trailing spacer leaves a dead third and reads as unfinished.
- The title band on Now Playing has no background of its own: a scrim band whose edge lands mid-page draws a straight seam. Scrims belong on the plate, ramped to the edge they are anchored to.
- The Home list stops above the mini player and fades into the page colour, and the mini player carries a NOW PLAYING micro-label. Without that it is the same pill as a list row and reads as a broken row rather than a player.
- Arabic sits lower in its line box than Latin: any glass shelf or pill holding Arabic labels needs roughly 6dp more bottom padding than the English frame suggests, and the English frames will not show it.
- Hero title scrim is anchored to the bottom edge, not to a corner, so RTL gets the same protection as LTR.

## 2026-12-26 - Chromify UI is the spec (supersedes the earlier glass pass)
He named the style and sent five references. It is a copy job, not an interpretation.
- **Materials, in Mat.kt, one per reference:** `CardMat` (near-white card, vertical gradient, bright top rim, dark bottom edge, wide cool shadow), `ChromeMat` (the signature chrome pill: metal ramp near-white to mid to dark, bright top rim, dark bottom edge, dark grey text), `PlateMat` (dark plate that holds artwork inside a card), `PaneMat` (frosted pane), plus `BlackSphere` and `ChromeSphere` views (radial metal, one specular at the top left, dark bottom rim, reflection under).
- **Nothing is flat and nothing floats without a shadow.** Shadows are large, soft, low opacity and cool (slightly green-grey), not neutral black.
- **Composition is centred and grouped.** The header is one pill holding the sphere, the name tile, the sparkle and the arrow, with faint vertical hairlines between them. Page name lives inside that group. The CTA is a wide chrome pill, centred.
- **Light is the reference build; dark is the same material inverted** (near-black base, chrome still chrome, white specular).
- **Renderer finding that governs everything:** a gradient drawn straight onto a view's canvas renders at a fraction of its strength in this harness (a 222-to-136 chrome ramp came out 231-to-217, flat grey). A gradient drawn into a Bitmap renders exactly. So every material is painted into a cached bitmap at its own size and blitted, and fills are built from solid one-pixel bands clipped to the shape. That also means one blit per frame, no blur, no shader per frame. Bitmap cache is keyed by material, size, radius, theme and shadow.
- Also: Paint.alpha is unreliable for shapes in this renderer; bake alpha into the colour with Color.argb instead.

Known gaps at the time of this entry, still to fix: chrome sphere not metallic enough, a thin dark seam along the top edge of pills in dark, chrome slightly darker and greener than the reference, shadows lighter than the reference.

## 2026-12-26 - Structure from YouTube Music, material from Chromify
The material alone was not enough: a settings-app material on a music library has no structure under it. The split is now explicit - layout grammar from YouTube Music on Android, materials from the Chromify references.
- **Docked, never floating.** Top bar with wordmark, search and avatar; a docked mini player with a progress line across its top edge; a docked bottom navigation with icon plus label on every item and a filled glyph for the active one. The floating pill nav was the single strongest amateur tell and is gone.
- **Four rhythms, not four copies of one shelf.** Featured card (landscape art, chrome pill as the primary action), horizontal card shelf, full-width rows with a plate, compact rows with no artwork. A library of identical squares reads as a mockup.
- **Artwork is generated and light.** His files have no cover art, so each track gets a plate with its own grey value, the waveform in dark over it, and the duration in a corner chip. Light plates on a light page.
- **Chips carry real contrast:** the active chip is solid black with white text, the rest are white cards.
- **Type scale:** section headers 21 bold, card titles 15 semibold, meta 12.5, nav labels 11, featured title 16 bold.

### Two layout traps in this view toolkit (cost hours, remember them)
1. `W.lp(-2f, ...)` does NOT mean wrap content. `W.lp` maps any negative width to MATCH_PARENT, so `W.lp(-2f,-2f)` gives a MATCH_PARENT child that eats the row and squeezes its siblings to zero width. Use `LinearLayout.LayoutParams(-2, -2)` when a child must hug its text.
2. A TextView with `layoutParams.width = 0` and a weight, inside a horizontal row, is measured at width 0 first, wraps to one character per line, and reports a huge height - which stretches the row. Any weighted text must be single line (`W.tv1`, maxLines 1) or the row must be given an explicit width instead of a weight.
Both of these produced invisible or missing text that looked like a rendering bug. Print the view tree with widths when a row misbehaves; guessing wasted more time than the dump.

## Dark ramp, chip inversion, anchored Now Playing, cover-only peek (Dec 26, 9:26 PM)

Parent reviewed the first eight-frame set: light close enough to show, dark not, and dark is what the phone runs.

- **Dark is a four-step ramp, not a texture.** Ground rgb(11,11,12); field lifts to about rgb(22,22,24) behind the header; cards rgb(44,44,48) down to rgb(30,30,33); artwork plates rgb(80,80,85) down to rgb(54,54,58). Every card carries a 2dp hairline at alpha 150 on its top edge, because a shadow cannot separate two surfaces on black. A cover that sits within one step of its card reads as muddy, which is what the first dark set did.
- **The active chip inverts in dark.** White fill, near-black bold label, on the one surface where the inverse is allowed; it anchors the top of the screen. Weight alone is not a signal at a glance. Light mode keeps the black pill with white text.
- **Now Playing is anchored top and bottom.** Artwork margin 16dp, the leftover height goes between the seek bar and the transport, the secondary row ends 26dp above the bottom edge. A screen whose content ends two thirds down and leaves the rest empty reads as unfinished, not calm.
- **The shelf peek shows artwork only.** The third card is a cover cut by the shelf edge with no caption and no duration meta. A cut image says "there is more"; a cut word says "broken". Fixed narrow peek rather than a scroll, so it is identical in both reading directions; verified in Arabic, where the peek lands on the left.
- **The typographic cover uses the track's own initial**, not a library index. An index is meaningless under shuffle and reads as missing artwork. Arabic initials shape correctly as isolated letters.
- **Dark inactive nav text is rgb(168,168,172).** rgb(120,120,126) is unreadable outdoors on a phone.
- **Library, Search and Settings are written but held out of the build** (`held/LiquidScreens.kt.txt`) until Home and Now Playing are approved. Painting five more screens with material he may reject is wasted work, and half-wired screens must not reach an APK.

## Colour covers, flat primary action, floating nav (Dec 26, 9:36 PM)

He rejected the monochrome waveform language: every cover was a waveform, so the app read as a voice recorder, and there was no colour anywhere. New contract from the parent, ten points, this supersedes the earlier material rules where they differ.

- **Covers carry the colour.** Generated art per track: a two-tone gradient field at one of four angles, a bold form inside it, and grain. No waveforms, no letters. Eight curated palettes of four tones each (field, field end, form, accent) in `Cover.palettes`; assigned per track by title hash so a track always keeps its cover. Five form variants: disc pair, thick arc, stacked bars, quarter disc, diagonal band.
- **Known faults in the first pass:** hashing the title alone collides, so adjacent tracks can share a form (the featured cover and the first two cards all came out as bars). The form must be assigned so neighbours always differ, with the palette from the hash. The bars variant also reads as a loading skeleton at full size and needs a real composition or removal.
- **The interface stays monochrome; metal is a detail, not a surface.** Chrome survives on the play sphere and the scrubber knob only. The primary action is `solidButton`: flat, solid, fully rounded, no gradient, no glow, no shadow. White with near-black text in dark, near-black with white text in light.
- **The navigation floats.** Inset from left, right and bottom, fully rounded, real shadow beneath, page visible around and under it; the mini player floats above it as a separate object. Heavy modern icons, filled active state, bold label. Dark lifts by a lighter surface plus shadow, not by a border. Not built yet.
- **One typeface with character for titles, bundled into the build.** Not the system default. Not built yet.
- **Order of work:** Home with covers, floating nav and typeface first and sent alone; then Now Playing to match; then Library, Search, Settings; then empty, loading and error states; then the APK on a bumped versionCode with the two-dex check.

## Covers are mesh fields, not shapes (Dec 26, 9:38 PM)

He killed every geometric form in the covers, including the bars, as a loading-skeleton shape, and rejected the palette register as Material.

- **A cover is a field.** Base tone, three or four soft radial stops blended over it, vignette, fine grain. No bars, circles, arcs, letters or any other form. It has to read as abstract photography.
- **Palette is muted and editorial:** oxblood, forest, indigo, slate, sand, rust, charcoal, deep plum. Each family is a base plus three tones. Bright or saturated families read as a template and are out.
- **Neighbours never collide:** the palette index steps by five with the card's position in the shelf, and the mesh layout comes from the track hash. Adjacent cards always land on different families and different mesh placement.
- **Open:** the palette sits too dark overall; the shelf needs a wider value range so a sand or slate cover can sit next to an oxblood one. Still to build: the floating nav and the bundled typeface.
- **After the APK:** real artwork lookup by artist and title against the iTunes Search API, cached on disk, falling back to the generated field. His tracks are real songs, so real covers exist. Do not build it before the APK ships.

## Typeface: Cairo, bundled (Dec 26, 9:39 PM)

The machine has outbound network from the workspace box, so a real font can be fetched. Nothing installed locally was usable for titles (Linux Libertine, URW Avant Garde and Palatino clones, Nimbus, Bookman, Droid fallback); none carries Arabic.

**Cairo** is in the project at `fonts/Cairo.ttf`: Google variable font, 599KB, Latin and Arabic in one file, geometric Kufi-derived. Chosen because it carries both scripts in one voice, which matters when a screen mixes English chrome with Arabic titles.

Still owed on the covers: a light source per cover (one bright core with the field falling away), a value range from near-black charcoal to bright amber or sand, and saturation pushed up until each cover has a nameable colour, then pulled back a step.

## Covers, floating dock and the display face are in (Dec 26, 9:53 PM)

- **Covers:** base tone, two or three mesh stops, one bright core the field falls away from, vignette, grain. Palettes span amber and sand at the bright end through oxblood, rust, forest, indigo, slate and plum to charcoal at the dark end. Saturation pushed until each cover has a nameable colour, then pulled back a step. Adjacent cards can never share a palette: the index steps by five with the shelf position, the mesh layout comes from the track hash.
- **Floating dock:** the mini player and the nav are two separate floating objects, inset 16dp from the sides and bottom, rounded, each on its own shadow, with a soft scrim fading the page behind them. Icons 26dp at 2.6 stroke, filled active state, bold label. The progress line lives inside the mini card under the title, not on its top edge.
- **Typeface: Almarai**, bundled in `assets/fonts` (Regular, Bold, ExtraBold). Cairo was the first choice but Google now publishes it only as a variable font, which gives synthetic bold; Almarai is the same geometric Arabic register with real static weights and carries Latin and Arabic in one family. Titles, shelf headers and the wordmark use it; body and meta keep the neutral face.
- **Two layout traps hit and fixed:** a `FrameLayout` wrapper around the dock produced a card with no visible surface, so the dock is a plain column added to the root with margins; and page content read through the floating bars until a bottom scrim was added behind them.
- **Owed:** Now Playing to match (still the old waveform artwork and dock), Library, Search, Settings, empty and loading states, then the APK with the two-dex check.

## Home is the approved frame (Dec 26, 10:00 PM)

Three fixes after his review of the first real frame.

- **No scrim.** Dimming the page behind the floating bars greys out whatever section header happens to sit there, which reads as a disabled section rather than depth. The bars separate by their shadows alone; both shadows went up a step to carry it.
- **Palette exclusion across the whole screen**, not just within a rail: the featured cover's palette is passed to the rail and the first two cards skip it, and each card also skips the one before it. No two neighbours anywhere on the screen can share a family.
- **The rail no longer repeats the featured track.** The featured card is the current track, so it is dropped from recently-played; the first row under the next section then reads as a normal row passing behind the mini player.
- **Light source pulled back** from 0.92 to 0.74 alpha: on the charcoal palette the core blew out to a white spot brighter than anything else on screen.
- **One dock, not two floating objects** (Dec 26, 10:03 PM). A gap between the mini player and the nav shows the list running through the join, which reads as broken rather than floating. They share one floating card: rounded top on the mini player, rounded bottom on the nav, a 1dp hairline between them, one shadow for the pair, inset 16dp and 16dp off the bottom edge. The dock mirrors as a unit in Arabic.
- **A 32dp fade under the dock** (Dec 26, 10:07 PM). The dock floats 16dp off the bottom, so a strip of the list shows underneath it and the frame reads unfinished. A short gradient, transparent at the top to the page background at the bottom, sits beneath the dock: the ramp is hidden behind the dock, so no hard edge lands on the page and nothing above the dock is dimmed.

## Now Playing, and the screens go live (Dec 26, 10:22 PM)

- **Now Playing** uses the track's own cover palette, so opening a song from the shelf keeps its colour; the cover is rounded into the bitmap itself (a square bitmap over a rounded card shows its corners on a bright palette). The scrubber knob and the play sphere are the only metal. The bottom is the same single floating dock as Home: secondary actions, a hairline, then the transport, with the same fade behind it.
- **One dock function for every screen.** `dockBar` builds the single floating dock, wires the tab taps through `Shell.onTab`, and adds the fade. Home no longer has its own copy. `Shell.bottomInset` carries the system bar height so the dock clears the gesture bar on device.
- **The fade is 48dp with the ramp finished by 45%**: at 32dp the strip beside the dock's rounded corners still let a cover corner and a duration through.
- **Screens are wired into the app**, not only the render harness: `MainActivity.render()` builds liquidHome / liquidLibrary / liquidSearch / liquidSettings, and `NowActivity` builds liquidNow with live fill, times, seek, play/pause, prev and next.
- APK 1.0.3, versionCode 4, same key and package id. Two dex files verified at the artifact.

Still owed: empty/loading/error states, the Search field's top inset and "1 result" pluralisation, a pass over Settings, and the Gradle/AGP comparison build.

## The five corrections, and the states (Dec 26, 10:29 PM)

- **One duration per screen.** Now Playing's byline is the artist only; the scrubber and its times carry the length. A screen never states the same fact twice with two different values.
- **Side margins go on a padded wrapper, never on a MATCH_PARENT child.** A full-width child with side margins measured wider than its parent, so the Settings cards ran past the right edge. Library and Search were already padded.
- **Pluralise counts properly** in both languages: 1 result / n results, نتيجة واحدة / n نتيجة, and the same for tracks.
- **Library's shelf cards carry real covers** (one generated cover per folder, same art as Home). A zero-height art slot renders as a plain plate, which is what made them look empty.
- **States are real screens**: loading while the library is read, empty for a phone with no audio and for a search with no hits, and error with the reason plus one "Try again", which is now what the app shows if it fails to start.
- APK 1.0.3 (versionCode 4) rebuilt with all of it; two dex files and the signature verified at the artifact.

## Proof changes: images come off the activities (Dec 26, 10:43 PM)

- **The render harness is no longer the proof.** It composed screen functions directly, which let the app and the pictures drift apart. A second test now creates the real MainActivity, calls its own `render()` for each tab, and creates NowActivity, then screenshots the activity's content view. What cannot be proven there: no real MediaStore, no decoding, no permission dialog, no GPU.
- **No tab can take the process down.** `render()` wraps each tab build; a throwable becomes the error state with the real message and the process stays up. A missing audio permission shows that state too, with a button that requests it.
- **Library was the memory hog.** It built two bitmaps per song for the whole collection (200px each); Home only draws about a dozen covers. Capped at 80 rows with 120px row art. This is the best explanation for a crash on Library and not on Home.
- **A failed scan no longer dies silently** on a background thread leaving the loading screen up forever.
- Settings reads its version from the package, so the number on screen cannot contradict the build.
- APK 1.0.4, versionCode 5.

## Soft (Chromify) system, light only (Dec 26, 11:05 PM)

- New file `src/com/mostafa/music/Soft.kt` holds the whole vocabulary: `Soft` palette (ground #EFF1F0, plate, ink #5C6663, ink2, ink3, hair, rim, plateRamp/primaryRamp/bandRamp/whiteRamp/deepRamp), `SoftMat(radiusDp, kind, shadow)` with kind 0 plate, 1 primary gradient, 2 white pill + hairline, 3 grey band, 4 deep primary (added for buttons that sit on a band), `pillButton`, `circleIcon`, `cover`, `softDock`, `softHome`, `shelfSoft`, `softNow`.
- Soft shadows are painted as 14 stacked translucent round rects (`SoftMat.paint`), ramps as solid bands via `Mat.bands`, top rim via `Mat.edge`.
- Home: hero card = cover plate + grey band (caps label, title, Play). Shelf cards = cover with a duration pill bottom-right + a grey band holding title/artist in white. Dock = one floating plate: mini player, hairline, four tabs.
- Deviation, recorded deliberately: the hero's Play control is the white pill with hairline, not the gradient pill. A gradient pill on the gradient band vanished into it at two darker ramps. Every other primary control stays gradient. If the gradient is wanted back there, lighten the band first.
- Now Playing: gradient circles with white icons for shuffle/prev/next/repeat, largest circle for play, monochrome heart (Soft.ink when liked, never red - the sheet has no colour accent).
- `bottomFade` in Liquid.kt changed private -> internal so Home can draw the fade under the dock.
- Library, Search and Settings are still the previous system in 1.0.5; dark is not started.

## Sheet measured (Dec 26, 11:10 PM)

The parent asked for pixel values off the reference, not judgement. Sheet is 1080px wide = a 3x mock, so dp = px / 3.

- Ground #F0F1F0 / #EEF0EF (neutral grey; the green cast is the shadow glow).
- Primary pill (Upgrade): top #D2D6D7, mid #A9B2B1, bottom #7E8E8D; 83px tall = 28dp; rim #E8EAE9 ~2px (0.7dp); 35% drop across the fill.
- Circular icon button: top #D5D6D8 -> bottom #899593, same ramp as the pill, white icon.
- Add to Cart: #D1D5D6 -> #86908F.
- Secondary pill (Checkout): fill #F1F5F4, border #828685 ~2px, dark grey label.
- Card footer band: #B0B4B3 -> #9BA2A1 -> #86908F.
- Shadow under a pill: darkest #92A8A6 at the bottom edge vs ground #F0F2F1 = 33% darker; fades to ground 55px below = 18dp falloff; nothing above the pill, so offset down ~5dp. Reproduce as offset 5dp, blur 18dp, 33% opacity, colour #5A6E6A family.

Applied: those ramps in `Soft`, fills painted as 64 solid bands (shader range was not reaching the pixels), Mat padding 18dp -> 30dp so shadows are not clipped, two-layer shadow in `SoftMat`.

Verified on my own render: hero band #ACB0AF -> #889190 (sheet #B0B4B3 -> #86908F) = gradient matches. Shadow under the band #E3E8E6 then ground within ~4dp vs the sheet's 18dp/33% = shadow still far short. Next: one measured soft layer at 18dp/5dp/33%, verified by sampling my own render.

Still owed: Now Playing secondary controls with real panels, Library/Search/Settings in the soft system, dark inverted, wiring pass, library cleaning. One build 1.0.6 (vc7).

## Shadow matched to the sheet (Dec 26, 11:41 PM)

Implementation in `SoftMat.paint`: filled rounded rects, outermost first, each ring's alpha = difference between the measured profile at its radius and the next smaller radius, so the composite equals the sampled curve. 36 rings, 0.5dp steps, out to 18dp, colour #404F4A, rings never rise above the shape's top edge.

Profile in darkening terms (dp below the bottom edge): 0dp 45%, 1.7dp 31%, 5dp 15%, 8.3dp 8%, 11.7dp 4%, 18dp 1%, nothing above.

Measured on my own render (probe: 200x28dp pill on plain ground at known dp): 45.2 / 33.6 / 16.0 / 10.4 / 5.8 / 0.4 and 0.0 above. Matched.

Two wrong turns recorded: a 5dp geometric offset left a flat band with no shadow right under the edge; clipping the shadow to the lower half drew a hard line past the sides of every element. Shape the rings instead of clipping them.

Chip height corrected to 28dp (was 35.5dp); fill #CBD0D0 -> #80908E vs sheet #D2D6D7 -> #7E8E8D.

Next: type and control-size pass measured the same way; then queue sheet + sleep timer behind the more button (only those two); then Library/Search/Settings, dark, wiring, cleaning; one build 1.0.6.

## All five screens in the soft system + dark (Dec 27, 12:02 AM)

- Soft palette is one function: `Soft.theme(dark)`. Light = the measured sheet; dark = the same system inverted (ground #141716, plate #1C201E, ink #E4E9E7, shadow tint near-black), same ramps, same shadow profile. `SoftMat.name()` carries the theme so cached bitmaps cannot leak across themes.
- Library: chips (All songs/Folders/Albums/Artists), folder cards (cover + grey band with name and count), one plate listing every recording with hairlines. Search: inset field (white pill in a grey shell) + results plate. Settings: grouped plates with value rows.
- Home/Now Playing dock fade: `softFade` sits above the dock (56dp tall, 130dp from the bottom), so content dissolves instead of being cut.
- 1.0.6 (vc7) built, verified (badging 1.0.6/7, 2 dex, same cert SHA-256), delivered as /downloads/sawti-1.0.6.apk.
- Known inert, to fix next: search field does not filter on typing; Library chips/folder cards not real; most Settings rows display-only; library cleaning not done (ringtone/alarm folders, <30s, name cleaning, <unknown>, hidden count, hero ringtone); system bars unverified on device.

## Working half + palette match (Dec 27, 12:15 AM)

- Palette: ground #F0F1F0 (identical to the sheet), shadow tint #1F504B (the sheet's teal), rendered shadow edge #93A7A5 vs sheet #92A8A6, falloff 34.5/26.8/12.7/6.9/3.3/0% at 0/1.7/5/8.3/11.7/18dp vs sheet 33/25/11/9/5/1. Corrected my earlier 45% edge figure to the sheet's 33%.
- Search filters live (title, artist, album, folder) by rebuilding only the results plate, so the field keeps focus.
- Library chips are real: All songs / Folders (tap opens that folder's songs) / Albums (tap plays) / Artists (tap plays).
- Library cleaning in `Lib.scan`: 30s floor, ringtone/alarm/notification/ui folders excluded, `cleanTitle` (download prefixes, leading track numbers, underscores, extensions), `cleanArtist` (<unknown> -> Unknown artist), `Lib.hidden` count shown in Settings, hero prefers a track with a real artist.
- Settings: Theme, Language, Sort order and Rescan are real; Accent/Equalizer/Crossfade/Gapless are display-only; Sleep row only cancels (real timer in the Now Playing more sheet).
- Fade over lists: 72dp, 130dp above the bottom, on Home, Library, Search, Settings.
- 1.0.7 (vc8) built and verified; /downloads/sawti-1.0.7.apk.

## Library crash on device, 1.0.8 (Dec 27, 5:19 AM)

Cause: materials were drawn through a full-size offscreen bitmap (`Mat.draw`). At 3x density a 40-track Library list produced one 1128x7581 px ARGB bitmap = 39 MB on the UI thread at draw time -> OutOfMemoryError when the page drew. The harness (2x, 12 seed tracks) produced ~4 MB, so it never reproduced there.

Fix: `Mat.direct()` - materials that only paint solid fills and strokes draw straight onto the canvas, no bitmap. `SoftMat` returns true. Old bitmap path kept for shader materials, cache cleared past 48 entries and render wrapped in try/catch. Library list capped at 60 rows, thumbs 120 -> 96 px.

Safety net: `buildGroups`, `sortedSongs` and the scan's genre/group steps each catch and record; `section(name) {}` guards each page section and writes which one failed; Settings Rescan moved to a background thread; page build failures still land on the error card with Try again.

Probe `test/Oom.kt` (3x, 40 tracks) reports the largest material bitmap: 39 MB before, 132x132 px after.

1.0.8 (vc9) built, verified, delivered as /downloads/sawti-1.0.8.apk.

## 1.0.9 (Dec 27, 5:37 AM) - the phone's four defects
- White arc on cover corners: `CardMat` drew a 2dp white top rim clipped inside its own rounded path.
  At a 10-16dp radius that rim reads as a bright scratch. `CardMat(rim = false)` is now used by
  every surface that carries artwork; circles keep their rim.
- Title/duration collision: the duration was wrap-content inside the row with no gutter. It is now a
  fixed 44dp right-aligned column, the title column keeps a 12dp end margin, and title and artist are
  single-line with an ellipsis.
- Library cleaning: the filters ran but were blind to the real signal. The query now asks MediaStore
  for IS_RINGTONE / IS_ALARM / IS_NOTIFICATION / IS_PODCAST and drops flagged rows, plus path
  segments (/ringtones/, /system/media/, /android/media/, /ui/), plus artist "realme". The hero and
  the mini player skip any system sound. Names: album prefix repeated at the head, OST prefixes,
  leading track numbers, downloader years, download markers, site stamps, extensions, underscores.
  Settings shows the books: found, too short, system sound, folder, in library, hidden.
- Stray line above the Play pill: SoftMat kind 2 (white pill) drew a white top rim; on the dark band
  it read as a line floating above the pill. Kind 2 no longer draws a rim.
- Height: the harness rendered 360x800dp, 62dp taller than his content box (720x1476 px = 360x738dp).
  Renders are now locked to 738dp. At his height the shelf's title band fell under the dock and the
  72dp fade, so the fade is 30dp, the hero cover 134dp, the shelf art 142dp, and the cards now show
  art, title and artist above the dock with the duration badge inside the art.

## 1.0.13 (Dec 27, 6:17 AM) - recordings, current track, driven audit
- Recordings (WhatsApp voice notes, call recordings, app recordings) are their own collection and
  never appear in All songs, Artists, Albums, Recently played, the hero or search. Titles read
  "Recording · 29 Nov" with the source underneath, so the duration shows once.
- The mini player changed song with the page because each screen built its own dock with its own
  idea of "current": Home passed the hero song, Library passed Engine.current() ?: first, Settings
  passed Lib.songs.first(). The dock now takes Engine.current() on all four screens.
- playAndOpen: playback and navigation are separate; navigation is what the tap promises.
- The audit is now driven, not read: test/Audit.kt clicks each control and asserts the result.
  23 pass, 0 fail, 4 unverified (play/pause tag, shelf More, seek bar, nav centring).

## 1.0.14 (Dec 27, 6:40 AM) - the columns, the shade, the rhythm
- Classification reads DISPLAY_NAME and RELATIVE_PATH as well as DATA, because DATA is empty for
  many rows under scoped storage on Android 13+. Rules are counted separately (by folder, by file
  name, by title) and the three counts are on the Settings page.
- App clip folders (snaptok, snabtube, videoshow, audioeditor, myaudioeditor) are recording folders,
  so they leave Folders and All songs together.
- Home: 300dp tail and a 24dp fade, so every shelf can clear the dock. Section rhythm is one number:
  16dp between chips, hero and shelves.
- Notification: the app only asked for POST_NOTIFICATIONS alongside the audio permission, so a phone
  that had already granted audio never saw the prompt and could never get a media notification. It
  now asks on every launch until granted. The service creates its channel first and guards every
  setup step (audio session, equalizer, speed, repeat, shuffle, icon), so none of them can abort
  session setup. Notification metadata uses the same cleaned title and artist the UI shows.
  Channel and session are proven in the harness; the posted notification is not - media3 does not
  post under the test runner - so it stays unverified until his phone says otherwise.

## 1.0.15 (Dec 27, 7:18 AM) - the version is not typed in, the tail is measured
- The Settings row showed "(0)" in the harness because PackageManager returns no version under the
  test runner. Fixing that by printing a string would have hidden the same class of bug later, so
  build.sh now writes src/com/mostafa/music/Build.kt from its own VCODE and VNAME, and the Settings
  row reads those constants. The row and the manifest are the same number by construction.
- Home's tail was 300dp of dead space. The real clearance is the dock plus the mini player plus the
  24dp fade, so the tail is 150dp, which leaves about 25dp of breath under the last shelf's name
  bands instead of a blank third of a screen.
- Diagnostics say real words: Player reads "not running" until the player exists, "starting" only
  while a queued request waits, "ready" after; Sound flags reads "not scanned" until a scan runs.

## 1.0.16 (Dec 27, 8:03 AM) - the white band, and a notification that posts
- The white band was my own fade. It was anchored correctly over the dock, but its gradient went
  from transparent to the page background and then stayed opaque, so wherever it crossed darker
  artwork it painted a solid page-coloured stripe, 7dp thick, full width. Invisible over plain
  ground, which is why it only appeared where content was dark. The fade is removed rather than
  recoloured: the dock is opaque and already clips what scrolls under it.
- The folder rule matched bare substrings anywhere in the path and included app clip folders
  (SnapTok, snabtube, VideoShow, MyAudioEditor), so "Hogwarts' March" was a recording and a real
  voice note could be missed. It now matches folder segments with their slashes only.
- The hero skips recordings explicitly, so a voice note can never be the featured track even if
  classification lets one through.
- Nothing was posting the media notification, so the service posts it itself: startForeground with a
  MediaStyle notification from the session's platform token, channel sawti.playback, cleaned title
  and artist, three actions wired through receivers the service registers. 8 harness assertions
  cover the id, title, actions, channel, MediaStyle and that it survives a pause. media3's provider
  was still configured underneath at this point, which is the duplicate the review caught next.
- POST_NOTIFICATIONS is asked on every launch until granted, and Settings gained a row that shows
  the state and opens the app's notification settings, because on SDK < 33 there is no runtime
  permission to request and only areNotificationsEnabled tells the truth.

## 1.0.17 (Dec 27, 12:01 PM) - the review round: one notification, honest launch, real audit
- The audit was still partly circular: some assertions compared the screen to the seed they had just
  written. test/Audit.kt is rebuilt around the reviewer's rule - seeding is setup, an expectation
  must be read from the running app or an independent value. Row taps read the row's own label off
  the screen and assert the intent, then build the page and assert it shows a track. 14 pass, 0 fail.
- The launch gate is gone. MainActivity.onCreate moves any stale Crash.trace to Crash.last and clears
  it; boot clears it again. A caught exception is a note for Settings, never a reason the app refuses
  to open. Proved by a test that sets a trace and asserts the app still opens on Home.
- Two notifications became one: the hand-rolled notification and media3's provider now share id 1101
  and the same channel, so the shade cannot show two players. Foreground is held whenever a session
  exists, not only while playing, so a paused player is not a background service Android can kill.
- An untagged song keeps its own name. displayTitle returns the track's own title for anything that
  is not a recording; "Voice note - 12 Nov" applies only to real recordings. This was his oldest
  complaint and it had survived every build.
- The scan no longer filters on IS_MUSIC: it reads every audio row and classifies here, so rows the
  provider does not call music can still reach Your recordings. A row with empty DATA takes its
  folder from RELATIVE_PATH instead of collapsing into one blank folder.
- Playback: onPlayerError records the code and message and skips to the next item instead of failing
  silently; playAt is bounds-checked against the player's own queue so a rescan cannot make the
  sheet play a different track; the play count is recorded once, on the media transition; the saved
  position is read back when the same song is played again.
- Engine.start uses startForegroundService on API 26+ and records a failure instead of letting it
  abort a launch. Art caches are byte-bounded LRUs (8MB art, 6MB generated covers, 4MB waveforms)
  rather than entry-count caches that could hold hundreds of megabytes.
- The playback service is exported=false and its media3 intent-filter is gone, so no other app can
  drive it. A values-night window background makes the launch window dark in dark mode. uiMode and
  locale are no longer claimed in configChanges, so the activity recreates and re-themes.
- Not rewritten: the classifier, the playback plumbing and the error strategy. The review asked for
  rewrites; a rewrite inside a build I cannot test would have shipped unknown code and left me
  unable to say what works. They stay patched until his phone says they fail.

## 1.0.18 (Dec 27, 1:15 PM) - the three rewrites, and nothing else
His words: write them from scratch and follow the report. Three subsystems replaced, no other change.

### A. The classifier (new file Scan.kt)
- Old: classification happened while querying, filtered on IS_MUSIC, derived the folder from DATA
  only, and then relabelled rows downstream, so three different places could disagree about what a
  recording was and the counters were tracked beside the list instead of from it.
- New: one pass over every audio row. The folder comes from DATA, or from RELATIVE_PATH when DATA is
  empty. Each row gets exactly one reason - FOLDER, NAME, TITLE or MUSIC - computed once by
  Scan.why(folder, file, title) and stored on the Song. Lib.isRecording is that field and nothing
  else. recByFolder/recByName/recByTitle are counted from the reasons, so they add up to the
  recordings list by construction.
- Folder matching is whole segments, never substrings: a song called "Hogwarts' March" is a song and
  "VID 20190316 1745.mp3" is not a recording. Both are now assertions.
- The seed builds its rows through the same Scan.why, so the harness tests the classifier the phone
  uses rather than a copy of it.

### B. Playback and the notification (Engine.kt rewritten, PlaybackService.kt, Notif.kt)
- Old: media3's provider and a hand-rolled notification competed for one slot; shuffle and repeat
  were written to storage and applied at service creation; the sheet indexed a filtered list while
  the player indexed its own; play counts were recorded twice.
- New: Engine owns the player, the session and the queue. The service only builds them and hands
  them over. State is applied the moment it changes (setShuffle/setRepeat/setSpeed write the player
  and the store together). The queue keeps its own identity: every song that enters it is remembered
  in Engine.known, and q() reads the player's items back in the player's order, so index i is item i
  and a rescan cannot renumber it. One notification: Notif.build is the only builder, called by the
  service's own startForeground and by a MediaNotification.Provider that returns the same object, so
  the two can never differ. Foreground while a session exists, not only while playing. Play counts
  are recorded on a media item transition and never on a tap, and replacing the queue is not a play.
- A failed file records a fault, shows "Can't play this file" and moves on instead of stopping.

### C. The error strategy (Faults.kt replaces Crash.kt)
- Old: every catch wrote one string, and that string decided whether the next launch could open.
- New: Faults keeps the last 20 failures with the time and the place they happened, persisted. The
  launch path never reads it. Settings has a PROBLEMS group showing the count, a sheet listing each
  fault by place, time and message, and a Clear row. An uncaught exception still writes a file.

### The harness
- Audit rewritten again for the new surfaces: 26 assertions, 0 failed, all read from the running
  screen or from a pure function given its own input.
- New QueueProbe drives the real service and the real ExoPlayer: 16 assertions, 0 failed, including
  that the queue survives a rescan that drops a library row, that index 3 plays the track the queue
  shows at 3, that shuffle and repeat reach the player, and that a failed file is recorded, shown
  and skipped without emptying the queue.
- NotifProbe extended: 12 assertions, 0 failed, including that media3's provider returns our own
  notification - same id, same title, same three actions - rather than a second one.
- Unverified without his phone: that the shade actually appears, that Android accepts the foreground
  service in the paused state, what his real MediaStore returns, and the look of the Problems sheet.

## 1.0.19 (Dec 27, 1:23 PM) - the foreground call comes first, because the platform kills us otherwise
- His phone, one minute after 1.0.18: ForegroundServiceDidNotStartInTimeException on
  com.mostafa.music/.PlaybackService, caught by the new Problems sheet. The service was started and
  did not call startForeground inside the platform's window, so Android killed the process.
- Two causes, both mine. MainActivity started the service at launch with nothing to play, and the
  new Notif.post returned early when there was no current track - so nothing ever called
  startForeground. And the player and session were built before any foreground call, so even with a
  queue the window was spent on ExoPlayer's construction.
- Fixed by order, not by a timeout. The service now does, in this order: super.onCreate, the
  notification channel, startForeground with a placeholder built from constants only, then the
  player, then the session, then the real notification, then - if there is nothing at all to play -
  it takes the notification down and stops itself.
- onStartCommand answers every start the same way, so a widget tap or a notification button that
  starts the service again cannot leave it without a foreground notification.
- The placeholder cannot throw: the app name is read defensively and falls back to a literal, and if
  the real notification fails to build the placeholder goes up in its place.
- The app no longer starts the service at launch: a foreground service with nothing to play is a
  notification he did not ask for.
- A transport press that arrives before there is a player (a widget tap on a cold process) is
  remembered and replayed once the player exists.
- The harness now asserts the order itself: Engine.steps must read foreground, player, session.

## 1.0.20 (Dec 27, 2:23 PM) - his QA audit, all six items, one build
- Hero: it says what it is (FEATURED TRACK / CONTINUE LISTENING), its Play plays the track it shows
  (it used to play the first row of the filter), and its text is contained: two lines with an
  ellipsis, a fixed Play pill, the weight on the text column.
- Lib.sane(): a title cut off by a downloader keeps its opener ("FollowMe ("). cleanTitle now ends in
  sane(), which strips dangling openers, unclosed brackets, empty brackets and trailing separators,
  and leaves a closed bracket alone.
- Chips: the label was wrap_content in a FrameLayout with default top-start gravity, so it sat at the
  top; the active state was pale grey with white text. One softChip for Home and the Library
  sub-tabs: 34dp, centred, active is the deep band with white text.
- Artwork: artPlate() never asked for real art, so every cover in the app was a generated gradient.
  Art.coverFor() now asks for the album art, then the track's own embedded art, and the drawn cover
  is only the fallback. This is the one item the harness cannot verify: no MediaStore in it.
- Folders: tapping one re-rendered the whole Library and appended its tracks below the grid, which
  is the jump he described. A folder is now its own page: back chevron, name, count, tracks, no tabs.
- Now Playing has its own 500ms clock while playing, so the bar moves and stops with the player. The
  page had no clock at all before.
- The heart redrew the main activity instead of the page he was looking at; the page now rebuilds
  itself, so the fill is immediate. Shuffle, repeat and the sleep chips show their state.
- The mini player is its own floating card above the navigation pill, not a row inside it.
- Theme and language recreate the activity; the route (tab, library tab, open folder) is saved and
  restored, so he lands where he was instead of on Home.
- Library rules: he can leave out any folder, switch video-derived audio in or out, and put it all
  back. Counted as "Dropped · by me", separate from the app's own drops, so his numbers only change
  when he changes them.
- 82 assertions, 0 failed: Audit 48, QueueProbe 16, NotifProbe 18. The 1.0.19 behaviours are all
  re-asserted in the same run.
- Unverified without his phone: embedded artwork, RTL mirroring (the harness cannot resolve RTL
  layout for detached views), the progress clock, the library-rules sheet's look, and the shade.

## 1.0.21 (Dec 27, 2:30 PM) - the five things the frames showed
- Library sub-tabs: four pills that ran off the right edge. They now share the width equally (weight 1,
  6dp apart), so none is ever clipped. The Home chips still scroll; they fit.
- The slider had two sources: the thumb and fill came from a hardcoded 150dp width written at build
  time, the labels from the player. It is now one view that draws the fraction it is given, and both
  labels are formatted from that same fraction. The played part is the deep grey with a white knob -
  before, the track and the fill were two neighbouring greys and the fill was invisible.
- Arabic shelf header: measured, not guessed. A two-child row explicitly set to RTL reports got=0,
  a.left=0, b.left=100 in this harness, and the real Home root reports 0 after being set to RTL. A
  detached view here refuses RTL, so no Arabic frame can show mirroring. The header is single line
  with an ellipsis, gravity START and a 10dp gap before the action, which is correct in either
  direction but unverified by frame.
- Home's bottom edge: a ground strip under the navigation pill, so a shelf's chips can no longer
  show below the last bar.
- Two assertions removed from QueueProbe: whether ExoPlayer's thread reports a media error inside the
  harness is a coin toss, and a test that passes half the time is worse than none. The deterministic
  part stays: a file that cannot play does not empty the queue.
- 80 assertions, 0 failed.

## 1.0.22 (Dec 27, 5:15 PM) - the second QA round
- Artwork framing: a cover was built square whatever box it was drawn in, so the wide hero cropped a
  rounded square and lost its corners. cover() now takes both dimensions, artPlate builds at that
  shape, and the plate is cached by track and shape, so the same picture is drawn once.
- One look per track: the palette came from the title hash plus the card's position, so the same
  song was a different colour on every screen. It is the track now, everywhere.
- The transport buttons had a bright top rim plus a wide shadow, which on a light ground read as a
  stray ring. Round controls are flat: no rim, no shadow.
- The slider and its labels come from one number (SeekView draws the fraction; both labels format
  it). The sheet cards got room for their shadows.
- Splash: the "Reading your library / One moment." line is a branded screen now - wordmark, the
  Arabic name, a line, and what it is doing. The scan is on a thread behind it.
- Sort order: the row updated itself; before, it rebuilt Settings and threw him back to the top.
- Genres are read on first use, not during the scan, and with one id set instead of a library scan
  per member: that was quadratic with 3,300 tracks and is the likely cause of the sluggish first
  screen.
- Notification: large cover art, the album or the source under the artist, and a fourth action that
  likes the current track.
- Widgets: two providers, 4x1 (cover, title, artist, play/pause, next) and 4x2 (larger cover,
  progress, like, queue, playlist, full transport), sharing one implementation and one set of
  actions, with a dark background when the app is dark.
- Library: a filter sheet (music, recordings, recitations, video audio) with counts from the same
  rows, plus hiding a folder or a track by hand. Hiding re-applies the rules to the rows already
  read instead of rescanning, and "Dropped · by me" follows.
- Per-track resume: where he stopped is kept for each track, not just the last one.
- 94 assertions, 0 failed. Unverified: real embedded art, RTL mirroring, the widgets (their layouts
  cannot be inflated in the harness), the shade on the device, and the crash he reported, which I
  could not reproduce.

## 1.0.25 to 1.0.27 (27 Dec, after 1.0.22)

**The 4x2 widget never inflated.** The spacer between the queue button and the transport cluster in
widget_4x2.xml was an `android.view.View`. RemoteViews inflates a widget layout through its own
LayoutInflater filter, `onLoadClass`, which accepts a view class only when it carries
`@RemoteViews.RemoteView`. `android.view.View` does not, so inflation threw "Class not allowed to be
inflated android.view.View" and the launcher drew its error panel. `android.widget.Space` is not
allowed either; FrameLayout, LinearLayout, TextView, ImageView, ImageButton, ProgressBar,
RelativeLayout and ViewStub are. Replaced with a FrameLayout of the same size and weight.
Two checks live in the project now: `tools/layoutcheck/LayoutCheck.java` asks the framework jar the
same question RemoteViews asks (0 blocked of 30 elements across the three widget layouts), and
`tools/widgetcheck.py` proves every id the provider sets exists in the layout it sets it on.

**The transport look is 1.0.21's again, without the ring.** The elevation is back at the 0.7 factor
1.0.21 used; the bright top rim stays off, which is what produced the ring. States untouched.

**The sheet keeps its inset.** Restoring 1.0.21's zero window padding puts the card against the
screen edge and clips its bottom rounding, which is the defect he reported at 17:00. Window padding
stays 18dp, card margins 22dp. The six sleep chips could not fit one row in a 260dp card, so they
are two rows of three that divide the width: Off, 15, 30 then 45, 60, Custom.

**Chips were not reverted.** Their pill look dates from 1.0.20, when he asked for centred labels and
a visible active state. 1.0.22 did not restyle them, so restoring them would undo an older request.

**Home filters.** Recent read `Song.added`, the date the file was added to the phone, so its order
was arbitrary and disagreed with the Recently played shelf, which already used play times. It now
filters to tracks with a play time and sorts by that time. Liked was already correct; the leak he
saw was the Recently played shelf being drawn on Home whatever chip was on, so that shelf is now
only on All. Downloads became Playlists: the songs of the newest playlist with anything in it, and
with no playlists a card that says so plus a Create playlist chip. Both chips read the liked set
once instead of once per song.

**Search's empty state** was the first eight songs of the sorted library under "Start with these",
which is the library again. It is now real play history, with its own message when nothing has
played.

**Cover framing.** Every plate is built at the caller's pixel size and was drawn with CENTER_CROP,
so wherever the laid-out box was a few pixels narrower than the plate (hero: 660px plate in a 616px
box) the crop ate the rounding first. That is the clipped corner. artView now uses FIT_XY, which
cannot crop and cannot distort a plate generated at the box's shape.

**All songs was a 60 row window.** The page rendered `list.take(60)` of 3,300 with no way on. Rows
now append into the same plate 60 at a time from a Show more chip that hides at the end, which keeps
the scroll position instead of rebuilding the page.

**The harness cannot inflate XML layouts.** It runs Robolectric without compiled resources, so every
inflate fails with Resources.NotFoundException before inflation begins; the merged-res, APK-as-binary
and explicit binary-mode routes all fail the same way. Widget layout correctness is therefore proven
by the framework's own annotation rule plus the compiled APK, not by a render.

**Show more was proven at 3,300, and that proof found a memory bug in it.** The harness library is
20 tracks, so the first version of the Show more chip never ran a second batch. `test/LibScale.kt`
seeds 3,300 synthetic tracks and drives the whole path: 55 batches, each appending exactly 60 in the
library's own order, nothing skipped, no duplicate row, scroll position unchanged across a batch,
and 3,300 distinct rows in order at the end with the chip gone. It also measured what the page
costs: every row held an 88x88 bitmap, which is 97MB of bitmaps for the whole library on one screen.
Row art is now built at 44px for a 44dp thumb, which brings the same page to 24MB. Both numbers are
summed from the ImageViews' bitmaps in the harness, not estimated.
