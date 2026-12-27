
package com.myaistudio.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private var firstPhoto: Bitmap? = null
    private var secondPhoto: Bitmap? = null
    private lateinit var photoInfo: TextView
    private lateinit var preview: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(24, 30, 24, 30)
        layout.setBackgroundColor(Color.rgb(245, 245, 250))

        val title = TextView(this)
        title.text = "My AI Studio"
        title.textSize = 30f
        title.setTextColor(Color.BLACK)
        title.gravity = Gravity.CENTER
        layout.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "Ваша личная AI-студия"
        subtitle.textSize = 18f
        subtitle.gravity = Gravity.CENTER
        layout.addView(subtitle)

        photoInfo = TextView(this)
        photoInfo.text = "Выберите две фотографии"
        photoInfo.textSize = 16f
        photoInfo.gravity = Gravity.CENTER
        layout.addView(photoInfo)

        preview = ImageView(this)
        preview.adjustViewBounds = true
        preview.scaleType = ImageView.ScaleType.FIT_CENTER
        layout.addView(
            preview,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                450
            )
        )

        addButton(layout, "Выбрать первое фото") {
            choosePhoto(1)
        }

        addButton(layout, "Выбрать второе фото") {
            choosePhoto(2)
        }

        addButton(layout, "Объединить фотографии") {
            combinePhotos()
        }

        addButton(layout, "Улучшить фото до 4K") {
            message("Функция будет подключена")
        }

        addButton(layout, "Оживить фотографию") {
            message("Функция будет подключена")
        }

        addButton(layout, "Создать видео") {
            message("Функция будет подключена")
        }

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun choosePhoto(number: Int) {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        startActivityForResult(intent, number)
    }

    private fun addButton(
        layout: LinearLayout,
        text: String,
        action: () -> Unit
    ) {
        val button = Button(this)
        button.text = text
        button.textSize = 16f
        button.setOnClickListener { action() }
        layout.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun combinePhotos() {
        val first = firstPhoto
        val second = secondPhoto

        if (first == null || second == null) {
            message("Сначала выберите обе фотографии")
            return
        }

        try {
            val a = resizePhoto(first)
            val b = resizePhoto(second)

            val width = a.width + b.width
            val height = maxOf(a.height, b.height)

            val result = Bitmap.createBitmap(
                width, height, Bitmap.Config.ARGB_8888
            )

            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(a, 0f, (height - a.height) / 2f, paint)
            canvas.drawBitmap(
                b,
                a.width.toFloat(),
                (height - b.height) / 2f,
                paint
            )

            preview.setImageBitmap(result)
            photoInfo.text = "Фотографии успешно объединены!"
            message("Готово!")

        } catch (e: Exception) {
            message("Не удалось объединить фотографии")
        }
    }

    private fun resizePhoto(source: Bitmap): Bitmap {
        val maxHeight = 1200
        if (source.height <= maxHeight) return source

        val ratio = maxHeight.toFloat() / source.height
        val newWidth = (source.width * ratio).toInt().coerceAtLeast(1)

        return Bitmap.createScaledBitmap(
            source, newWidth, maxHeight, true
        )
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data?.data == null) return

        try {
            val uri: Uri = data.data!!
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            }

            if (bitmap == null) {
                message("Не удалось открыть фотографию")
                return
            }

            if (requestCode == 1) {
                firstPhoto = bitmap
                photoInfo.text = "Первое фото выбрано"
            } else if (requestCode == 2) {
                secondPhoto = bitmap
                photoInfo.text = "Второе фото выбрано"
            }

        } catch (e: Exception) {
            message("Ошибка загрузки фотографии")
        }
    }

    private fun message(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
