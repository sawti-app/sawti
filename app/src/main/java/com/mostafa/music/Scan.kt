package com.mostafa.music

import android.content.Context
import android.provider.MediaStore
import java.util.Locale

/**
 * Why a row is what it is. Decided once, in the scan, and carried on the row itself, so the list,
 * the counters, the player and the notification all read the same answer instead of recomputing it.
 */
enum class Why { MUSIC, FOLDER, NAME, TITLE }

/**
 * The library classifier. One pass over every audio row the provider will give us.
 *
 * The rules, in the order they are applied:
 *  1. a row shorter than three seconds is not a track;
 *  2. a row the provider flags as ringtone, alarm, notification or podcast is a system sound;
 *  3. a row inside a ringtone, alarm, notification or ui folder is a system sound;
 *  4. a row by Realme's own jingle is a system sound;
 *  5. everything left gets exactly one reason: folder, then file name, then title.
 *
 * Folder matching is on whole path segments, never on substrings, so a track called
 * "Hogwarts' March" in a music folder is a track and a file called "VID 20190316 1745" is not a
 * recording because of its name. A row whose DATA column is empty takes its folder from
 * RELATIVE_PATH, so it can never collapse into one blank folder.
 */
object Scan {
  const val MIN_DUR = 3000L

  /** Folder names that mean "recordings live here". Compared against whole segments, lowercased. */
  val RECORDING_FOLDERS = listOf(
    "whatsapp voice notes", "whatsapp audio", "voice notes", "call recordings", "callrecordings",
    "call recording", "sound recordings", "recordings", "recorder"
  )

  /** File names that are a recorder's own output rather than a title. */
  private val REC_NAME = Regex(
    "(?i)^(voice note|voice message|new recording|recording\\b|ptt[-_]|aud[-_]\\d|audio[-_]\\d|" +
      "call record|whatsapp (audio|voice)|\\d{8}_\\d{6})"
  )

  private val HIDDEN_SEG = listOf("/ringtones/", "/notifications/", "/alarms/", "/ui/",
    "/system/media/", "/.ringtones/", "/rtttl/")
  private val HIDDEN_DIRS = setOf("ringtones", "ringtones_sim", "notifications", "alarms", "ui",
    "alarm", "rtttl")

  fun isRecordingFolder(folder: String): Boolean {
    if (folder.isEmpty()) return false
    for (seg in folder.split('/')) {
      if (RECORDING_FOLDERS.contains(seg.trim().lowercase(Locale.ROOT))) return true
    }
    return false
  }

  fun isRecordingName(name: String): Boolean =
    name.isNotEmpty() && REC_NAME.containsMatchIn(name.trim())

  /** Exactly one reason per row: folder, then file name, then title. */
  fun why(folder: String, name: String, title: String): Why = when {
    isRecordingFolder(folder) -> Why.FOLDER
    isRecordingName(name) -> Why.NAME
    isRecordingName(title) -> Why.TITLE
    else -> Why.MUSIC
  }

  fun isHiddenFolder(folder: String): Boolean {
    if (folder.isEmpty()) return false
    val low = folder.lowercase(Locale.ROOT)
    if (HIDDEN_SEG.any { low.contains(it) }) return true
    val dir = low.substringAfterLast('/')
    return HIDDEN_DIRS.contains(dir)
  }

  /** What the scan produced: the rows, and the books that explain where the rest went. */
  class Result(
    val rows: List<Song>,
    val seen: Int,
    val short: Int,
    val system: Int,
    val hiddenFolder: Int,
    val flagCols: Int
  )

