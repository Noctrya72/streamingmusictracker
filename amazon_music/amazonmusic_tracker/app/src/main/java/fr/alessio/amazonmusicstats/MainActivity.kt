
package fr.alessio.amazonmusicstats

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.alessio.amazonmusicstats.data.local.ArtistListeningStat
import fr.alessio.amazonmusicstats.data.local.ListenEntity
import fr.alessio.amazonmusicstats.data.local.TrackListeningStat
import fr.alessio.amazonmusicstats.data.repository.ListenRepository
import fr.alessio.amazonmusicstats.ui.theme.AmazonMusicStatsTheme
import fr.alessio.amazonmusicstats.viewmodel.DashboardViewModel
import fr.alessio.amazonmusicstats.viewmodel.DashboardViewModelFactory
import fr.alessio.amazonmusicstats.viewmodel.DashboardUiState
import fr.alessio.amazonmusicstats.viewmodel.ListeningPeriod
import java.time.LocalDate
import java.util.concurrent.TimeUnit

private val Background = Color(0xFF050505)
private val CardColor = Color(0xFF171717)
private val Turquoise = Color(0xFF20D5D8)
private val Purple = Color(0xFF922BE8)
private val SecondaryText = Color(0xFFAAAAAA)

private val AppColors = darkColorScheme(
    primary = Turquoise,
    secondary = Purple,
    background = Background,
    surface = CardColor,
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = (application as MusicStatsApplication).database
        val repository = ListenRepository(database.listenDao())
        val factory = DashboardViewModelFactory(repository)

        setContent {
            AmazonMusicStatsTheme {
                MaterialTheme(colorScheme = AppColors) {
                    val dashboardViewModel: DashboardViewModel = viewModel(
                        factory = factory
                    )

                    AmazonMusicStatsApp(
                        viewModel = dashboardViewModel,
                        onOpenSettings = {
                            startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            )
                        }
                    )
                }
            }
        }
    }
}

private enum class AppTab(val label: String, val symbol: String) {
    HOME("Accueil", "⌂"),
    ARTISTS("Artistes", "♫"),
    TRACKS("Titres", "♪"),
    HISTORY("Historique", "◷")
}

@Composable
fun AmazonMusicStatsApp(
    viewModel: DashboardViewModel,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember {
        mutableStateOf(AppTab.HOME)
    }

    val state by viewModel.dashboardState.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    val selectedDateLabel = remember(selectedDate, selectedPeriod) {
        viewModel.getPeriodLabel()
    }

    val canGoPrevious = viewModel.canGoPrevious()
    val canGoNext = viewModel.canGoNext()

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF101010),
                contentColor = Turquoise
            ) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Text(
                                text = tab.symbol,
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        label = {
                            Text(tab.label)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Turquoise,
                            selectedTextColor = Turquoise,
                            indicatorColor = Color(0xFF203638),
                            unselectedIconColor = SecondaryText,
                            unselectedTextColor = SecondaryText
                        )
                    )
                }
            }
        }
    ) { padding ->

        when (selectedTab) {

            AppTab.HOME -> HomeScreen(
                state = state,
                selectedPeriod = selectedPeriod,
                onPeriodSelected = viewModel::selectPeriod,
                selectedDateLabel = selectedDateLabel,
                canGoPrevious = canGoPrevious,
                canGoNext = canGoNext,
                onPrevious = viewModel::previousPeriod,
                onNext = viewModel::nextPeriod,
                onOpenSettings = onOpenSettings,
                onNavigate = { selectedTab = it },
                modifier = Modifier.padding(padding)
            )

            AppTab.ARTISTS -> ArtistsScreen(
                artists = state.topArtists,
                modifier = Modifier.padding(padding)
            )

            AppTab.TRACKS -> TracksScreen(
                tracks = state.topTracks,
                modifier = Modifier.padding(padding)
            )

            AppTab.HISTORY -> HistoryScreen(
                listens = state.recentListens,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun HomeScreen(
    state: DashboardUiState,
    selectedPeriod: ListeningPeriod,
    onPeriodSelected: (ListeningPeriod) -> Unit,
    selectedDateLabel: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigate: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "AMAZON MUSIC",
                    color = Turquoise,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Tes statistiques",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Retrouve tes habitudes d'écoute.",
                    color = SecondaryText
                )
            }
        }

        item {
            PeriodNavigation(
                selectedPeriod = selectedPeriod,
                onPeriodSelected = onPeriodSelected,
                selectedDateLabel = selectedDateLabel,
                canGoPrevious = canGoPrevious,
                canGoNext = canGoNext,
                onPrevious = onPrevious,
                onNext = onNext
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF142A2B)
                )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "TEMPS D'ÉCOUTE",
                        color = Turquoise,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        formatDuration(state.totalListeningTimeMs),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        "Sur la période sélectionnée",
                        color = SecondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallStatCard(
                    title = "Écoutes",
                    value = state.listenCount.toString(),
                    modifier = Modifier.weight(1f)
                )

                SmallStatCard(
                    title = "Artistes du top",
                    value = state.topArtists.size.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = "Top artistes",
                action = "Voir tout",
                onClick = { onNavigate(AppTab.ARTISTS) }
            )
        }

        if (state.topArtists.isEmpty()) {
            item {
                EmptyMessage("Aucun artiste pour le moment.")
            }
        } else {
            items(state.topArtists.take(3)) { artist ->
                RankingRow(
                    rank = state.topArtists.indexOf(artist) + 1,
                    title = artist.artist,
                    subtitle = "${artist.playCount} écoutes",
                    value = formatDuration(artist.totalDurationMs)
                )
            }
        }

        item {
            SectionHeader(
                title = "Titres les plus écoutés",
                action = "Voir tout",
                onClick = { onNavigate(AppTab.TRACKS) }
            )
        }

        if (state.topTracks.isEmpty()) {
            item {
                EmptyMessage("Aucun morceau enregistré.")
            }
        } else {
            items(state.topTracks.take(3)) { track ->
                RankingRow(
                    rank = state.topTracks.indexOf(track) + 1,
                    title = track.title,
                    subtitle = track.artist,
                    value = formatDuration(track.totalDurationMs)
                )
            }
        }

        item {
            SectionHeader(
                title = "Dernières écoutes",
                action = "Historique",
                onClick = { onNavigate(AppTab.HISTORY) }
            )
        }

        if (state.recentListens.isEmpty()) {
            item {
                EmptyMessage("Ton historique est encore vide.")
            }
        } else {
            items(state.recentListens.take(3)) { listen ->
                MusicRow(
                    title = listen.title,
                    subtitle = listen.artist,
                    trailing = formatDuration(listen.listenedDurationMs)
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Turquoise
                )
            ) {
                Text("Configurer le suivi Amazon Music")
            }
        }
    }
}

