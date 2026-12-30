package com.myaistudio.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.ContentValues
import android.graphics.*
import android.net.Uri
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
    private var rotation = 0f
    private var brightness = 100
    private var contrast = 100
    private var gray = false

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                original = loadBitmap(it)
                rotation = 0f
                brightness = 100
                contrast = 100
                gray = false
                showPreview()
                status.text = "Фото загружено"
            }
        }

    private val secondPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                second = loadBitmap(it)
                makeCollage()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.rgb(20, 20, 28))
        }

        val title = TextView(this).apply {
            text = "MY AI STUDIO"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(40, 40, 48))
        }
        layout.addView(preview, LinearLayout.LayoutParams(
            -1, 300
        ))

        status = TextView(this).apply {
            text = "Выберите фотографию"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        layout.addView(status)

        addButton(layout, "Выбрать фото") {
            imagePicker.launch("image/*")
        }

        addButton(layout, "Яркость") {
            showSlider("Яркость", brightness) {
                brightness = it
                showPreview()
            }
        }

        addButton(layout, "Контраст") {
            showSlider("Контраст", contrast) {
                contrast = it
                showPreview()
            }
        }

        addButton(layout, "Чёрно-белый фильтр") {
            gray = !gray
            showPreview()
        }

        addButton(layout, "Повернуть фото") {
            rotation += 90f
            showPreview()
        }

        addButton(layout, "Объединить два фото") {
            if (original == null) {
                imagePicker.launch("image/*")
            } else {
                secondPicker.launch("image/*")
            }
        }

        addButton(layout, "Сохранить фото") {
            saveImage()
        }

        addButton(layout, "Сбросить изменения") {
            brightness = 100
            contrast = 100
            rotation = 0f
            gray = false
            showPreview()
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
        layout.addView(button, LinearLayout.LayoutParams(
            -1, -2
        ))
    }

    private fun loadBitmap(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }
        } catch (e: Exception) {
            status.text = "Не удалось открыть фото"
            null
        }
    }

    private fun showSlider(
        title: String,
        current: Int,
        callback: (Int) -> Unit
    ) {
        val bar = SeekBar(this).apply {
            max = 200
            progress = current
        }

        AlertDialogBuilder(title, bar) {
            callback(bar.progress)
        }
    }

    private fun AlertDialogBuilder(
        title: String,
        bar: SeekBar,
        apply: () -> Unit
    ) {
        android.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setView(bar)
            .setPositiveButton("Применить") { _, _ -> apply() }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun editBitmap(source: Bitmap): Bitmap {
        val matrix = Matrix().apply {
            postRotate(rotation)
        }

        val rotated = Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )

        val result = Bitmap.createBitmap(
            rotated.width, rotated.height, Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val c = contrast / 100f
        val b = (brightness - 100).toFloat()
        val offset = 128f * (1f - c) + b

        val colorMatrix = ColorMatrix(floatArrayOf(
            c, 0f, 0f, 0f, offset,
            0f, c, 0f, 0f, offset,
            0f, 0f, c, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        ))

        if (gray) {
            val grayMatrix = ColorMatrix().apply {
                setSaturation(0f)
            }
            colorMatrix.postConcat(grayMatrix)
        }

        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(rotated, 0f, 0f, paint)

        if (rotated !== source) rotated.recycle()
        return result
    }

    private fun showPreview() {
        val bitmap = original ?: return
        val edited = editBitmap(bitmap)
        preview.setImageBitmap(edited)
    }

    private fun makeCollage() {
        val first = original
        val other = second

        if (first == null || other == null) {
            status.text = "Выберите два фото"
            return
        }

        val height = 800
        val width1 = (first.width.toFloat() / first.height * height).toInt()
        val width2 = (other.width.toFloat() / other.height * height).toInt()

        val result = Bitmap.createBitmap(
            width1 + width2, height, Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(result)
        canvas.drawBitmap(
            Bitmap.createScaledBitmap(first, width1, height, true),
            0f, 0f, null
        )
        canvas.drawBitmap(
            Bitmap.createScaledBitmap(other, width2, height, true),
            width1.toFloat(), 0f, null
        )

        original = result
        second = null
        brightness = 100
        contrast = 100
        rotation = 0f
        gray = false
        showPreview()
        status.text = "Фотографии объединены"
    }

    private fun saveImage() {
        val bitmap = original ?: run {
            status.text = "Сначала выберите фото"
            return
        }

        try {
            val edited = editBitmap(bitmap)
            val filename = "MyAIStudio_" +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(Date()) + ".jpg"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyAIStudio")
            }

            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("Не удалось создать файл")

            contentResolver.openOutputStream(uri)?.use {
                edited.compress(Bitmap.CompressFormat.JPEG, 95, it)
            } ?: throw Exception("Не удалось сохранить файл")

            edited.recycle()
            status.text = "Фото сохранено в Pictures/MyAIStudio"
        } catch (e: Exception) {
            status.text = "Ошибка сохранения: ${e.message}"
        }
    }
}


            
            