  /**
   * Read every audio row once. Throws when the provider cannot be read at all, so the caller can
   * record the failure instead of showing an empty library.
   */
  fun run(c: Context): Result {
    val cols = arrayOf(
      MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
      MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.ARTIST_ID,
      MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.TRACK, MediaStore.Audio.Media.YEAR,
      MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.MIME_TYPE, MediaStore.Audio.Media.SIZE,
      MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.DISPLAY_NAME,
      MediaStore.Audio.Media.RELATIVE_PATH, MediaStore.Audio.Media.IS_RINGTONE,
      MediaStore.Audio.Media.IS_ALARM, MediaStore.Audio.Media.IS_NOTIFICATION,
      MediaStore.Audio.Media.IS_PODCAST
    )
    val out = ArrayList<Song>(1024)
    var seen = 0
    var short = 0
    var system = 0
    var hiddenFolder = 0
    var flagCols = -1

    val cursor = c.contentResolver.query(
      MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols, null, null, null
    ) ?: throw IllegalStateException("the audio provider returned no cursor")

    cursor.use { cur ->
      val iId = cur.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
      val iTitle = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
      val iArt = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
      val iAlb = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
      val iAlbId = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
      val iArtId = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
      val iDur = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
      val iTrk = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
      val iYear = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
      val iData = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
      val iMime = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
      val iSize = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
      val iAdded = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
      // not every provider offers these, so ask for them without OrThrow
      val iName = cur.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
      val iRel = cur.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
      val iVol = if (android.os.Build.VERSION.SDK_INT >= 29) cur.getColumnIndex("volume_name") else -1
      val iRing = cur.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
      val iAlarm = cur.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
      val iNotif = cur.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
      val iPod = cur.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
      flagCols = listOf(iRing, iAlarm, iNotif, iPod).count { it >= 0 }

      while (cur.moveToNext()) {
        seen++
        val dur = cur.getLong(iDur)
        if (dur < MIN_DUR) { short++; continue }
        if ((iRing >= 0 && cur.getInt(iRing) != 0) || (iAlarm >= 0 && cur.getInt(iAlarm) != 0) ||
          (iNotif >= 0 && cur.getInt(iNotif) != 0) || (iPod >= 0 && cur.getInt(iPod) != 0)
        ) { system++; continue }

        val data = cur.getString(iData) ?: ""
        val rel = if (iRel >= 0) (cur.getString(iRel) ?: "") else ""
        val name = if (iName >= 0) (cur.getString(iName) ?: "") else ""
        // DATA is empty for many rows under scoped storage, and RELATIVE_PATH is relative to the
        // volume it came from: an SD card is not /storage/emulated/0, so the root is asked for
        // rather than assumed, and when it cannot be known the path stays relative instead of
        // pointing at a folder that does not exist.
        val volName = if (iVol >= 0) cur.getString(iVol) else null
        val path = if (data.isNotEmpty()) data else {
          val tail = rel.trim('/') + (if (name.isEmpty()) "" else (if (rel.isBlank()) "" else "/") + name)
          val root = volumeRoot(volName)
          if (root != null) root.trimEnd('/') + "/" + tail else tail
        }
        val folder = path.substringBeforeLast('/', "")
        if (isHiddenFolder(folder)) { hiddenFolder++; continue }

        val album = Lib.cleanAlbum(cur.getString(iAlb))
        val title = Lib.cleanTitle(cur.getString(iTitle) ?: "", path, album)
        val artist = Lib.cleanArtist(cur.getString(iArt))
        if (Lib.isSystemSound(path, artist, title)) { system++; continue }

        val file = name.ifEmpty { path.substringAfterLast('/') }
        out.add(
          Song(
            cur.getLong(iId), title, artist, album, cur.getLong(iAlbId), cur.getLong(iArtId),
            dur, cur.getInt(iTrk) % 1000, cur.getInt(iYear), path, folder,
            cur.getString(iMime) ?: "", cur.getLong(iSize), cur.getLong(iAdded) * 1000L,
            why(folder, file, title)
          )
        )
      }
    }
    return Result(out, seen, short, system, hiddenFolder, flagCols)
  }
}

/**
 * Where a volume actually lives. Scoped storage reports RELATIVE_PATH without a root, and guessing
 * /storage/emulated/0 for a card in the SD slot puts every folder on that card in the wrong place.
 * Null means "not known", and the caller then keeps the path relative instead of inventing one.
 */
internal fun volumeRoot(volumeName: String?): String? {
  val v = volumeName ?: return null
  return try {
    if (android.os.Build.VERSION.SDK_INT >= 30) {
      val sm = T.ctx.getSystemService(android.os.storage.StorageManager::class.java)
      sm?.storageVolumes?.firstOrNull { vol ->
        vol.uuid.equals(v, ignoreCase = true) || (v == "external_primary" && vol.isPrimary)
      }?.directory?.absolutePath
    } else if (v == "external_primary" || v == "external") {
      android.os.Environment.getExternalStorageDirectory()?.absolutePath
    } else null
  } catch (t: Throwable) {
    Faults.record("volume path", t)
    null
  }
}
