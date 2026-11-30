
package fr.alessio.amazonmusicstats.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ArtistListeningStat(
    val artist: String,
    val totalDurationMs: Long,
    val playCount: Int
)

data class TrackListeningStat(
    val title: String,
    val artist: String,
    val totalDurationMs: Long,
    val playCount: Int
)

@Dao
interface ListenDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertListen(listen: ListenEntity): Long

    @Query("""
        SELECT * FROM listens
        ORDER BY timestamp DESC
    """)
    fun observeAllListens(): Flow<List<ListenEntity>>

    @Query("""
        SELECT * FROM listens
        WHERE timestamp >= :fromTimestamp
          AND timestamp < :toTimestamp
        ORDER BY timestamp DESC
        LIMIT :limit
    """)
    fun observeListensInPeriod(
        fromTimestamp: Long,
        toTimestamp: Long,
        limit: Int = 50
    ): Flow<List<ListenEntity>>

    @Query("""
        SELECT COALESCE(SUM(listenedDurationMs), 0)
        FROM listens
        WHERE timestamp >= :fromTimestamp
          AND timestamp < :toTimestamp
    """)
    fun observeTotalListeningTime(
        fromTimestamp: Long,
        toTimestamp: Long
    ): Flow<Long>

    @Query("""
        SELECT COUNT(*) FROM listens
        WHERE timestamp >= :fromTimestamp
          AND timestamp < :toTimestamp
    """)
    fun observeListenCount(
        fromTimestamp: Long,
        toTimestamp: Long
    ): Flow<Int>

    @Query("""
        SELECT artist,
               SUM(listenedDurationMs) AS totalDurationMs,
               COUNT(*) AS playCount
        FROM listens
        WHERE timestamp >= :fromTimestamp
          AND timestamp < :toTimestamp
        GROUP BY artist
        ORDER BY totalDurationMs DESC
        LIMIT 5
    """)
    fun observeTopArtists(
        fromTimestamp: Long,
        toTimestamp: Long
    ): Flow<List<ArtistListeningStat>>

    @Query("""
        SELECT title,
               artist,
               SUM(listenedDurationMs) AS totalDurationMs,
               COUNT(*) AS playCount
        FROM listens
        WHERE timestamp >= :fromTimestamp
          AND timestamp < :toTimestamp
        GROUP BY title, artist
        ORDER BY totalDurationMs DESC
        LIMIT 5
    """)
    fun observeTopTracks(
        fromTimestamp: Long,
        toTimestamp: Long
    ): Flow<List<TrackListeningStat>>

    @Query("SELECT COUNT(DISTINCT artist) FROM listens")
    fun observeUniqueArtistCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT title) FROM listens")
    fun observeUniqueTrackCount(): Flow<Int>
}
