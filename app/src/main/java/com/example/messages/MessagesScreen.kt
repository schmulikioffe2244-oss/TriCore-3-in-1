package com.example.messages

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.FutureMessageEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MessagesScreen(
    viewModel: MessagesViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val openedMessage by viewModel.openedMessage.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALLE") } // ALLE, GEPLANT, ZUGESTELLT
    var showComposer by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val now = System.currentTimeMillis()
    val filtered = remember(messages, searchQuery, filterMode, now) {
        messages.filter { msg ->
            val matchesQuery = searchQuery.isBlank() ||
                msg.title.contains(searchQuery, ignoreCase = true) ||
                msg.body.contains(searchQuery, ignoreCase = true)
            val isDue = msg.isDelivered || msg.scheduledAtMillis <= now
            val matchesFilter = when (filterMode) {
                "GEPLANT" -> !isDue
                "ZUGESTELLT" -> isDue
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                modifier = Modifier.testTag("add_future_message_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Neue Nachricht schreiben")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_timecapsule_hero_1796673100479),
                        contentDescription = "Zeitkapsel Illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE60B1026), Color(0x440B1026))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color(0xFFF59E0B),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Unendlich viele Nachrichten · Offline",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Zeitkapsel-Nachrichten",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "${messages.size} Nachrichten gespeichert · Pop-up direkt aufs Handy",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                    }
                }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Erlaube Benachrichtigungen für das Pop-up am Ziel-Datum.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }) {
                                Text("Erlauben")
                            }
                        }
                    }
                }
            }

            // Search & Filter
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Nachrichten durchsuchen (z.B. Döner)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterMode == "ALLE", onClick = { filterMode = "ALLE" }, label = { Text("Alle (${messages.size})") })
                    FilterChip(selected = filterMode == "GEPLANT", onClick = { filterMode = "GEPLANT" }, label = { Text("Geplant") })
                    FilterChip(selected = filterMode == "ZUGESTELLT", onClick = { filterMode = "ZUGESTELLT" }, label = { Text("Zugestellt") })
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text("Schreib deine erste Zukunfts-Nachricht", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Z.B. \"Die Döner-Nachricht\" für den 01.12.2035. Am Zieltag erscheint ein Pop-up – tippe drauf und sie öffnet sich direkt!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { msg ->
                    FutureMessageCard(
                        message = msg,
                        nowMillis = now,
                        onOpen = { viewModel.openMessage(msg) },
                        onDelete = { viewModel.deleteMessage(context, msg.id) }
                    )
                }
            }
        }
    }

    if (showComposer) {
        ComposeFutureMessageSheet(
            onDismiss = { showComposer = false },
            onSave = { title, body, targetMillis, tag ->
                viewModel.createAndScheduleMessage(context, title, body, targetMillis, tag)
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                showComposer = false
            }
        )
    }

    val openMsg = openedMessage
    if (openMsg != null) {
        Dialog(onDismissRequest = { viewModel.closeOpenedMessage() }) {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = openMsg.accentTag,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(openMsg.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Geplant für: ${formatDateTime(openMsg.scheduledAtMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = openMsg.body,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.closeOpenedMessage() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Schließen")
                    }
                }
            }
        }
    }
}

@Composable
private fun FutureMessageCard(
    message: FutureMessageEntity,
    nowMillis: Long,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val isDue = message.isDelivered || message.scheduledAtMillis <= nowMillis
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.clickable { onOpen() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (isDue) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isDue) "Zugestellt" else formatCountdown(message.scheduledAtMillis - nowMillis),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(message.accentTag, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Text(message.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ziel: ${formatDateTime(message.scheduledAtMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ComposeFutureMessageSheet(
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, scheduledAtMillis: Long, tag: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Standard") }

    val defaultCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0) }
    }
    var scheduledMillis by remember { mutableLongStateOf(defaultCal.timeInMillis) }

    val tags = listOf("Standard", "Essen", "Ziel", "Erinnerung", "Geheim")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Neue Zukunfts-Nachricht", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Titel (z.B. Die Döner-Nachricht)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("message_title_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Deine Nachricht an die Zukunft") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("message_body_input")
            )

            Text("Kategorie", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    FilterChip(selected = selectedTag == tag, onClick = { selectedTag = tag }, label = { Text(tag) })
                }
            }

            Text("Wann soll das Pop-up erscheinen?", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Gewählt: ${formatDateTime(scheduledMillis)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val updated = Calendar.getInstance().apply {
                                    timeInMillis = scheduledMillis
                                    set(y, m, d)
                                }
                                scheduledMillis = updated.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Datum")
                }

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                        TimePickerDialog(
                            context,
                            { _, h, min ->
                                val updated = Calendar.getInstance().apply {
                                    timeInMillis = scheduledMillis
                                    set(Calendar.HOUR_OF_DAY, h)
                                    set(Calendar.MINUTE, min)
                                    set(Calendar.SECOND, 0)
                                }
                                scheduledMillis = updated.timeInMillis
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            true
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uhrzeit")
                }
            }

            // Helpful presets including 10s quick test and 01.12.2035!
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = { scheduledMillis = System.currentTimeMillis() + 10_000L },
                    label = { Text("Test in 10 Sek.") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        scheduledMillis = Calendar.getInstance().apply {
                            set(2035, Calendar.DECEMBER, 1, 12, 0, 0)
                        }.timeInMillis
                    },
                    label = { Text("01.12.2035") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        scheduledMillis = Calendar.getInstance().apply {
                            add(Calendar.YEAR, 1)
                        }.timeInMillis
                    },
                    label = { Text("In 1 Jahr") }
                )
            }

            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSave(title, body, scheduledMillis, selectedTag)
                    }
                },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("save_future_message_button")
            ) {
                Text("Nachricht speichern & Pop-up planen")
            }
        }
    }
}

private fun formatDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMAN)
    return fmt.format(Date(millis))
}

private fun formatCountdown(diffMillis: Long): String {
    if (diffMillis <= 0L) return "Jetzt"
    val totalSec = diffMillis / 1000L
    val days = totalSec / 86400L
    return when {
        days >= 365L -> "In ${days / 365L} J."
        days >= 1L -> "In $days T."
        totalSec >= 3600L -> "In ${totalSec / 3600L} Std."
        totalSec >= 60L -> "In ${totalSec / 60L} Min."
        else -> "In ${totalSec}s"
    }
}
