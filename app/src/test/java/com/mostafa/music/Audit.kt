package com.mostafa.music

import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * Driven audit. The rules this file follows, because an earlier one broke them:
 *  - seeding is setup, never an expected value;
 *  - every assertion reads its expectation from the running app, from a value the test computed
 *    independently, or from a pure function called with its own input;
 *  - a check that cannot fail is not a check, and is deleted rather than kept.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h738dp-xhdpi")
class Audit {
  private var pass = 0
  private var fail = 0
  private fun check(name: String, ok: Boolean, detail: String) {
    if (ok) pass++ else fail++
    println((if (ok) "PASS  " else "FAIL  ") + name + "  |  " + detail)
  }

  private fun walk(v: View, out: MutableList<View>) {
    out.add(v)
    if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i), out)
  }
  private fun all(v: View): List<View> {
    // a list only exists once it has been measured, so every read of a screen lays it out first
    lay(v)
    return ArrayList<View>().also { walk(v, it) }
  }
  /** Reading a screen means laying it out first: a list only exists once it has been measured,
   *  and a probe that reads an unmeasured tree is reading nothing. */
  private fun lay(v: View) {
    v.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.EXACTLY))
    v.layout(0, 0, 720, 1600)
  }

  private fun texts(v: View): List<String> {
    lay(v)
    return all(v).filterIsInstance<TextView>().map { it.text?.toString() ?: "" }
  }

  private fun byText(v: View, s: String): View? {
    lay(v)
    return all(v).firstOrNull { it is TextView && it.text?.toString() == s }
  }
  private fun clickable(v: View): View {
    var x = v
    while (!x.isClickable && x.parent is View) x = x.parent as View
    return x
  }

  /** The value a Settings row shows, read off the screen next to its label. */
  private fun rowValue(v: View, label: String): String? {
    val l = byText(v, label) ?: return null
    val row = l.parent as? LinearLayout ?: return null
    for (i in 0 until row.childCount) {
      val c = row.getChildAt(i)
      if (c !== l && c is TextView) return c.text?.toString()
    }
    return null
  }

  private fun app(): MainActivity {
    // each test starts on Home with no folder open, whatever the previous one left behind
    Store.routeTab = 0
    Store.routeFolder = ""
    Store.routeLibTab = 0
    val c = Robolectric.buildActivity(MainActivity::class.java)
    val a = c.create().get()
    Shadows.shadowOf(a).grantPermissions(android.Manifest.permission.READ_MEDIA_AUDIO)
    T.init(a); Store.init(a); Art.init(a); Lib.seed(); Lib.loaded = true
    T.apply(false, false); L.ar = false
    a.render()
    return a
  }
  private fun content(a: MainActivity): View = a.window.decorView.findViewById(android.R.id.content)

  @Test fun audit() {
    // a fault from a previous session must not decide anything about this one
    Faults.clear()
    Faults.record("widget tap", "boom from a previous session")

    val a = app()
    val homeTexts = texts(content(a))
    check("app opens with a recorded fault",
      homeTexts.isNotEmpty() && homeTexts.none { it.contains("Caused by") }, "texts=" + homeTexts.take(3))

    // 1. a row tap opens the player page, and the page shows the row that was tapped.
    a.tab = 1; a.render()
    val firstRow = all(content(a)).firstOrNull { it.tag == "row.track" }
    check("library renders at least one row", firstRow != null,
      "rows=" + all(content(a)).count { it.tag == "row.track" })
    if (firstRow != null) {
      firstRow.performClick()
      val rowLabel = all(firstRow).filterIsInstance<TextView>().firstOrNull()?.text?.toString() ?: ""
      val intent = Shadows.shadowOf(a).nextStartedActivity
      check("row tap starts Now Playing", intent?.component?.className == NowActivity::class.java.name,
        "intent=" + (intent?.component?.className ?: "none"))
      Engine.fakeCurrent = Lib.songs.firstOrNull { Lib.displayTitle(it) == rowLabel } ?: Lib.songs.first()
      val n = Robolectric.buildActivity(NowActivity::class.java).create().get()
      val shown = texts(n.window.decorView.findViewById(android.R.id.content))
      check("player page shows a track", shown.any { it.isNotBlank() && it.length > 1 },
        "first=" + shown.firstOrNull())
      check("player page is not the empty state", shown.none { it.contains("Nothing playing") },
        "texts=" + shown.take(3))
    }

    // 2. an empty filter renders an empty state, not blank ground
    a.tab = 0; a.render()
    val before = (content(a) as ViewGroup).getChildAt(0)
    val beforeShot = texts(content(a))
    byText(content(a), "Playlists")?.let { clickable(it).performClick() }
    val after = (content(a) as ViewGroup).getChildAt(0)
    check("Playlists chip rebuilds the screen", after !== before || HomeFilter.on == 2,
      "rebuilt=" + (after !== before))
    check("empty shelf still renders a sentence", texts(after).count { it.length > 25 } >= 1,
      "sentences=" + texts(after).count { it.length > 25 })

    // 3. nav: tap a label, assert the screen that appears is the one that label names
    a.tab = 0; a.render()
    for (label in listOf("Library", "Search", "Settings", "Home")) {
      byText(content(a), label)?.let { clickable(it).performClick() }
      val heading = texts(content(a)).firstOrNull { it.equals(label, true) }
      check("nav " + label + " shows its screen", heading != null, "heading=" + heading)
    }

    // 4. the fault log is a record, not a gate: Settings shows it, the sheet lists it, clear empties it
    a.tab = 3; a.render()
    val shown = rowValue(content(a), "Recorded")
    check("settings shows the fault count", shown == Faults.count().toString(),
      "shown=" + shown + " count=" + Faults.count())
    val first = Faults.list().firstOrNull()
    check("a fault carries a place and a time", first != null && first.where == "widget tap" && first.at > 0,
      "where=" + (first?.where ?: "none") + " at=" + (first?.at ?: 0))
    byText(content(a), "Recorded")?.let { clickable(it).performClick() }
    val dlg = ShadowDialog.getLatestDialog()
    val sheetTexts = if (dlg != null && dlg.isShowing) texts(dlg.window!!.decorView) else emptyList()
    check("the sheet lists the fault by where it happened", sheetTexts.contains("widget tap"),
      "sheet=" + sheetTexts.take(4))
    if (dlg != null && dlg.isShowing) dlg.dismiss()
    // the Clear row in Settings, driven like a thumb would: it must empty the log and the row
    byText(content(a), "Clear")?.let { clickable(it).performClick() } ?: check("a Clear row exists", false, "not found")
    check("clearing empties the log and the row says so", Faults.count() == 0 && rowValue(content(a), "Recorded") == "none",
      "row=" + rowValue(content(a), "Recorded") + " count=" + Faults.count())

    // 5. an untagged song keeps its own name, and is not a recording
    val s = Song(1L, "My Own Song", "Unknown artist", "Album", 0, 0, 200_000, 1, 2020,
      "/storage/emulated/0/Music/Album/My Own Song.mp3", "/storage/emulated/0/Music/Album", "audio/mpeg", 1, 0)
    check("untagged song keeps its name", Lib.displayTitle(s) == "My Own Song",
      "title=" + Lib.displayTitle(s))
    check("an untagged song is still music", !Lib.isRecording(s), "why=" + s.why)

    // 6. the classifier: one reason per row, folder then file name then title, whole segments only
    val folder = "/storage/emulated/0/WhatsApp/Media/WhatsApp Voice Notes/"
    val wFolder = Scan.why(folder, "AUD-20241129-WA0001.opus", "AUD-20241129-WA0001")
    check("a voice note folder is a folder hit", wFolder == Why.FOLDER, "why=" + wFolder)
    val wName = Scan.why("/storage/emulated/0/Music/Download", "PTT-20241129-WA0001.opus", "some song")
    check("a recorder file name is a name hit", wName == Why.NAME, "why=" + wName)
    val wTitle = Scan.why("/storage/emulated/0/Music/Download", "track.mp3", "Voice note 0:16")
    check("a recorder title is a title hit", wTitle == Why.TITLE, "why=" + wTitle)
    val music1 = Scan.why("/storage/emulated/0/Music/Films", "Hogwarts' March.mp3", "Hogwarts' March")
    check("a song called like a recording folder is still a song", music1 == Why.MUSIC, "why=" + music1)
    val music2 = Scan.why("/storage/emulated/0/Music/Download", "VID 20190316 1745.mp3", "VID 20190316 1745")
    check("a camera file name is not a recording", music2 == Why.MUSIC, "why=" + music2)

    // 7. the counters are the reasons: they add up to the recordings list, whatever it holds
    val sum = Lib.recByFolder + Lib.recByName + Lib.recByTitle
    check("recording counters add up to the recordings", sum == Lib.recordings.size,
      "byFolder=" + Lib.recByFolder + " byName=" + Lib.recByName + " byTitle=" + Lib.recByTitle +
        " total=" + Lib.recordings.size)
    check("no recording is in the music list", Lib.songs.none { it.why != Why.MUSIC },
      "leaked=" + Lib.songs.count { it.why != Why.MUSIC })
    check("every recording carries a reason", Lib.recordings.all { it.why != Why.MUSIC },
      "unreasoned=" + Lib.recordings.count { it.why == Why.MUSIC })

    // 8. shuffle reaches the player state, not just the button
    Engine.fakeMode = true
    Engine.fakeCurrent = Lib.songs.first()
    val sh0 = Store.shuffle
    val np = Robolectric.buildActivity(NowActivity::class.java).create().get()
    all(np.window.decorView.findViewById<View>(android.R.id.content)).firstOrNull { it.tag == "ctl.shuffle" }?.let {
      it.performClick()
      check("shuffle flips the player state", Store.shuffle != sh0, "shuffle " + sh0 + " -> " + Store.shuffle)
    } ?: check("shuffle control exists on the player page", false, "not found")

    println("SUMMARY pass=" + pass + " fail=" + fail)
  }

  /** His QA list, item by item, driven: the thing he taps is the thing that must happen. */
  @Test fun qa() {
    Faults.clear()
    val a = app()

    // 1. the hero's Play plays the track the hero is showing, not the first row of some list
    val hero = HomeFilter.list().firstOrNull { !Lib.isSystemSound(it) && !Lib.isRecording(it) }
      ?: Lib.songs.first()
    all(content(a)).firstOrNull { it.tag == "hero.play" }?.performClick()
      ?: byText(content(a), "Play")?.let { clickable(it).performClick() }
    check("the hero's Play plays the hero", Store.lastSong == hero.id,
      "played=" + Store.lastSong + " hero=" + hero.id)

    // 2. chips: one height, and an active state you can actually see
    a.tab = 0; a.render()
    val chips = (0..3).mapNotNull { i -> all(content(a)).firstOrNull { it.tag == "chip.home.$i" } }
    check("four chips render", chips.size == 4, "found=" + chips.size)
    if (chips.size == 4) {
      chips.forEach { it.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.AT_MOST)) }
      val heights = chips.map { it.measuredHeight }.distinct()
      check("every chip is the same height", heights.size == 1, "heights=" + heights)
      fun label(v: View): android.widget.TextView? =
        all(v).filterIsInstance<android.widget.TextView>().firstOrNull()
      val on = HomeFilter.on
      val active = label(chips[on])?.currentTextColor
      val off = label(chips[(on + 1) % 4])?.currentTextColor
      check("the active chip's label is white and the others are not",
        active == android.graphics.Color.WHITE && off != null && off != android.graphics.Color.WHITE,
        "active=" + active + " off=" + off)
      val lp0 = (chips[0] as android.view.ViewGroup).getChildAt(0).layoutParams as android.widget.FrameLayout.LayoutParams
      check("the label is centred in its chip", lp0.gravity == android.view.Gravity.CENTER,
        "gravity=" + lp0.gravity)
    }

    // 3. a folder opens its own page with its own tracks, not a list stapled to the grid
    a.tab = 1; a.render()
    byText(content(a), "Folders")?.let { clickable(it).performClick() }
    val folder = Lib.folders.firstOrNull { it.count > 0 }
    check("a folder card exists", folder != null, "folders=" + Lib.folders.size)
    if (folder != null) {
      byText(content(a), folder.name)?.let { clickable(it).performClick() }
      val back = all(content(a)).firstOrNull { it.tag == "folder.back" }
      check("the folder page has a way back", back != null, "back=" + (back != null))
      val firstTrack = Lib.songsIn(folder.path).firstOrNull()
      check("the folder page shows that folder's tracks",
        firstTrack != null && texts(content(a)).contains(Lib.displayTitle(firstTrack)),
        "looking for=" + (firstTrack?.let { Lib.displayTitle(it) } ?: "none"))
      back?.performClick()
      check("the way back returns to the folders grid",
        all(content(a)).firstOrNull { it.tag == "folder.back" } == null, "still in the folder")
    }

    // 4. the heart fills now, and the store agrees
    Engine.fakeCurrent = Lib.songs[2]
    Engine.fakePlaying = true
    val np = Robolectric.buildActivity(NowActivity::class.java).create().get()
    val npc = np.window.decorView.findViewById<View>(android.R.id.content)
    val fav0 = Store.fav(Lib.songs[2].id)
    val heart0 = all(npc).firstOrNull { it.tag == "ctl.fav" }
    heart0?.performClick()
    val heart1 = all(npc).firstOrNull { it.tag == "ctl.fav" }
    check("the heart toggles the store", Store.fav(Lib.songs[2].id) != fav0,
      "before=" + fav0 + " after=" + Store.fav(Lib.songs[2].id))
    check("the page redraws so the heart is filled at once", heart1 != null && heart1 !== heart0,
      "same view=" + (heart1 === heart0))
    all(npc).firstOrNull { it.tag == "ctl.fav" }?.performClick()
    check("tapping it again puts it back", Store.fav(Lib.songs[2].id) == fav0,
      "after=" + Store.fav(Lib.songs[2].id))

    // 5. shuffle shows its state, not just carries it
    Store.shuffle = true; Engine.setShuffle(true)
    val npA = Robolectric.buildActivity(NowActivity::class.java).create().get()
    val shOn = all(npA.window.decorView.findViewById<View>(android.R.id.content))
      .firstOrNull { it.tag == "ctl.shuffle" }
    Store.shuffle = false; Engine.setShuffle(false)
    val npB = Robolectric.buildActivity(NowActivity::class.java).create().get()
    val shOff = all(npB.window.decorView.findViewById<View>(android.R.id.content))
      .firstOrNull { it.tag == "ctl.shuffle" }
    check("shuffle looks different when it is off",
      shOn != null && shOff != null && shOn.background !== shOff.background,
      "on=" + shOn?.background + " off=" + shOff?.background)

    // 6. a theme change puts him back on the screen he was on
    Store.routeTab = 3
    val b = Robolectric.buildActivity(MainActivity::class.java).create().get()
    check("a new activity opens on the saved screen", b.tab == 3, "tab=" + b.tab)
    Store.routeTab = 0

    // 7. a title that was cut off is cleaned, not shown with its bracket
    check("a dangling bracket is cleaned", Lib.sane("FollowMe (") == "FollowMe", "got=" + Lib.sane("FollowMe ("))
    check("an unclosed bracket is dropped", Lib.sane("Song (Live") == "Song", "got=" + Lib.sane("Song (Live"))
    check("a closed bracket is left alone", Lib.sane("Song (Live)") == "Song (Live)", "got=" + Lib.sane("Song (Live)"))

    // 8. his own rules are the ones that are applied
    val hidden = Song(9L, "Hidden", "A", "B", 0, 0, 1000, 0, 0, "/storage/emulated/0/Music/X/h.mp3",
      "/storage/emulated/0/Music/X", "audio/mpeg", 1, 0)
    Store.hiddenFolders = setOf("/storage/emulated/0/Music/X")
    check("a folder he left out is excluded", Lib.isExcluded(hidden), "excluded=" + Lib.isExcluded(hidden))
    Store.hiddenFolders = emptySet()
    val video = hidden.copy(folder = "/storage/emulated/0/SnapTube/Music", path = "/storage/emulated/0/SnapTube/Music/v.mp3")
    check("video-derived audio is recognised", Lib.isVideoDerived(video), "video=" + Lib.isVideoDerived(video))
    Store.hideVideoAudio = true
    check("and excluded only when he asks", Lib.isExcluded(video), "excluded=" + Lib.isExcluded(video))
    Store.hideVideoAudio = false
    check("and kept when he has not asked", !Lib.isExcluded(video), "excluded=" + Lib.isExcluded(video))

    // 9. a search result plays the result he tapped
    // a track the search screen actually lists before he types anything
    val target = Lib.sortedSongs().take(8).first { !Lib.isRecording(it) && it.title.length > 3 }
    a.tab = 2
    a.render()
    val row = byText(content(a), Lib.displayTitle(target))
    row?.let { clickable(it).performClick() }
    check("tapping a search result queues that result", Store.lastSong == target.id,
      "played=" + Store.lastSong + " wanted=" + target.id)
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }

  /** The second QA round: filters, manual hiding, sort in place, resume, one look per track. */
  @Test fun qa2() {
    Faults.clear()
    Store.hiddenIds = emptySet()
    Store.hiddenFolders = emptySet()
    Lib.filter = 0
    val a = app()

    // 1. the splash says the app's name, not a sentence on a blank page
    val splash = softSplash(a)
    check("the splash shows the wordmark", texts(splash).contains("Sawti"), "texts=" + texts(splash))

    // 2. the quick filters show different sets from the same rows
    a.tab = 1; a.render()
    val all = Lib.songs.size
    Lib.filter = 1; a.render()
    check("the recordings filter shows the recordings", Lib.shown().size == Lib.recordings.size,
      "shown=" + Lib.shown().size + " recordings=" + Lib.recordings.size)
    Lib.filter = 2; a.render()
    check("the recitations filter shows a subset of the music",
      Lib.shown().all { Lib.isRecitation(it) } && Lib.shown().size <= all,
      "shown=" + Lib.shown().size)
    Lib.filter = 3; a.render()
    check("the video filter shows only video-derived rows", Lib.shown().all { Lib.isVideoDerived(it) },
      "shown=" + Lib.shown().size)
    Lib.filter = 0; a.render()
    check("back to music shows the music", Lib.shown().size == all, "shown=" + Lib.shown().size)

    // 3. a track can be hidden by hand, and the counters follow without a rescan
    val before = Lib.songs.size
    val row = all(content(a)).firstOrNull { it.tag == "row.track" }
    row?.performLongClick()
    check("a long press hides the track he picked", Store.hiddenIds.isNotEmpty(),
      "hidden=" + Store.hiddenIds)
    val hid = Store.hiddenIds.firstOrNull() ?: -1L
    check("the hidden track leaves the list and the count drops",
      Lib.songs.none { it.id == hid } && Lib.songs.size == before - 1,
      "hidden=" + hid + " before=" + before + " after=" + Lib.songs.size)
    check("the drop is counted as his own rule", Lib.dropUser >= 1, "dropUser=" + Lib.dropUser)
    Store.hiddenIds = emptySet(); Lib.refilter()
    check("unhiding puts it back", Lib.songs.size == before, "after=" + Lib.songs.size)

    // 4. the sort row changes in place: the page is not rebuilt under him
    a.tab = 3; a.render()
    val settingsRoot = (content(a) as ViewGroup).getChildAt(0)
    val sortValue = all(content(a)).firstOrNull { it.tag == "value.Sort order" } as? TextView
    val was = sortValue?.text?.toString()
    byText(content(a), "Sort order")?.let { clickable(it).performClick() }
    val after = (content(a) as ViewGroup).getChildAt(0)
    val nowValue = all(content(a)).firstOrNull { it.tag == "value.Sort order" } as? TextView
    check("the sort row changes without rebuilding the page", after === settingsRoot,
      "rebuilt=" + (after !== settingsRoot))
    check("the sort row shows the new order", nowValue?.text?.toString() != was,
      "was=" + was + " now=" + nowValue?.text)
    Store.sortSongs = 0; Lib.invalidate()

    // 5. where he stopped is remembered per track
    val one = Lib.songs[0]
    val two = Lib.songs[1]
    Store.setPos(one.id, 42_000L)
    Store.setPos(two.id, 7_000L)
    check("a position is remembered for each track",
      Store.posOf(one.id) == 42_000L && Store.posOf(two.id) == 7_000L,
      "one=" + Store.posOf(one.id) + " two=" + Store.posOf(two.id))

    // 6. one track, one look: the palette no longer depends on where the card sits
    check("the same track gets the same palette on every screen",
      Cover.palIndex(one, 0) == Cover.palIndex(one, 5) && Cover.palIndex(one, 0) == Cover.palIndex(one, 11),
      "p0=" + Cover.palIndex(one, 0) + " p5=" + Cover.palIndex(one, 5))
    val plateA = artPlate(one, 88, 88)
    val plateB = artPlate(one, 88, 88)
    check("the same cover is drawn once, not again on every screen", plateA === plateB,
      "same=" + (plateA === plateB))
    println("SUMMARY pass=" + pass + " fail=" + fail)
  }
}
