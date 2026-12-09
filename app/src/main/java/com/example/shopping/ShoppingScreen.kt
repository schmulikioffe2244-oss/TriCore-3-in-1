package com.example.shopping

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CoolProductEntity
import com.example.data.ShoppingItemEntity
import com.example.ui.theme.TrafficAmber
import com.example.ui.theme.TrafficGreen
import com.example.ui.theme.TrafficRed
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShoppingScreen(
    viewModel: ShoppingViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shoppingItems by viewModel.shoppingItems.collectAsStateWithLifecycle()
    val coolProducts by viewModel.coolProducts.collectAsStateWithLifecycle()
    val calorieTotals by viewModel.calorieTotals.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanNotice by viewModel.scanNotice.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddShoppingSheet by remember { mutableStateOf(false) }
    var showAddCoolSheet by remember { mutableStateOf(false) }
    var editingCoolProduct by remember { mutableStateOf<CoolProductEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (selectedTab != 2) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showAddShoppingSheet = true
                        else {
                            editingCoolProduct = null
                            showAddCoolSheet = true
                        }
                    },
                    modifier = Modifier.testTag("shopping_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Hinzufügen")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Einkaufsliste") },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Finde ich cool") },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Kalorien") },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            if (scanNotice != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable { viewModel.clearNotice() }
                ) {
                    Text(
                        text = scanNotice ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> ShoppingListTab(
                    items = shoppingItems,
                    onToggle = { viewModel.toggleShoppingChecked(it) },
                    onDelete = { viewModel.deleteShoppingItem(it.id) },
                    onClearChecked = { viewModel.clearCheckedShopping() }
                )
                1 -> CoolProductsTab(
                    products = coolProducts,
                    onEdit = {
                        editingCoolProduct = it
                        showAddCoolSheet = true
                    },
                    onMamaVerdict = { prod, verdict -> viewModel.updateMamaVerdict(prod, verdict) },
                    onAddToCart = { viewModel.addCoolProductToShoppingList(it) },
                    onToggleCalorie = { viewModel.toggleInCalorieCounter(it) },
                    onDelete = { viewModel.deleteCoolProduct(it.id) }
                )
                2 -> CalorieCounterTab(
                    products = coolProducts,
                    totals = calorieTotals,
                    onToggleInclude = { viewModel.toggleInCalorieCounter(it) },
                    onGramsChange = { prod, g -> viewModel.updateServingGrams(prod, g) }
                )
            }
        }
    }

    if (showAddShoppingSheet) {
        AddShoppingItemSheet(
            onDismiss = { showAddShoppingSheet = false },
            onPickCopy = { uri -> viewModel.copyPickedPhoto(context, uri) },
            onSave = { item ->
                viewModel.addOrUpdateShoppingItem(item)
                showAddShoppingSheet = false
            }
        )
    }

    if (showAddCoolSheet) {
        AddOrEditCoolProductSheet(
            initial = editingCoolProduct,
            isScanning = isScanning,
            onDismiss = { showAddCoolSheet = false },
            onPickCopy = { uri -> viewModel.copyPickedPhoto(context, uri) },
            onScanLabel = { path, callback -> viewModel.scanLabelFromPath(context, path, callback) },
            onSave = { product ->
                viewModel.saveCoolProduct(product)
                showAddCoolSheet = false
            }
        )
    }
}