@Composable
private fun PeriodNavigation(
    selectedPeriod: ListeningPeriod,
    onPeriodSelected: (ListeningPeriod) -> Unit,
    selectedDateLabel: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val periods = listOf(
        ListeningPeriod.DAY to "Jour",
        ListeningPeriod.WEEK to "Semaine",
        ListeningPeriod.MONTH to "Mois",
        ListeningPeriod.YEAR to "Année"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            periods.forEach { (period, label) ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { onPeriodSelected(period) },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF203638),
                        selectedLabelColor = Turquoise
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    CardColor,
                    RoundedCornerShape(14.dp)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = canGoPrevious
            ) {
                Text(
                    "‹",
                    color = if (canGoPrevious) Turquoise else SecondaryText,
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            Text(
                text = selectedDateLabel,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium
            )

            IconButton(
                onClick = onNext,
                enabled = canGoNext
            ) {
                Text(
                    "›",
                    color = if (canGoNext) Turquoise else SecondaryText,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@Composable
private fun SmallStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                color = SecondaryText
            )

            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Turquoise
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        TextButton(onClick = onClick) {
            Text(
                action,
                color = Turquoise
            )
        }
    }
}

@Composable
private fun RankingRow(
    rank: Int,
    title: String,
    subtitle: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                CardColor,
                RoundedCornerShape(14.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            rank.toString().padStart(2, '0'),
            color = Turquoise,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                subtitle,
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            value,
            color = Turquoise,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun MusicRow(
    title: String,
    subtitle: String,
    trailing: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                CardColor,
                RoundedCornerShape(14.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    Color(0xFF29202F),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "♪",
                color = Purple,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                subtitle,
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            trailing,
            color = Turquoise,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Text(
        message,
        color = SecondaryText,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun ArtistsScreen(
    artists: List<ArtistListeningStat>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenTitle(
                "Tes artistes",
                "Les artistes les plus écoutés"
            )
        }

        if (artists.isEmpty()) {
            item {
                EmptyMessage("Aucune écoute enregistrée.")
            }
        } else {
            items(artists) { artist ->
                RankingRow(
                    rank = artists.indexOf(artist) + 1,
                    title = artist.artist,
                    subtitle = "${artist.playCount} écoutes",
                    value = formatDuration(artist.totalDurationMs)
                )
            }
        }
    }
}

@Composable
private fun TracksScreen(
    tracks: List<TrackListeningStat>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenTitle(
                "Tes titres",
                "Tes morceaux les plus écoutés"
            )
        }

        if (tracks.isEmpty()) {
            item {
                EmptyMessage("Aucun morceau enregistré.")
            }
        } else {
            items(tracks) { track ->
                RankingRow(
                    rank = tracks.indexOf(track) + 1,
                    title = track.title,
                    subtitle = "${track.artist} • ${track.playCount} écoutes",
                    value = formatDuration(track.totalDurationMs)
                )
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    listens: List<ListenEntity>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenTitle(
                "Historique",
                "Les 50 dernières écoutes de cette période"
            )
        }

        if (listens.isEmpty()) {
            item {
                EmptyMessage("Ton historique est encore vide.")
            }
        } else {
            items(listens) { listen ->
                MusicRow(
                    title = listen.title,
                    subtitle = listen.artist,
                    trailing = formatDuration(listen.listenedDurationMs)
                )
            }
        }
    }
}

@Composable
private fun ScreenTitle(
    title: String,
    subtitle: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            subtitle,
            color = SecondaryText
        )
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(durationMs)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    return if (hours > 0) {
        "${hours} h ${minutes} min"
    } else {
        "${minutes} min"
    }
}
