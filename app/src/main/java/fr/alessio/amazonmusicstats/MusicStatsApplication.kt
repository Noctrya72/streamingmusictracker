
package fr.alessio.amazonmusicstats

import android.app.Application
import fr.alessio.amazonmusicstats.data.local.AppDatabase

class MusicStatsApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

}
