package com.example.shopping

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CoolProductEntity
import com.example.data.ShoppingItemEntity
import com.example.data.TrioBoxRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalorieTotals(
    val totalKcal: Float = 0f,
    val totalSugar: Float = 0f,
    val totalProtein: Float = 0f,
    val totalCarbs: Float = 0f,
    val totalFat: Float = 0f,
    val activeCount: Int = 0
)

class ShoppingViewModel(private val repository: TrioBoxRepository) : ViewModel() {

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> = repository.shoppingItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coolProducts: StateFlow<List<CoolProductEntity>> = repository.coolProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calorieTotals: StateFlow<CalorieTotals> = coolProducts.map { list ->
        val selected = list.filter { it.includeInCalorieCounter }
        CalorieTotals(
            totalKcal = selected.sumOf { (it.caloriesPer100g * it.servingGrams / 100f).toDouble() }.toFloat(),
            totalSugar = selected.sumOf { (it.sugarPer100g * it.servingGrams / 100f).toDouble() }.toFloat(),
            totalProtein = selected.sumOf { (it.proteinPer100g * it.servingGrams / 100f).toDouble() }.toFloat(),
            totalCarbs = selected.sumOf { (it.carbsPer100g * it.servingGrams / 100f).toDouble() }.toFloat(),
            totalFat = selected.sumOf { (it.fatPer100g * it.servingGrams / 100f).toDouble() }.toFloat(),
            activeCount = selected.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalorieTotals())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanNotice = MutableStateFlow<String?>(null)
    val scanNotice: StateFlow<String?> = _scanNotice.asStateFlow()

    fun addOrUpdateShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.saveShoppingItem(item)
        }
    }

    fun toggleShoppingChecked(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.updateShoppingItem(item.copy(isChecked = !item.isChecked))
        }
    }

    fun deleteShoppingItem(id: Long) {
        viewModelScope.launch { repository.deleteShoppingItem(id) }
    }

    fun clearCheckedShopping() {
        viewModelScope.launch { repository.deleteCheckedShoppingItems() }
    }

    fun saveCoolProduct(product: CoolProductEntity) {
        viewModelScope.launch {
            repository.saveCoolProduct(product)
        }
    }

    fun updateMamaVerdict(product: CoolProductEntity, verdict: String, note: String = product.mamaNote) {
        viewModelScope.launch {
            repository.updateCoolProduct(product.copy(mamaVerdict = verdict, mamaNote = note))
        }
    }

    fun toggleInCalorieCounter(product: CoolProductEntity) {
        viewModelScope.launch {
            repository.updateCoolProduct(product.copy(includeInCalorieCounter = !product.includeInCalorieCounter))
        }
    }

    fun updateServingGrams(product: CoolProductEntity, grams: Int) {
        viewModelScope.launch {
            repository.updateCoolProduct(product.copy(servingGrams = grams.coerceIn(10, 1000)))
        }
    }

    fun addCoolProductToShoppingList(product: CoolProductEntity) {
        viewModelScope.launch {
            repository.saveShoppingItem(
                ShoppingItemEntity(
                    name = product.name,
                    note = product.description.ifBlank { "Aus 'Finde ich cool' (${product.caloriesPer100g.toInt()} kcal/100g)" },
                    quantity = "1x",
                    category = "Finde ich cool",
                    photoPath = product.photoPath
                )
            )
            _scanNotice.value = "\"${product.name}\" zur Einkaufsliste hinzugefügt!"
        }
    }

    fun deleteCoolProduct(id: Long) {
        viewModelScope.launch { repository.deleteCoolProduct(id) }
    }

    fun copyPickedPhoto(context: Context, uri: Uri): String? =
        OfflineNutritionScanner.copyUriToPrivatePhotos(context, uri)

    fun scanLabelFromPath(
        context: Context,
        filePath: String,
        onParsed: (ParsedNutrition) -> Unit
    ) {
        viewModelScope.launch {
            _isScanning.value = true
            val res = OfflineNutritionScanner.scanImageFileOffline(context, filePath)
            _isScanning.value = false
            res.onSuccess { parsed ->
                _scanNotice.value = "Nährwerte offline erkannt!"
                onParsed(parsed)
            }.onFailure { err ->
                _scanNotice.value = err.message ?: "Scan fehlgeschlagen."
            }
        }
    }

    fun clearNotice() {
        _scanNotice.value = null
    }

    class Factory(private val repository: TrioBoxRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShoppingViewModel(repository) as T
        }
    }
}
