

package com.kamimusic.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.view.ViewGroup

data class Track(
    val title: String,
    val artist: String,
    val uri: Uri
)

class MainActivity : Activity() {

    private val songs = mutableListOf<Track>()
    private var player: MediaPlayer? = null
    private var currentIndex = -1

    private lateinit var songList: LinearLayout
    private lateinit var nowPlaying: TextView
    private lateinit var playButton: Button

    private val audioPermission: String
        get() = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(12, 12, 12)
        window.navigationBarColor = Color.rgb(12, 12, 12)

        createScreen()

        if (checkSelfPermission(audioPermission) ==
            PackageManager.PERMISSION_GRANTED) {
            loadSongs()
        } else {
            requestPermissions(arrayOf(audioPermission), 100)
        }
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 16)
            setBackgroundColor(Color.rgb(12, 12, 12))
        }

        val heading = TextView(this).apply {
            text = "KAMI MUSIC"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Your music. Your world."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        nowPlaying = TextView(this).apply {
            text = "Choose a song to play"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 25, 8, 15)
        }

        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        val previousButton = Button(this).apply {
            text = "Previous"
            setOnClickListener { playSong(currentIndex - 1) }
        }

        playButton = Button(this).apply {
            text = "Play"
            setOnClickListener { togglePlayback() }
        }

        val nextButton = Button(this).apply {
            text = "Next"
            setOnClickListener { playSong(currentIndex + 1) }
        }

        controls.addView(previousButton)
        controls.addView(playButton)
        controls.addView(nextButton)

        val libraryTitle = TextView(this).apply {
            text = "YOUR LIBRARY"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 12)
        }

        songList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this)
        scroll.addView(songList)

        root.addView(heading)
        root.addView(subtitle)
        root.addView(nowPlaying)
        root.addView(controls)
        root.addView(libraryTitle)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun loadSongs() {
        songs.clear()

        val collection =
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )

        contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->

            val idColumn =
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn =
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn =
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn) ?: "Unknown"
                val artist = cursor.getString(artistColumn) ?: "Unknown artist"

                val uri = Uri.withAppendedPath(collection, id.toString())

                songs.add(Track(title, artist, uri))
            }
        }

        showSongs()
    }

    private fun showSongs() {
        songList.removeAllViews()

        if (songs.isEmpty()) {
            val empty = TextView(this).apply {
                text = "No music found on your device."
                textSize = 16f
                setTextColor(Color.LTGRAY)
                setPadding(8, 16, 8, 16)
            }
            songList.addView(empty)
            return
        }

        songs.forEachIndexed { index, track ->
            val item = TextView(this).apply {
                text = "♫  ${track.title}\n     ${track.artist}"
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(12, 16, 12, 16)
                setOnClickListener { playSong(index) }
            }

            songList.addView(item)
        }
    }

    private fun playSong(index: Int) {
        if (index !in songs.indices) return

        try {
            player?.release()
            player = null

            currentIndex = index
            val track = songs[index]

            player = MediaPlayer.create(this, track.uri)

            if (player == null) {
                Toast.makeText(
                    this,
                    "Unable to play this song",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            player?.setOnCompletionListener {
                playSong(currentIndex + 1)
            }

            player?.start()

            nowPlaying.text = "Now Playing: ${track.title}"
            playButton.text = "Pause"

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Playback error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun togglePlayback() {
        val musicPlayer = player

        if (musicPlayer == null) {
            if (songs.isNotEmpty()) playSong(0)
            return
        }

        if (musicPlayer.isPlaying) {
            musicPlayer.pause()
            playButton.text = "Play"
        } else {
            musicPlayer.start()
            playButton.text = "Pause"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadSongs()
        } else {
            Toast.makeText(
                this,
                "Music permission is required to scan songs.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
