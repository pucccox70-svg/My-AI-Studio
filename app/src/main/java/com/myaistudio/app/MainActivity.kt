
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
    private lateinit var saveButton: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.rgb(248, 249, 252))
        }

        val title = TextView(this).apply {
            text = "MY AI STUDIO"
            textSize = 27f
            setTextColor(Color.rgb(30, 35, 50))
            gravity = Gravity.CENTER
        }
        page.addView(title)

        val subtitle = TextView(this).apply {
            text = "Фото-студия на Вашем Android"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 18)
        }
        page.addView(subtitle)

        addSection(page, "ДОСТУПНЫЕ ИНСТРУМЕНТЫ")
        addFeatureCard(page, "Объединить два фото", "Выберите две фотографии и сохраните общий коллаж.")
        addFeatureCard(page, "AI-редактор фото", "Подключение ИИ-сервиса пока не настроено.")
        addFeatureCard(page, "Удаление фона и объектов", "Функция появится после подключения ИИ-сервиса.")
        addFeatureCard(page, "Создание изображения по тексту", "Функция появится после подключения генератора.")
        addFeatureCard(page, "Оживление фото и короткие видео", "Функция появится после подключения видеосервиса.")
        addFeatureCard(page, "Раздел 18+", "Только законный контент с совершеннолетними участниками и их согласием.")

        addSection(page, "ОБЪЕДИНЕНИЕ ФОТО")

        val firstButton = Button(this).apply {
            text = "Выбрать первое фото"
        }
        val secondButton = Button(this).apply {
            text = "Выбрать второе фото"
        }

        combineButton = Button(this).apply {
            text = "Объединить фотографии"
            isEnabled = false
        }

        saveButton = Button(this).apply {
            text = "Сохранить в галерею"
            isEnabled = false
        }

        status = TextView(this).apply {
            text = "Выберите две фотографии"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            setPadding(4, 12, 4, 12)
        }

        resultImage = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        page.addView(firstButton)
        page.addView(secondButton)
        page.addView(status)
        page.addView(combineButton)
        page.addView(saveButton)

        page.addView(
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
            (resultImage.tag as? Bitmap)?.let { saveImage(it) }
        }

        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun addSection(parent: LinearLayout, text: String) {
        parent.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.rgb(70, 90, 130))
            setPadding(0, 18, 0, 8)
        })
    }

    private fun addFeatureCard(
        parent: LinearLayout,
        heading: String,
        detail: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.WHITE)
        }

        card.addView(TextView(this).apply {
            text = heading
            textSize = 17f
            setTextColor(Color.rgb(30, 35, 50))
        })

        card.addView(TextView(this).apply {
            text = detail
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(0, 4, 0, 0)
        })

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = 8
        parent.addView(card, params)
    }

    private fun choosePhoto(number: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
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
            val bitmap = contentResolver.openInputStream(data.data!!).use {
                BitmapFactory.decodeStream(it)
            } ?: throw Exception("Cannot decode image")

            if (requestCode == 1) photo1 = bitmap
            if (requestCode == 2) photo2 = bitmap

            status.text =
                "Первое фото: ${if (photo1 != null) "готово" else "не выбрано"}\n" +
                "Второе фото: ${if (photo2 != null) "готово" else "не выбрано"}"

            combineButton.isEnabled = photo1 != null && photo2 != null

        } catch (_: Exception) {
            status.text = "Не удалось открыть фотографию."
        }
    }

    private fun combinePhotos() {
        val first = photo1 ?: return
        val second = photo2 ?: return

        try {
            val targetHeight = 1000

            val w1 = (first.width.toFloat() / first.height * targetHeight)
                .toInt().coerceAtLeast(1)

            val w2 = (second.width.toFloat() / second.height * targetHeight)
                .toInt().coerceAtLeast(1)

            val a = Bitmap.createScaledBitmap(first, w1, targetHeight, true)
            val b = Bitmap.createScaledBitmap(second, w2, targetHeight, true)

            val result = Bitmap.createBitmap(
                w1 + w2,
                targetHeight,
                Bitmap.Config.ARGB_8888
            )

            val canvas = Canvas(result)
            canvas.drawColor(Color.WHITE)

            val paint = Paint(
                Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG
            )

            canvas.drawBitmap(a, 0f, 0f, paint)
            canvas.drawBitmap(b, w1.toFloat(), 0f, paint)

            resultImage.setImageBitmap(result)
            resultImage.tag = result

            status.text = "Готово. Можно сохранить результат."
            saveButton.isEnabled = true

        } catch (_: Exception) {
            status.text = "Не удалось объединить фотографии."
        }
    }

    private fun saveImage(bitmap: Bitmap) {
        try {
            val filename = "MyAIStudio_" +
                SimpleDateFormat(
                    "yyyyMMdd_HHmmss",
                    Locale.US
                ).format(Date()) + ".png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "Pictures/My AI Studio"
                    )
                }
            }

            val uri: Uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("MediaStore insert failed")

            contentResolver.openOutputStream(uri).use { stream ->
                if (stream == null || !bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    stream
                )) {
                    throw Exception("Image write failed")
                }
            }

            status.text = "Сохранено в галерею: Pictures/My AI Studio"

        } catch (_: Exception) {
            status.text = "Не удалось сохранить фотографию."
        }
    }
}


            
            
