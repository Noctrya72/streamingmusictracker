
package fr.alessio.amazonmusicstats.service

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.Log

import fr.alessio.amazonmusicstats.MusicStatsApplication
import fr.alessio.amazonmusicstats.data.local.ListenEntity

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AmazonMusicTrackerService : NotificationListenerService() {

    companion object {
        private const val TAG = "AmazonMusicTracker"
        private const val AMAZON_PACKAGE = "com.amazon.mp3"
        private const val MIN_LISTENING_MS = 30_000L
    }

    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var sessionManager: MediaSessionManager

    private var currentController: MediaController? = null

    private var currentMetadata: TrackMetadata? = null

    private var listeningStartTimestamp: Long? = null

    private var accumulatedListeningMs = 0L

    private var playingSinceElapsed: Long? = null

    private data class TrackMetadata(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long
    )

    private val sessionListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->

            mainHandler.post {
                updateActiveSession(controllers.orEmpty())
            }
        }

    private val controllerCallback =
        object : MediaController.Callback() {

            override fun onMetadataChanged(
                metadata: MediaMetadata?
            ) {
                handleMetadataChanged(metadata)
            }

            override fun onPlaybackStateChanged(
                state: PlaybackState?
            ) {
                handlePlaybackStateChanged(state)
            }

            override fun onSessionDestroyed() {
                finishCurrentListen()
                currentController = null
            }
        }

    // ==========================================
    // SERVICE LIFECYCLE
    // ==========================================

    override fun onListenerConnected() {
        super.onListenerConnected()

        Log.i(TAG, "Notification listener connected")

        sessionManager =
            getSystemService(MEDIA_SESSION_SERVICE)
                    as MediaSessionManager

        try {
            sessionManager.addOnActiveSessionsChangedListener(
                sessionListener,
                ComponentName(
                    this,
                    AmazonMusicTrackerService::class.java
                ),
                mainHandler
            )

            updateActiveSession(
                sessionManager.getActiveSessions(
                    ComponentName(
                        this,
                        AmazonMusicTrackerService::class.java
                    )
                )
            )

        } catch (e: SecurityException) {
            Log.e(TAG, "Media session permission unavailable", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()

        finishCurrentListen()

        currentController?.unregisterCallback(controllerCallback)
        currentController = null

        Log.w(TAG, "Notification listener disconnected")
    }

    override fun onDestroy() {
        finishCurrentListen()

        currentController?.unregisterCallback(controllerCallback)

        if (::sessionManager.isInitialized) {
            try {
                sessionManager.removeOnActiveSessionsChangedListener(
                    sessionListener
                )
            } catch (e: Exception) {
                Log.e(TAG, "Could not remove session listener", e)
            }
        }

        serviceScope.cancel()

        super.onDestroy()
    }

    // ==========================================
    // ACTIVE MEDIA SESSION
    // ==========================================

    private fun updateActiveSession(
        controllers: List<MediaController>
    ) {
        val amazonControllers = controllers.filter {
            it.packageName == AMAZON_PACKAGE
        }

        val selectedController =
            amazonControllers.firstOrNull {
                it.playbackState?.state ==
                        PlaybackState.STATE_PLAYING
            } ?: amazonControllers.firstOrNull()

        if (selectedController == null) {
            finishCurrentListen()

            currentController?.unregisterCallback(controllerCallback)
            currentController = null

            return
        }

        if (currentController?.sessionToken ==
            selectedController.sessionToken
        ) {
            return
        }

        finishCurrentListen()

        currentController?.unregisterCallback(controllerCallback)

        currentController = selectedController

        selectedController.registerCallback(
            controllerCallback,
            mainHandler
        )

        handleMetadataChanged(selectedController.metadata)

        handlePlaybackStateChanged(
            selectedController.playbackState
        )

        Log.i(TAG, "Amazon Music session detected")
    }

    // ==========================================
    // METADATA
    // ==========================================

    private fun handleMetadataChanged(
        metadata: MediaMetadata?
    ) {
        if (currentController?.packageName != AMAZON_PACKAGE) {
            return
        }

        if (metadata == null) {
            return
        }

        val title = metadata.getString(
            MediaMetadata.METADATA_KEY_TITLE
        )?.takeIf { it.isNotBlank() } ?: return

        val artist = metadata.getString(
            MediaMetadata.METADATA_KEY_ARTIST
        )?.takeIf { it.isNotBlank() } ?: "Artiste inconnu"

        val album = metadata.getString(
            MediaMetadata.METADATA_KEY_ALBUM
        )?.takeIf { it.isNotBlank() } ?: "Album inconnu"

        val duration = metadata.getLong(
            MediaMetadata.METADATA_KEY_DURATION
        ).coerceAtLeast(0L)

        val newMetadata = TrackMetadata(
            title = title,
            artist = artist,
            album = album,
            durationMs = duration
        )

        val previous = currentMetadata

        if (previous != null &&
            previous.title == newMetadata.title &&
            previous.artist == newMetadata.artist &&
            previous.album == newMetadata.album
        ) {
            currentMetadata = newMetadata
            return
        }

        // Le morceau précédent est terminé.
        finishCurrentListen()

        currentMetadata = newMetadata

        Log.i(
            TAG,
            "New track: $title - $artist"
        )

        // Si la lecture est déjà active,
        // démarrer le chronomètre du nouveau morceau.
        if (currentController?.playbackState?.state ==
            PlaybackState.STATE_PLAYING
        ) {
            startPlaying()
        }
    }

    // ==========================================
    // PLAYBACK STATE
    // ==========================================


    private fun handlePlaybackStateChanged(
        state: PlaybackState?
    ) {
        if (currentController?.packageName != AMAZON_PACKAGE) {
            return
        }

        when (state?.state) {

            PlaybackState.STATE_PLAYING -> {
                startPlaying()
            }

            PlaybackState.STATE_PAUSED,
            PlaybackState.STATE_BUFFERING,
            PlaybackState.STATE_CONNECTING -> {
                // Suspendre le chronomètre sans terminer
                // la session d'écoute.
                stopPlaying()
            }

            PlaybackState.STATE_STOPPED,
            PlaybackState.STATE_NONE,
            PlaybackState.STATE_ERROR -> {
                // Ici, la session est réellement terminée.
                finishCurrentListen()
            }

            else -> {
                stopPlaying()
            }
        }
    }

    // ==========================================
    // CHRONOMETER
    // ==========================================

    private fun startPlaying() {

        if (currentMetadata == null) {
            return
        }

        if (playingSinceElapsed != null) {
            return
        }

        if (listeningStartTimestamp == null) {
            listeningStartTimestamp =
                System.currentTimeMillis()
        }

        playingSinceElapsed =
            SystemClock.elapsedRealtime()

        Log.d(TAG, "Listening started")
    }

    private fun stopPlaying() {

        val start = playingSinceElapsed ?: return

        val elapsed =
            SystemClock.elapsedRealtime() - start

        accumulatedListeningMs += elapsed.coerceAtLeast(0L)

        playingSinceElapsed = null

        Log.d(
            TAG,
            "Listening duration: $accumulatedListeningMs ms"
        )
    }

    // ==========================================
    // FINALIZE AND SAVE
    // ==========================================

    private fun finishCurrentListen() {

        stopPlaying()

        val metadata = currentMetadata
        val timestamp = listeningStartTimestamp
        val listenedMs = accumulatedListeningMs

        // Réinitialiser immédiatement pour éviter
        // les doubles enregistrements.
        currentMetadata = null
        listeningStartTimestamp = null
        accumulatedListeningMs = 0L
        playingSinceElapsed = null

        if (metadata == null || timestamp == null) {
            return
        }

        if (listenedMs <= 0L) {
            return
        }

        // Validation : 30 secondes OU plus de 50 %
        val validByTime =
            listenedMs >= MIN_LISTENING_MS

        val validByPercentage =
            metadata.durationMs > 0L &&
                    listenedMs > metadata.durationMs / 2L

        if (!validByTime && !validByPercentage) {

            Log.d(
                TAG,
                "Track ignored: insufficient listening time"
            )

            return
        }

        val listen = ListenEntity(
            title = metadata.title,
            artist = metadata.artist,
            album = metadata.album,
            listenedDurationMs = listenedMs,
            timestamp = timestamp
        )

        serviceScope.launch {

            try {
                val dao = (
                        application as MusicStatsApplication
                        ).database.listenDao()

                dao.insertListen(listen)

                Log.i(
                    TAG,
                    "Track saved: ${metadata.title}"
                )

            } catch (e: Exception) {

                Log.e(
                    TAG,
                    "Failed to save listening session",
                    e
                )
            }
        }
    }
}
