
package com.myaistudio.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.content.ContentValues
import android.provider.MediaStore
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private var photo1: Bitmap? = null
    private var photo2: Bitmap? = null
    private lateinit var resultImage: ImageView
    private lateinit var combineButton: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 24, 24, 24)
        layout.gravity = Gravity.CENTER_HORIZONTAL
        layout.setBackgroundColor(Color.WHITE)

        val title = TextView(this)
        title.text = "MY AI STUDIO"
        title.textSize = 26f
        title.setTextColor(Color.BLACK)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        val firstButton = Button(this)
        firstButton.text = "Выбрать первое фото"
        layout.addView(firstButton)

        val secondButton = Button(this)
        secondButton.text = "Выбрать второе фото"
        layout.addView(secondButton)

        status = TextView(this)
        status.text = "Выберите две фотографии"
        status.textSize = 16f
        status.setTextColor(Color.BLACK)
        layout.addView(status)

        combineButton = Button(this)
        combineButton.text = "Объединить фотографии"
        combineButton.isEnabled = false
        layout.addView(combineButton)

        val saveButton = Button(this)
        saveButton.text = "Сохранить в галерею"
        saveButton.isEnabled = false
        layout.addView(saveButton)

        resultImage = ImageView(this)
        resultImage.adjustViewBounds = true
        resultImage.scaleType = ImageView.ScaleType.FIT_CENTER
        layout.addView(
            resultImage,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        firstButton.setOnClickListener { choosePhoto(1) }
        secondButton.setOnClickListener { choosePhoto(2) }
        combineButton.setOnClickListener { combinePhotos() }
        saveButton.setOnClickListener {
            val bitmap = resultImage.tag as? Bitmap
            if (bitmap != null) saveImage(bitmap)
        }

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun choosePhoto(number: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.type = "image/*"
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(intent, number)
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data?.data == null) return

        try {
            val uri = data.data!!
            val bitmap = contentResolver.openInputStream(uri).use {
                BitmapFactory.decodeStream(it)
            } ?: throw Exception("Не удалось открыть фото")

            if (requestCode == 1) {
                photo1 = bitmap
            } else if (requestCode == 2) {
                photo2 = bitmap
            }

            status.text =
                "Первое фото: ${if (photo1 != null) "готово" else "нет"}\n" +
                "Второе фото: ${if (photo2 != null) "готово" else "нет"}"

            combineButton.isEnabled = photo1 != null && photo2 != null

        } catch (e: Exception) {
            status.text = "Ошибка загрузки фотографии"
        }
    }

    private fun combinePhotos() {
        val first = photo1 ?: return
        val second = photo2 ?: return

        try {
            val height = 1000
            val width1 = (first.width.toFloat() / first.height * height).toInt()
            val width2 = (second.width.toFloat() / second.height * height).toInt()

            val scaled1 = Bitmap.createScaledBitmap(first, width1, height, true)
            val scaled2 = Bitmap.createScaledBitmap(second, width2, height, true)

            val result = Bitmap.createBitmap(
                width1 + width2,
                height,
                Bitmap.Config.ARGB_8888
            )

            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(scaled1, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.drawBitmap(
                scaled2,
                width1.toFloat(),
                0f,
                Paint(Paint.ANTI_ALIAS_FLAG)
            )

            resultImage.setImageBitmap(result)
            resultImage.tag = result
            status.text = "Фотографии объединены! Можно сохранить."
            findSaveButtonEnable(true)

        } catch (e: Exception) {
            status.text = "Ошибка объединения фотографий"
        }
    }

    private fun findSaveButtonEnable(enabled: Boolean) {
        val layout = resultImage.parent as? LinearLayout ?: return
        for (i in 0 until layout.childCount) {
            val view = layout.getChildAt(i)
            if (view is Button && view.text == "Сохранить в галерею") {
                view.isEnabled = enabled
            }
        }
    }

    private fun saveImage(bitmap: Bitmap) {
        try {
            val name = "MyAIStudio_" +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) +
                ".png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "Pictures/My AI Studio"
                    )
                }
            }

            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("Не удалось создать файл")

            contentResolver.openOutputStream(uri).use { stream ->
                if (stream == null || !bitmap.compress(
                        Bitmap.CompressFormat.PNG,
                        100,
                        stream
                    )
                ) {
                    throw Exception("Ошибка сохранения")
                }
            }

            status.text = "Сохранено в галерею: Pictures/My AI Studio"

        } catch (e: Exception) {
            status.text = "Не удалось сохранить фотографию"
        }
    }
}
