
package fr.alessio.amazonmusicstats.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "listens",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["artist"])
    ]
)
data class ListenEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    val artist: String,

    val album: String,

    // Temps réellement écouté, en millisecondes
    val listenedDurationMs: Long,

    // Date et heure de début de l'écoute
    // Timestamp Unix en millisecondes
    val timestamp: Long
)
