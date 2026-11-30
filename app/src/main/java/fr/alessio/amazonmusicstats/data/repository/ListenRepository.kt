
package fr.alessio.amazonmusicstats.data.repository

import fr.alessio.amazonmusicstats.data.local.ListenDao
import fr.alessio.amazonmusicstats.data.local.ListenEntity

class ListenRepository(
    private val listenDao: ListenDao
) {

    suspend fun insertListen(listen: ListenEntity): Long {
        return listenDao.insertListen(listen)
    }

    fun observeAllListens() =
        listenDao.observeAllListens()

    fun observeListensInPeriod(
        fromTimestamp: Long,
        toTimestamp: Long,
        limit: Int = 50
    ) = listenDao.observeListensInPeriod(
        fromTimestamp,
        toTimestamp,
        limit
    )

    fun observeTotalListeningTime(
        fromTimestamp: Long,
        toTimestamp: Long
    ) = listenDao.observeTotalListeningTime(
        fromTimestamp,
        toTimestamp
    )

    fun observeListenCount(
        fromTimestamp: Long,
        toTimestamp: Long
    ) = listenDao.observeListenCount(
        fromTimestamp,
        toTimestamp
    )

    fun observeTopArtists(
        fromTimestamp: Long,
        toTimestamp: Long
    ) = listenDao.observeTopArtists(
        fromTimestamp,
        toTimestamp
    )

    fun observeTopTracks(
        fromTimestamp: Long,
        toTimestamp: Long
    ) = listenDao.observeTopTracks(
        fromTimestamp,
        toTimestamp
    )

    fun observeUniqueArtistCount() =
        listenDao.observeUniqueArtistCount()

    fun observeUniqueTrackCount() =
        listenDao.observeUniqueTrackCount()
}
