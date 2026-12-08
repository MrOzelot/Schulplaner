package de.mrozelot.schulplaner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface2
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

sealed interface Route {
    data object Onboarding : Route
    data object PickSubjects : Route
    data class EditTimetable(val fromOnboarding: Boolean) : Route
    data class Photo(val fromOnboarding: Boolean) : Route
    data class EditEntry(val id: Long?, val exam: Boolean) : Route
    data object Subjects : Route
    data class SubjectDetail(val id: Long) : Route
}

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Übersicht", Icons.Default.Home),
    Tab("Klausuren", Icons.AutoMirrored.Filled.List),
    Tab("Stundenplan", Icons.Default.DateRange),
    Tab("Erinnerungen", Icons.Default.Notifications),
)

@Composable
fun AppRoot(vm: AppViewModel, onRequestNotifications: () -> Unit) {
    val stack = remember { mutableStateListOf<Route>() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now()
        }
    }

    LaunchedEffect(Unit) {
        if (!vm.onboardingDone && stack.isEmpty()) stack.add(Route.Onboarding)
    }

    fun push(r: Route) = stack.add(r)
    fun pop() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }
    fun finishOnboarding() {
        vm.finishOnboarding()
        stack.clear()
        tab = 0
    }

    BackHandler(enabled = stack.isNotEmpty()) { pop() }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (stack.isEmpty()) {
                NavigationBar(containerColor = Color.White) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Ink,
                                selectedTextColor = Ink,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                                indicatorColor = Surface2,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val top = stack.lastOrNull()
            AnimatedContent(targetState = top to tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { (route, currentTab) ->
                when (route) {
                    null -> when (currentTab) {
                        0 -> OverviewScreen(
                            vm, now,
                            onOpenEntry = { push(Route.EditEntry(it, false)) },
                            onNewEntry = { push(Route.EditEntry(null, false)) },
                            onOpenSubjects = { push(Route.Subjects) },
                        )
                        1 -> ExamsScreen(vm, now.toLocalDate(), onOpen = { push(Route.EditEntry(it, true)) }, onNew = { push(Route.EditEntry(null, true)) })
                        2 -> TimetableScreen(
                            vm, now,
                            onEdit = { push(Route.EditTimetable(false)) },
                            showUndo = { msg, undo ->
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    val r = snackbar.showSnackbar(msg, actionLabel = "Rückgängig", duration = SnackbarDuration.Long)
                                    if (r == SnackbarResult.ActionPerformed) vm.undo(undo)
                                }
                            },
                        )
                        else -> RemindersScreen(vm, onRequestNotifications)
                    }
                    Route.Onboarding -> OnboardingStartScreen(
                        onPhoto = { push(Route.Photo(true)) },
                        onManual = { push(Route.PickSubjects) },
                        onLater = { finishOnboarding() },
                    )
                    Route.PickSubjects -> PickSubjectsScreen(vm, onBack = { pop() }, onNext = { push(Route.EditTimetable(true)) })
                    is Route.EditTimetable -> TimetableEditScreen(
                        vm,
                        doneLabel = if (route.fromOnboarding) "Fertig" else "Fertig",
                        onBack = { pop() },
                        onDone = { if (route.fromOnboarding) finishOnboarding() else pop() },
                    )
                    is Route.Photo -> PhotoScreen(vm, onBack = { pop() }, onDone = { if (route.fromOnboarding) finishOnboarding() else pop() })
                    is Route.EditEntry -> EntryEditScreen(vm, route.id, route.exam, now, onClose = { pop() })
                    Route.Subjects -> SubjectsScreen(
                        vm,
                        onBack = { pop() },
                        onOpen = { push(Route.SubjectDetail(it)) },
                        onEditTimetable = { push(Route.EditTimetable(false)) },
                        onPhoto = { push(Route.Photo(false)) },
                    )
                    is Route.SubjectDetail -> SubjectDetailScreen(vm, route.id, onBack = { pop() })
                }
            }
        }
    }
}
