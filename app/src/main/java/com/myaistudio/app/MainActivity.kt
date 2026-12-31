
package com.myaistudio.app

import android.app.AlertDialog
import android.content.ContentValues
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var preview: ImageView
    private lateinit var status: TextView

    private var original: Bitmap? = null
    private var second: Bitmap? = null
    private var result: Bitmap? = null
    private var rotation = 0f

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                loadImage(it)?.let { bitmap ->
                    original = bitmap
                    result = null
                    rotation = 0f
                    showPreview()
                    status.text = "Фото загружено"
                }
            }
        }

    private val secondPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                loadImage(it)?.let { bitmap ->
                    second = bitmap
                    combinePhotos()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.rgb(19, 19, 29))
        }

        val title = TextView(this).apply {
            text = "MY AI STUDIO"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        layout.addView(title)

        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(40, 40, 50))
        }
        layout.addView(preview, LinearLayout.LayoutParams(-1, 320))

        status = TextView(this).apply {
            text = "Ваша AI-фотостудия"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        layout.addView(status)

        addButton(layout, "Выбрать фотографию") {
            imagePicker.launch("image/*")
        }

        addButton(layout, "Автоматическое улучшение") {
            enhancePhoto()
        }

        addButton(layout, "Объединить две фотографии") {
            if (original == null) {
                imagePicker.launch("image/*")
            } else {
                secondPicker.launch("image/*")
            }
        }

        addButton(layout, "Повернуть фотографию") {
            rotation += 90f
            showPreview()
        }

        addButton(layout, "Чёрно-белый эффект") {
            val bitmap = currentBitmap() ?: return@addButton
            val matrix = ColorMatrix().apply { setSaturation(0f) }
            result = applyFilter(bitmap, matrix)
            showPreview()
        }

        addButton(layout, "Отменить изменения") {
            result = null
            rotation = 0f
            showPreview()
            status.text = "Изменения отменены"
        }

        addButton(layout, "Сохранить фотографию") {
            saveImage()
        }

        addButton(layout, "AI-редактирование по описанию") {
            showAiInfo()
        }

        addButton(layout, "Оживление фотографии") {
            showAiInfo()
        }

        addButton(layout, "Создание видео") {
            showAiInfo()
        }

        addButton(layout, "18+ раздел") {
            AlertDialog.Builder(this)
                .setTitle("18+")
                .setMessage("Раздел предназначен только для совершеннолетних. Запрещены изображения несовершеннолетних и сексуальные изображения реальных людей без их согласия.")
                .setPositiveButton("Понятно", null)
                .show()
        }

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun addButton(
        layout: LinearLayout,
        text: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            this.text = text
            textSize = 15f
            setOnClickListener { action() }
        }
        layout.addView(button, LinearLayout.LayoutParams(-1, -2))
    }

    private fun loadImage(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: run {
                status.text = "Не удалось открыть фотографию"
                null
            }
        } catch (e: Exception) {
            status.text = "Ошибка загрузки: ${e.message}"
            null
        }
    }

    private fun currentBitmap(): Bitmap? {
        return result ?: original
    }

    private fun applyFilter(
        source: Bitmap,
        matrix: ColorMatrix
    ): Bitmap {
        val output = Bitmap.createBitmap(
            source.width,
            source.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun enhancePhoto() {
        val bitmap = currentBitmap() ?: run {
            status.text = "Сначала выберите фотографию"
            return
        }

        val matrix = ColorMatrix().apply {
            set(floatArrayOf(
                1.12f, 0f, 0f, 0f, 5f,
                0f, 1.12f, 0f, 0f, 5f,
                0f, 0f, 1.12f, 0f, 5f,
                0f, 0f, 0f, 1f, 0f
            ))
        }

        result = applyFilter(bitmap, matrix)
        showPreview()
        status.text = "Базовое улучшение применено"
    }

    private fun combinePhotos() {
        val first = original
        val other = second

        if (first == null || other == null) {
            status.text = "Выберите две фотографии"
            return
        }

        val height = 900
        val width1 = (first.width.toFloat() / first.height * height)
            .toInt().coerceAtLeast(1)
        val width2 = (other.width.toFloat() / other.height * height)
            .toInt().coerceAtLeast(1)

        val output = Bitmap.createBitmap(
            width1 + width2,
            height,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        canvas.drawBitmap(
            first,
            null,
            Rect(0, 0, width1, height),
            paint
        )

        canvas.drawBitmap(
            other,
            null,
            Rect(width1, 0, width1 + width2, height),
            paint
        )

        result = output
        second = null
        showPreview()
        status.text = "Фотографии объединены"
    }

    private fun showPreview() {
        val bitmap = currentBitmap() ?: return

        val matrix = Matrix().apply {
            postRotate(rotation)
        }

        val rotated = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )

        preview.setImageBitmap(rotated)
    }

    private fun saveImage() {
        val bitmap = currentBitmap() ?: run {
            status.text = "Сначала выберите фотографию"
            return
        }

        try {
            val matrix = Matrix().apply {
                postRotate(rotation)
            }

            val finalBitmap = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )

            val filename = "MyAIStudio_" +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(Date()) + ".jpg"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/MyAIStudio"
                )
            }

            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("Не удалось создать файл")

            contentResolver.openOutputStream(uri)?.use {
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
            } ?: throw Exception("Не удалось сохранить файл")

            status.text = "Фото сохранено в Pictures/MyAIStudio"

        } catch (e: Exception) {
            status.text = "Ошибка сохранения: ${e.message}"
        }
    }

    private fun showAiInfo() {
        AlertDialog.Builder(this)
            .setTitle("Подключение AI")
            .setMessage(
                "Для этой функции требуется подключение AI-сервера и моделей. Сейчас функция ещё не подключена."
            )
            .setPositiveButton("Понятно", null)
            .show()
    }
}
