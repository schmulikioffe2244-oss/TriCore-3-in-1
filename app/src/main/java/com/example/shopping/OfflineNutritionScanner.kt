package com.example.shopping

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CoolProductEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class ParsedNutrition(
    val ingredientsText: String = "",
    val caloriesPer100g: Float = 0f,
    val sugarPer100g: Float = 0f,
    val fatPer100g: Float = 0f,
    val saturatedFatPer100g: Float = 0f,
    val carbsPer100g: Float = 0f,
    val proteinPer100g: Float = 0f,
    val saltPer100g: Float = 0f,
    val fiberPer100g: Float = 0f,
    val rawText: String = ""
)

data class MamaHealthSummary(
    val sugarLevelLabel: String,
    val sugarColorTier: Int, // 0 = green, 1 = amber, 2 = red
    val quickHighlights: List<String>
)

object OfflineNutritionScanner {

    fun createCameraPhotoTarget(context: Context): Pair<Uri, String> {
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file.absolutePath
    }

    fun copyUriToPrivatePhotos(context: Context, sourceUri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val dest = File(dir, "picked_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun scanImageFileOffline(context: Context, filePath: String): Result<ParsedNutrition> {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                return Result.failure(IllegalStateException("Bilddatei nicht gefunden."))
            }
            val image = InputImage.fromFilePath(context, Uri.fromFile(file))
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val recognizedText = suspendCancellableCoroutine<String> { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (cont.isActive) cont.resume(visionText.text)
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) cont.resume("")
                    }
            }
            recognizer.close()
            if (recognizedText.isBlank()) {
                Result.failure(IllegalStateException("Kein Text auf dem Foto erkannt. Bitte näher und scharf abfotografieren."))
            } else {
                Result.success(parseNutritionText(recognizedText))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseNutritionText(rawText: String): ParsedNutrition {
        val normalized = rawText.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()

        // Extract Ingredients (Zutaten / Ingredients)
        val ingredientsRegex = Regex(
            pattern = "(?i)(?:zutaten|ingredients)\\s*[:\\-]?\\s*(.+?)(?=(?:nährwert|naehrwert|durchschnittliche|nutrition|mindestens|kann spuren|kühl|$))",
        )
        val ingredients = ingredientsRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()?.take(500) ?: ""

        // Scope nutrition parsing to the nutrition table section when present so ingredient percentages (e.g. "Zucker, Kakao (3,5%)") don't match
        val nutritionSection = Regex("(?i)(?:durchschnittliche\\s+)?(?:nährwerte|naehrwerte|nutrition(?:al)?\\s+(?:information|facts|values))(.+)")
            .find(normalized)?.groupValues?.getOrNull(1) ?: normalized

        fun extractNumberAfter(pattern: String): Float {
            val regex = Regex("(?i)$pattern\\s*[:\\-]?\\s*[^0-9\\n]{0,20}(\\d+(?:[.,]\\d+)?)\\s*(?:g|kcal|kj)(?![a-zA-Z%])")
            val match = regex.find(nutritionSection)?.groupValues?.getOrNull(1)
                ?: Regex("(?i)$pattern\\s*[:\\-]?\\s*(\\d+(?:[.,]\\d+)?)").find(nutritionSection)?.groupValues?.getOrNull(1)
                ?: return 0f
            return match.replace(',', '.').toFloatOrNull() ?: 0f
        }

        // Calories: prefer explicit kcal number
        val kcalRegex = Regex("(?i)(\\d+(?:[.,]\\d+)?)\\s*kcal")
        var kcal = kcalRegex.find(nutritionSection)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toFloatOrNull() ?: 0f
        if (kcal == 0f) {
            val kjRegex = Regex("(?i)(\\d+(?:[.,]\\d+)?)\\s*kj")
            val kj = kjRegex.find(nutritionSection)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toFloatOrNull() ?: 0f
            if (kj > 0f) kcal = (kj / 4.184f)
        }

        val sugar = extractNumberAfter("(?:davon\\s+zucker)").let { if (it > 0f) it else extractNumberAfter("(?:zucker|sugars?)") }
        val satFat = extractNumberAfter("(?:davon\\s+gesättigte\\s+fettsäuren|gesättigte\\s+fettsäuren|gesaettigte\\s+fettsaeuren|saturates?)")
        val fat = extractNumberAfter("(?:\\bfett\\b|\\bfat\\b)")
        val carbs = extractNumberAfter("(?:kohlenhydrate|carbohydrates?)")
        val protein = extractNumberAfter("(?:eiweiß|eiweiss|protein)")
        val salt = extractNumberAfter("(?:salz|salt)")
        val fiber = extractNumberAfter("(?:ballaststoffe|fib(?:er|re))")

        return ParsedNutrition(
            ingredientsText = ingredients,
            caloriesPer100g = kcal,
            sugarPer100g = sugar,
            fatPer100g = fat,
            saturatedFatPer100g = satFat,
            carbsPer100g = carbs,
            proteinPer100g = protein,
            saltPer100g = salt,
            fiberPer100g = fiber,
            rawText = rawText.trim()
        )
    }

    fun evaluateForMama(product: CoolProductEntity): MamaHealthSummary {
        val highlights = mutableListOf<String>()
        val sugar = product.sugarPer100g
        val sugarTier = when {
            sugar <= 5f -> {
                highlights.add("Wenig Zucker (${fmt(sugar)}g/100g)")
                0
            }
            sugar <= 15f -> {
                highlights.add("Mittlerer Zucker (${fmt(sugar)}g/100g)")
                1
            }
            else -> {
                highlights.add("Viel Zucker! (${fmt(sugar)}g/100g)")
                2
            }
        }
        if (product.proteinPer100g >= 10f) highlights.add("Viel Eiweiß (${fmt(product.proteinPer100g)}g)")
        if (product.fiberPer100g >= 5f) highlights.add("Ballaststoffreich")
        if (product.saltPer100g >= 1.5f) highlights.add("Hoher Salzgehalt (${fmt(product.saltPer100g)}g)")
        if (product.saturatedFatPer100g >= 5f) highlights.add("Viele gesättigte Fette")
        if (product.ingredientsText.contains("Palmöl", ignoreCase = true) ||
            product.ingredientsText.contains("Palmfett", ignoreCase = true)
        ) {
            highlights.add("Enthält Palmöl")
        }
        val sugarLabel = when (sugarTier) {
            0 -> "Zucker: Niedrig"
            1 -> "Zucker: Mittel"
            else -> "Zucker: Hoch"
        }
        return MamaHealthSummary(sugarLabel, sugarTier, highlights)
    }

    private fun fmt(v: Float): String = if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
}