@Composable
private fun ShoppingListTab(
    items: List<ShoppingItemEntity>,
    onToggle: (ShoppingItemEntity) -> Unit,
    onDelete: (ShoppingItemEntity) -> Unit,
    onClearChecked: () -> Unit
) {
    val checkedCount = items.count { it.isChecked }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Foto-Einkaufsliste", style = MaterialTheme.typography.headlineSmall)
                    Text("Mit Foto weiß jeder genau, welche Milch gemeint ist", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (checkedCount > 0) {
                    FilledTonalButton(onClick = onClearChecked) {
                        Text("Erledigte ($checkedCount)")
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text("Deine Einkaufsliste ist leer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tippe auf +, füge z.B. \"Milch\" hinzu und hänge direkt ein Foto vom Produkt an!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                Card(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = item.isChecked, onCheckedChange = { onToggle(item) })
                        if (!item.photoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(item.photoPath),
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.quantity} ${item.name}",
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (item.note.isNotBlank()) {
                                Text(item.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(item.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDelete(item) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoolProductsTab(
    products: List<CoolProductEntity>,
    onEdit: (CoolProductEntity) -> Unit,
    onMamaVerdict: (CoolProductEntity, String) -> Unit,
    onAddToCart: (CoolProductEntity) -> Unit,
    onToggleCalorie: (CoolProductEntity) -> Unit,
    onDelete: (CoolProductEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Finde ich cool", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Scanne Rückseiten offline (Zutaten, Zucker, Kalorien), damit Mama direkt entscheiden kann.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (products.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text("Noch keine coolen Produkte gespeichert", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tippe auf +, fotografiere Produkt & Nährwerttabelle – unser Offline-Scanner füllt Zucker, Kalorien und Zutaten automatisch aus!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(products, key = { it.id }) { prod ->
                val summary = remember(prod) { OfflineNutritionScanner.evaluateForMama(prod) }
                val sugarColor = when (summary.sugarColorTier) {
                    0 -> TrafficGreen
                    1 -> TrafficAmber
                    else -> TrafficRed
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.clickable { onEdit(prod) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!prod.photoPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(prod.photoPath),
                                    contentDescription = prod.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleLarge)
                                if (prod.description.isNotBlank()) {
                                    Text(prod.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = sugarColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${summary.sugarLevelLabel} · ${prod.caloriesPer100g.toInt()} kcal/100g",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = sugarColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onDelete(prod) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (summary.quickHighlights.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                summary.quickHighlights.forEach { h ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(h, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }

                        if (prod.ingredientsText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Zutaten: ${prod.ingredientsText}",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))

                        // Mama Check + Quick Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = { onMamaVerdict(prod, "GUT") },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ThumbUp,
                                        contentDescription = "Mama: Gut",
                                        tint = if (prod.mamaVerdict == "GUT") TrafficGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (prod.mamaVerdict == "GUT") "Mama: Gut!" else "Gut")
                                }
                                FilledTonalButton(
                                    onClick = { onMamaVerdict(prod, "NEIN") },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ThumbDown,
                                        contentDescription = "Mama: Nein",
                                        tint = if (prod.mamaVerdict == "NEIN") TrafficRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (prod.mamaVerdict == "NEIN") "Lieber nicht" else "Nein")
                                }
                            }

                            Row {
                                IconButton(onClick = { onToggleCalorie(prod) }) {
                                    Icon(
                                        Icons.Default.Calculate,
                                        contentDescription = "In Kalorienzähler",
                                        tint = if (prod.includeInCalorieCounter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onAddToCart(prod) }) {
                                    Icon(Icons.Default.AddShoppingCart, contentDescription = "Auf Einkaufsliste")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalorieCounterTab(
    products: List<CoolProductEntity>,
    totals: CalorieTotals,
    onToggleInclude: (CoolProductEntity) -> Unit,
    onGramsChange: (CoolProductEntity, Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Nährwert-Kalorienzähler", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Berechnet exakt aus den Verpackungs-Nährwerten (${totals.activeCount} Produkte aktiv)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${totals.totalKcal.toInt()} kcal",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("Zucker", "${"%.1f".format(totals.totalSugar)}g")
                        MacroPill("Eiweiß", "${"%.1f".format(totals.totalProtein)}g")
                        MacroPill("Kohlenh.", "${"%.1f".format(totals.totalCarbs)}g")
                        MacroPill("Fett", "${"%.1f".format(totals.totalFat)}g")
                    }
                }
            }
        }

        if (products.isEmpty()) {
            item {
                Text(
                    "Füge zuerst unter \"Finde ich cool\" ein Produkt mit Nährwerten hinzu, um es hier zu zählen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(products, key = { it.id }) { prod ->
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = prod.includeInCalorieCounter,
                                onCheckedChange = { onToggleInclude(prod) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${(prod.caloriesPer100g * prod.servingGrams / 100f).toInt()} kcal bei ${prod.servingGrams}g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (prod.includeInCalorieCounter) {
                            Text("Portion: ${prod.servingGrams}g", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = prod.servingGrams.toFloat(),
                                onValueChange = { onGramsChange(prod, it.toInt()) },
                                valueRange = 20f..500f
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddShoppingItemSheet(
    onDismiss: () -> Unit,
    onPickCopy: (android.net.Uri) -> String?,
    onSave: (ShoppingItemEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("1x") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Milchprodukte") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoPath = onPickCopy(uri)
        }
    }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photoPath = pendingCameraPath
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (uri, path) = OfflineNutritionScanner.createCameraPhotoTarget(context)
            pendingCameraPath = path
            takePictureLauncher.launch(uri)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Produkt auf Einkaufsliste", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Produktname (z.B. Milch)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("shopping_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Menge") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Kategorie") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Hinweis (z.B. welche Marke / Packung)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            val (uri, path) = OfflineNutritionScanner.createCameraPhotoTarget(context)
                            pendingCameraPath = path
                            takePictureLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kamera")
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galerie")
                }
            }
            if (!photoPath.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = File(photoPath!!),
                        contentDescription = "Vorschau",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TrafficGreen)
                    Spacer(Modifier.width(4.dp))
                    Text("Foto gespeichert!", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            ShoppingItemEntity(
                                name = name.trim(),
                                quantity = quantity.trim().ifBlank { "1x" },
                                category = category.trim().ifBlank { "Sonstiges" },
                                note = note.trim(),
                                photoPath = photoPath
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("save_shopping_item_button")
            ) {
                Text("Zur Liste hinzufügen")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddOrEditCoolProductSheet(
    initial: CoolProductEntity?,
    isScanning: Boolean,
    onDismiss: () -> Unit,
    onPickCopy: (android.net.Uri) -> String?,
    onScanLabel: (String, (ParsedNutrition) -> Unit) -> Unit,
    onSave: (CoolProductEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var photoPath by remember(initial) { mutableStateOf(initial?.photoPath) }
    var labelPhotoPath by remember(initial) { mutableStateOf(initial?.labelPhotoPath) }
    var ingredients by remember(initial) { mutableStateOf(initial?.ingredientsText ?: "") }
    var kcalStr by remember(initial) { mutableStateOf(initial?.caloriesPer100g?.let { if (it > 0f) it.toInt().toString() else "" } ?: "") }
    var sugarStr by remember(initial) { mutableStateOf(initial?.sugarPer100g?.let { if (it > 0f) it.toString() else "" } ?: "") }
    var fatStr by remember(initial) { mutableStateOf(initial?.fatPer100g?.let { if (it > 0f) it.toString() else "" } ?: "") }
    var carbsStr by remember(initial) { mutableStateOf(initial?.carbsPer100g?.let { if (it > 0f) it.toString() else "" } ?: "") }
    var proteinStr by remember(initial) { mutableStateOf(initial?.proteinPer100g?.let { if (it > 0f) it.toString() else "" } ?: "") }
    var saltStr by remember(initial) { mutableStateOf(initial?.saltPer100g?.let { if (it > 0f) it.toString() else "" } ?: "") }

    // Target mode: "front" or "label"
    var captureMode by remember { mutableStateOf("front") }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    fun applyParsed(p: ParsedNutrition) {
        if (p.ingredientsText.isNotBlank()) ingredients = p.ingredientsText
        if (p.caloriesPer100g > 0f) kcalStr = p.caloriesPer100g.toInt().toString()
        if (p.sugarPer100g > 0f) sugarStr = "%.1f".format(p.sugarPer100g).replace(',', '.')
        if (p.fatPer100g > 0f) fatStr = "%.1f".format(p.fatPer100g).replace(',', '.')
        if (p.carbsPer100g > 0f) carbsStr = "%.1f".format(p.carbsPer100g).replace(',', '.')
        if (p.proteinPer100g > 0f) proteinStr = "%.1f".format(p.proteinPer100g).replace(',', '.')
        if (p.saltPer100g > 0f) saltStr = "%.2f".format(p.saltPer100g).replace(',', '.')
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val path = onPickCopy(uri)
            if (path != null) {
                if (captureMode == "front") photoPath = path
                else {
                    labelPhotoPath = path
                    onScanLabel(path, ::applyParsed)
                }
            }
        }
    }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = pendingCameraPath
        if (ok && path != null) {
            if (captureMode == "front") photoPath = path
            else {
                labelPhotoPath = path
                onScanLabel(path, ::applyParsed)
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (uri, path) = OfflineNutritionScanner.createCameraPhotoTarget(context)
            pendingCameraPath = path
            takePictureLauncher.launch(uri)
        }
    }

    fun launchCamera(mode: String) {
        captureMode = mode
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val (uri, path) = OfflineNutritionScanner.createCameraPhotoTarget(context)
            pendingCameraPath = path
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial == null) "Neues cooles Produkt" else "Produkt bearbeiten", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Produktname") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Warum findest du das cool? / Beschreibung") },
                modifier = Modifier.fillMaxWidth()
            )

            // Front Photo
            Text("1. Produkt-Foto", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { launchCamera("front") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Foto machen")
                }
                OutlinedButton(
                    onClick = {
                        captureMode = "front"
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aus Galerie")
                }
            }

            // Nutrition Label Offline OCR Scanner
            Text("2. Nährwerte & Zutaten scannen (Offline)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { launchCamera("label") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rückseite scannen")
                }
                FilledTonalButton(
                    onClick = {
                        captureMode = "label"
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Etikett wählen")
                }
            }
            if (isScanning) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Lese Nährwerte offline aus...", style = MaterialTheme.typography.bodyMedium)
                }
            }

            OutlinedTextField(
                value = ingredients,
                onValueChange = { ingredients = it },
                label = { Text("Zutaten") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = kcalStr,
                    onValueChange = { kcalStr = it },
                    label = { Text("kcal / 100g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sugarStr,
                    onValueChange = { sugarStr = it },
                    label = { Text("Zucker (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = proteinStr,
                    onValueChange = { proteinStr = it },
                    label = { Text("Eiweiß (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fatStr,
                    onValueChange = { fatStr = it },
                    label = { Text("Fett (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = carbsStr,
                    onValueChange = { carbsStr = it },
                    label = { Text("Kohlenhydrate (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = saltStr,
                    onValueChange = { saltStr = it },
                    label = { Text("Salz (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val f = { s: String -> s.replace(',', '.').toFloatOrNull() ?: 0f }
                    onSave(
                        (initial ?: CoolProductEntity(name = name)).copy(
                            name = name.trim(),
                            description = description.trim(),
                            photoPath = photoPath,
                            labelPhotoPath = labelPhotoPath,
                            ingredientsText = ingredients.trim(),
                            caloriesPer100g = f(kcalStr),
                            sugarPer100g = f(sugarStr),
                            fatPer100g = f(fatStr),
                            carbsPer100g = f(carbsStr),
                            proteinPer100g = f(proteinStr),
                            saltPer100g = f(saltStr)
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("save_cool_product_button")
            ) {
                Text("Speichern")
            }
        }
    }
}
