package com.myaistudio.app

import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var promptInput: EditText
    private var originalUri: Uri? = null
    private var secondUri: Uri? = null
    private var resultBitmap: Bitmap? = null
    private var serverUrl: String
        get() = getSharedPreferences("settings", MODE_PRIVATE).getString("server_url", "") ?: ""
        set(value) { getSharedPreferences("settings", MODE_PRIVATE).edit().putString("server_url", value.trim().trimEnd('/')).apply() }
    private var accessToken: String
        get() = getSharedPreferences("settings", MODE_PRIVATE).getString("access_token", "") ?: ""
        set(value) { getSharedPreferences("settings", MODE_PRIVATE).edit().putString("access_token", value.trim()).apply() }

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            originalUri = uri
            secondUri = null
            resultBitmap = null
            preview.setImageURI(uri)
            status.text = "Фотография выбрана"
        }
    }

    private val secondPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            secondUri = uri
            runAi("/v1/image/edit", listOfNotNull(originalUri, secondUri), promptTextOrDefault("Объедините людей с двух фотографий в одну естественную реалистичную фотографию. Используйте обоих людей как точные визуальные референсы. Максимально сохраните лица, возраст, телосложение и одежду."))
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
            textSize = 27f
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
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        layout.addView(status)
        promptInput = EditText(this).apply {
            hint = "Опишите, что нужно изменить на фото"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            setSingleLine(false)
            minLines = 2
            setPadding(12, 8, 12, 8)
        }
        layout.addView(promptInput, LinearLayout.LayoutParams(-1, -2))

        addButton(layout, "Настроить AI-сервер") { configureServer() }
        addButton(layout, "Выбрать фотографию") { imagePicker.launch("image/*") }
        addButton(layout, "Автоматически улучшить фото с AI") {
            val uri = originalUri
            if (uri == null) imagePicker.launch("image/*")
            else runAi("/v1/image/enhance", listOf(uri), promptTextOrDefault(""))
        }
        addButton(layout, "Изменить фото по описанию") {
            val uri = originalUri
            if (uri == null) imagePicker.launch("image/*")
            else runAi("/v1/image/edit", listOf(uri), promptTextOrDefault("Естественно отредактируйте фотографию, сохраняя внешность человека."))
        }
        addButton(layout, "Объединить две фотографии с AI") {
            if (originalUri == null) imagePicker.launch("image/*") else secondPicker.launch("image/*")
        }
        addButton(layout, "Оживить фотографию / создать видео") {
            val uri = originalUri
            if (uri == null) imagePicker.launch("image/*")
            else runAi("/v1/video/animate", listOf(uri), promptTextOrDefault("Небольшие естественные движения, не меняя внешность человека."))
        }
        addButton(layout, "Сохранить результат") { saveImage() }
        addButton(layout, "18+ раздел") {
            AlertDialog.Builder(this)
                .setTitle("18+")
                .setMessage("Только для совершеннолетних. Запрещено создавать сексуальные изображения несовершеннолетних или реальных людей без их согласия.")
                .setPositiveButton("Понятно", null).show()
        }
        addButton(layout, "Сбросить фото") {
            originalUri = null
            secondUri = null
            resultBitmap = null
            preview.setImageDrawable(null)
            status.text = "Выберите фотографию"
        }
        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun addButton(layout: LinearLayout, label: String, action: () -> Unit) {
        layout.addView(Button(this).apply {
            text = label
            textSize = 14f
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun promptTextOrDefault(default: String): String {
        return promptInput.text.toString().trim().ifBlank { default }
    }

    private fun configureServer() {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 8, 24, 0) }
        val field = EditText(this).apply {
            setText(serverUrl)
            hint = "https://ваш-сервер.onrender.com"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        val tokenField = EditText(this).apply {
            setText(accessToken)
            hint = "Код доступа к приложению"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        panel.addView(field)
        panel.addView(tokenField)
        AlertDialog.Builder(this)
            .setTitle("Подключение AI-сервера")
            .setMessage("Введите HTTPS-адрес сервера и отдельный код доступа. Ключ fal.ai в приложение не вводится.")
            .setView(panel)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                serverUrl = field.text.toString()
                accessToken = tokenField.text.toString()
                status.text = if (serverUrl.isBlank() || accessToken.isBlank()) "Нужно заполнить оба поля" else "Настройки сервера сохранены"
            }.show()
    }

    private fun runAi(path: String, uris: List<Uri>, prompt: String) {
        if (serverUrl.isBlank() || accessToken.isBlank()) {
            configureServer()
            return
        }
        status.text = "AI обрабатывает фотографию. Это может занять несколько минут…"
        setBusy(true)
        Thread {
            try {
                val json = AiApiClient.send(this, serverUrl, path, uris, prompt, accessToken)
                if (path.contains("video")) {
                    val videoUrl = json.optString("videoUrl")
                    runOnUiThread {
                        setBusy(false)
                        status.text = "Видео готово"
                        AlertDialog.Builder(this)
                            .setTitle("Видео готово")
                            .setMessage("Открыть готовое видео?")
                            .setNegativeButton("Позже", null)
                            .setPositiveButton("Открыть") { _, _ ->
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)))
                            }.show()
                    }
                } else {
                    val imageUrl = json.getString("imageUrl")
                    val bitmap = URL(imageUrl).openStream().use { BitmapFactory.decodeStream(it) }
                        ?: throw IllegalStateException("Не удалось загрузить результат")
                    runOnUiThread {
                        resultBitmap = bitmap
                        preview.setImageBitmap(bitmap)
                        status.text = "AI-обработка завершена. Можно сохранить результат."
                        setBusy(false)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Ошибка: ${e.message ?: "не удалось выполнить запрос"}"
                    setBusy(false)
                }
            }
        }.start()
    }

    private fun setBusy(busy: Boolean) {
        // Status text is the progress indicator; controls remain available for navigation.
    }

    private fun saveImage() {
        val bitmap = resultBitmap ?: run {
            status.text = "Сначала получите результат AI"
            return
        }
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "MyAIStudio_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyAIStudio")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Не удалось создать файл")
            contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                ?: throw IllegalStateException("Не удалось сохранить файл")
            status.text = "Фото сохранено в Pictures/MyAIStudio"
        } catch (e: Exception) {
            status.text = "Ошибка сохранения: ${e.message}"
        }
    }
}
