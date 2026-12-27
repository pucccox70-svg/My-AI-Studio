package com.myaistudio.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.view.Gravity
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {

    private lateinit var photoInfo: TextView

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
        photoInfo.text = "Фотография пока не выбрана"
        photoInfo.gravity = Gravity.CENTER
        photoInfo.textSize = 16f
        layout.addView(photoInfo)

        addButton(layout, "Выбрать фотографию") {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            startActivityForResult(intent, 100)
        }

        addButton(layout, "Объединить фотографии") {
            message("Функция будет подключена")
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

        setContentView(layout)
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

    private fun message(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            photoInfo.text = "Фотография выбрана!"
        }
    }
}
