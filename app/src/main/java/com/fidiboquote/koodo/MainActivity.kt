package com.fidiboquote.koodo

import android.content.ContentValues
import android.content.Context
import android.content.res.ColorStateList
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile
import android.net.Uri
import android.text.Html
import java.util.zip.ZipInputStream
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class QuoteTheme(
    val name: String,
    val bg: Int,
    val text: Int,
    val meta: Int,
    val accent: Int,
    val border: Int
)

class MainActivity : AppCompatActivity() {

    private val themes = listOf(
        QuoteTheme("زرشکی اصیل", Color.parseColor("#6B1D2F"), Color.parseColor("#FDF6EC"), Color.parseColor("#E6C2C7"), Color.parseColor("#DAAF6B"), Color.parseColor("#9E4F60")),
        QuoteTheme("سبز کله‌غازی", Color.parseColor("#0F3D3E"), Color.parseColor("#F4F1EA"), Color.parseColor("#B5CECE"), Color.parseColor("#D4A373"), Color.parseColor("#3A6869")),
        QuoteTheme("سرمه‌ای لاجوردی", Color.parseColor("#162447"), Color.parseColor("#F6F4EF"), Color.parseColor("#B8C5E0"), Color.parseColor("#E0A96D"), Color.parseColor("#3B4B75")),
        QuoteTheme("قهوه‌ای اسپرسو", Color.parseColor("#2C1E18"), Color.parseColor("#F7EFE5"), Color.parseColor("#D6C3B3"), Color.parseColor("#D48C5A"), Color.parseColor("#57433A")),
        QuoteTheme("زیتونی تیره", Color.parseColor("#2B331F"), Color.parseColor("#F5F3EB"), Color.parseColor("#C4CCB3"), Color.parseColor("#D4A373"), Color.parseColor("#505A40")),
        QuoteTheme("ذغالی کلاسیک", Color.parseColor("#1C1E21"), Color.parseColor("#F3F2EE"), Color.parseColor("#A8ABB2"), Color.parseColor("#C9A66B"), Color.parseColor("#3B3E44")),
        QuoteTheme("کاغذ کاهی", Color.parseColor("#F6EFE2"), Color.parseColor("#2B2118"), Color.parseColor("#6E5A48"), Color.parseColor("#8B2635"), Color.parseColor("#DCCDB7")),
        QuoteTheme("عاجی کتابی", Color.parseColor("#FAF8F5"), Color.parseColor("#1F2421"), Color.parseColor("#5C6460"), Color.parseColor("#0F4C4C"), Color.parseColor("#DFDCD7")),
        QuoteTheme("عنابی مخملی", Color.parseColor("#4A1525"), Color.parseColor("#FAF3EC"), Color.parseColor("#DFB8C2"), Color.parseColor("#E2B478"), Color.parseColor("#7A3A4E")),
        QuoteTheme("آلبالویی عمیق", Color.parseColor("#581C38"), Color.parseColor("#FDF4F7"), Color.parseColor("#E4BCCB"), Color.parseColor("#E6B89C"), Color.parseColor("#884464")),
        QuoteTheme("شرابی تیره", Color.parseColor("#3B0D16"), Color.parseColor("#F9F1EC"), Color.parseColor("#D8B4BA"), Color.parseColor("#D4A373"), Color.parseColor("#68303B")),
        QuoteTheme("بادمجانی اصیل", Color.parseColor("#361D32"), Color.parseColor("#F8F2F7"), Color.parseColor("#D5C0D2"), Color.parseColor("#DFB67E"), Color.parseColor("#61425C")),
        QuoteTheme("بنفش شاه‌توتی", Color.parseColor("#2E1A47"), Color.parseColor("#F6F3FA"), Color.parseColor("#C9BFE0"), Color.parseColor("#E0B973"), Color.parseColor("#573E75")),
        QuoteTheme("نیلی ایرانی", Color.parseColor("#1E2952"), Color.parseColor("#F5F7FA"), Color.parseColor("#BBC5E2"), Color.parseColor("#DEB887"), Color.parseColor("#465484")),
        QuoteTheme("آبی پروس", Color.parseColor("#0B2545"), Color.parseColor("#F3F6FA"), Color.parseColor("#B4C7DF"), Color.parseColor("#D9A86C"), Color.parseColor("#335074")),
        QuoteTheme("آبی نفتی", Color.parseColor("#13313D"), Color.parseColor("#F2F6F7"), Color.parseColor("#B2CAD2"), Color.parseColor("#D9A46E"), Color.parseColor("#3A5D6B")),
        QuoteTheme("سبز یشمی تیره", Color.parseColor("#11382B"), Color.parseColor("#F3F8F5"), Color.parseColor("#B5D1C5"), Color.parseColor("#D7B274"), Color.parseColor("#386455")),
        QuoteTheme("سبز خزه‌ای", Color.parseColor("#243B2E"), Color.parseColor("#F4F7F4"), Color.parseColor("#BDCFC4"), Color.parseColor("#D4A86E"), Color.parseColor("#496555")),
        QuoteTheme("سبز مریم‌گلی تیره", Color.parseColor("#2F3E34"), Color.parseColor("#F5F7F4"), Color.parseColor("#C3CEC6"), Color.parseColor("#D9AE78"), Color.parseColor("#54665A")),
        QuoteTheme("مسی سوخته", Color.parseColor("#5C2C1D"), Color.parseColor("#FAF3ED"), Color.parseColor("#DFC2B6"), Color.parseColor("#E5B97E"), Color.parseColor("#885140")),
        QuoteTheme("سفالی / آجری", Color.parseColor("#6E2E20"), Color.parseColor("#FBF4EE"), Color.parseColor("#E5C6BC"), Color.parseColor("#E8C388"), Color.parseColor("#9A5445")),
        QuoteTheme("خردلی عمیق", Color.parseColor("#594214"), Color.parseColor("#FBF7EC"), Color.parseColor("#E0D0AC"), Color.parseColor("#F0CF85"), Color.parseColor("#856A36")),
        QuoteTheme("شکلاتی تیره", Color.parseColor("#362419"), Color.parseColor("#F7F1EA"), Color.parseColor("#D2C1B4"), Color.parseColor("#D8A473"), Color.parseColor("#5E4739")),
        QuoteTheme("دودی / گرافیتی", Color.parseColor("#2B2D31"), Color.parseColor("#F4F4F2"), Color.parseColor("#B5B8BE"), Color.parseColor("#D1AF72"), Color.parseColor("#4D5056")),
        QuoteTheme("مشکی جوهر", Color.parseColor("#0F1115"), Color.parseColor("#F5F5F3"), Color.parseColor("#9EA3AE"), Color.parseColor("#C9A66B"), Color.parseColor("#30343C")),
        QuoteTheme("کرم وانیلی", Color.parseColor("#F3E9D2"), Color.parseColor("#2A2118"), Color.parseColor("#6B5B4A"), Color.parseColor("#7A2332"), Color.parseColor("#D5C6AA")),
        QuoteTheme("کتان خاکی", Color.parseColor("#EAE0D5"), Color.parseColor("#26201B"), Color.parseColor("#665A4F"), Color.parseColor("#144545"), Color.parseColor("#CCBEB0")),
        QuoteTheme("صورتی چرک ملایم", Color.parseColor("#F2E2E2"), Color.parseColor("#2D181B"), Color.parseColor("#6E4B50"), Color.parseColor("#7D2335"), Color.parseColor("#D6BEBE"))
    )

    private var selectedThemeIdx = 0
    private val libraryPrefs by lazy { getSharedPreferences("fidibo_koodo_prefs", Context.MODE_PRIVATE) }
    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            libraryPrefs.edit().putString("library_tree_uri", uri.toString()).apply()
            Toast.makeText(this, "پوشهٔ کتابخانه ثبت شد", Toast.LENGTH_SHORT).show()
            showLibraryBooks()
        }
    }
    private var lastBitmap: Bitmap? = null

    private val uiInk = Color.parseColor("#111014")
    private val uiPanel = Color.parseColor("#211E25")
    private val uiPaper = Color.parseColor("#F3EADC")
    private val uiAmber = Color.parseColor("#D8A45E")
    private fun styleField(field: EditText) {
        field.setTextColor(uiPaper)
        field.setHintTextColor(Color.parseColor("#A79B91"))
        field.setPadding(18, 16, 18, 16)
        field.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(uiPanel); cornerRadius = 16f; setStroke(1, Color.parseColor("#49414A"))
        }
    }
    private fun styleButton(button: Button, primary: Boolean = false) {
        button.setTextColor(if (primary) uiInk else uiPaper)
        button.backgroundTintList = ColorStateList.valueOf(if (primary) uiAmber else Color.parseColor("#39313A"))
        button.isAllCaps = false
    }

    private lateinit var previewImg: ImageView
    private lateinit var etQuote: EditText
    private lateinit var etTitle: EditText
    private lateinit var etAuthor: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        window.statusBarColor = uiInk
        window.navigationBarColor = uiInk

        val prefs = getSharedPreferences("fidibo_koodo_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply { setBackgroundColor(uiInk) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 36)
            setBackgroundColor(uiInk)
        }
        scroll.addView(root)
        setContentView(scroll)

        val studioTitle = TextView(this).apply {
            text = "AFTER HOURS  /  QUOTE STUDIO"
            textSize = 11f
            setTextColor(uiAmber)
            setPadding(0, 0, 0, 18)
        }
        root.addView(studioTitle)

        previewImg = ImageView(this).apply {
            adjustViewBounds = true
            background = android.graphics.drawable.GradientDrawable().apply { setColor(uiPanel); cornerRadius = 18f }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 28 }
        }
        root.addView(previewImg)

        etQuote = EditText(this).apply {
            hint = "متن نقل‌قول..."
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
        }
        etTitle = EditText(this).apply {
            hint = "نام کتاب"
            setText(prefs.getString("book_title", ""))
        }
        etAuthor = EditText(this).apply {
            hint = "نویسنده / مترجم"
            setText(prefs.getString("book_author", ""))
        }
        val libraryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnChooseBook = Button(this).apply {
            text = "انتخاب کتاب از کتابخانه"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setOnClickListener {
                if (libraryPrefs.getString("library_tree_uri", null) == null) {
                    folderPicker.launch(null)
                } else {
                    showLibraryBooks()
                }
            }
        }
        val btnChooseFolder = Button(this).apply {
            text = "انتخاب پوشه"
            setOnClickListener { folderPicker.launch(null) }
        }
        libraryRow.addView(btnChooseBook)
        libraryRow.addView(btnChooseFolder)
        styleButton(btnChooseBook, true); styleButton(btnChooseFolder)
        root.addView(libraryRow)

        styleField(etQuote); styleField(etTitle); styleField(etAuthor)
        etQuote.setHint("متن نقل‌قول…")
        root.addView(etQuote)
        root.addView(etTitle)
        root.addView(etAuthor)

        // Color swatches horizontal row
        val swatchScroll = HorizontalScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20; bottomMargin = 20 }
        }
        val swatchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        themes.forEachIndexed { idx, t ->
            val btn = Button(this).apply {
                setBackgroundColor(t.bg)
                layoutParams = LinearLayout.LayoutParams(96, 72).apply { marginEnd = 14 }
                setOnClickListener {
                    selectedThemeIdx = idx
                    renderCard()
                }
            }
            swatchRow.addView(btn)
        }
        swatchScroll.addView(swatchRow)
        root.addView(swatchScroll)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnSave = Button(this).apply {
            text = "ذخیره در گالری"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 12 }
            setOnClickListener {
                prefs.edit()
                    .putString("book_title", etTitle.text.toString())
                    .putString("book_author", etAuthor.text.toString())
                    .apply()
                renderCard()
                saveToGallery()
            }
        }
        val btnShare = Button(this).apply {
            text = "اشتراک‌گذاری"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                prefs.edit()
                    .putString("book_title", etTitle.text.toString())
                    .putString("book_author", etAuthor.text.toString())
                    .apply()
                renderCard()
                shareCard()
            }
        }
        styleButton(btnSave, true); styleButton(btnShare)
        btnRow.addView(btnSave)
        btnRow.addView(btnShare)
        root.addView(btnRow)

        val btnRefresh = Button(this).apply {
            text = "به‌روزرسانی پیش‌نمایش"
            setOnClickListener { renderCard() }
        }
        styleButton(btnRefresh)
        root.addView(btnRefresh)

        handleIncomingIntent(intent)
        renderCard()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) {
            handleIncomingIntent(intent)
            renderCard()
        }
    }

    private fun handleIncomingIntent(intent: Intent) {
        val incoming = when (intent.action) {
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            else -> null
        }
        val detectedTitle = intent.getStringExtra("book_title")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("book_filename")?.substringBeforeLast(".")?.takeIf { it.isNotBlank() }
        detectedTitle?.let { etTitle.setText(it) }
        intent.getStringExtra("book_author")?.takeIf { it.isNotBlank() }?.let { etAuthor.setText(it) }
        if (!incoming.isNullOrBlank()) {
            etQuote.setText(incoming.trim())
        } else if (etQuote.text.isBlank()) {
            etQuote.setText("ارزش هر کتاب به اندازه‌ی پرسش‌هایی است که در ذهن ما بیدار می‌کند.")
        }
    }

    private fun showLibraryBooks() {
        val rawUri = libraryPrefs.getString("library_tree_uri", null)
        val tree = rawUri?.let { DocumentFile.fromTreeUri(this, Uri.parse(it)) }
        if (tree == null || !tree.canRead()) {
            Toast.makeText(this, "به پوشهٔ انتخاب‌شده دسترسی ندارم؛ دوباره انتخابش کن.", Toast.LENGTH_LONG).show()
            folderPicker.launch(null)
            return
        }

        val books = mutableListOf<DocumentFile>()
        fun collect(folder: DocumentFile, depth: Int) {
            if (depth > 5) return
            folder.listFiles().forEach { file ->
                if (file.isDirectory) collect(file, depth + 1)
                else {
                    val ext = file.name?.substringAfterLast('.', "")?.lowercase().orEmpty()
                    if (ext in setOf("epub", "pdf", "mobi", "azw3", "fb2", "txt", "cbz")) books.add(file)
                }
            }
        }
        collect(tree, 0)

        if (books.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("کتابی پیدا نشد")
                .setMessage("در این پوشه فایلی با قالب EPUB، PDF، MOBI، AZW3، FB2 یا TXT پیدا نکردم. اگر کتاب‌ها داخل زیرپوشه‌اند، مطمئن شو پوشهٔ اصلی کتابخانه را انتخاب کرده‌ای.")
                .setPositiveButton("انتخاب پوشهٔ دیگر") { _, _ -> folderPicker.launch(null) }
                .setNegativeButton("باشه", null)
                .show()
            return
        }

        val labels = books.map { it.name ?: "کتاب بدون نام" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("کتاب موردنظر را انتخاب کن")
            .setItems(labels) { _, which ->
                val file = books[which]
                val fallbackTitle = file.name.orEmpty().substringBeforeLast('.')
                val metadata = if (file.name?.endsWith(".epub", true) == true) readEpubMetadata(file) else null
                etTitle.setText(metadata?.first?.takeIf { it.isNotBlank() } ?: fallbackTitle)
                etAuthor.setText(metadata?.second.orEmpty())
                renderCard()
                Toast.makeText(this, "کتاب انتخاب شد", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("انصراف", null)
            .show()
    }

    private fun readEpubMetadata(file: DocumentFile): Pair<String, String>? {
        return try {
            val input = contentResolver.openInputStream(file.uri) ?: return null
            var opf = ""
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".opf", true)) {
                        opf = zip.readBytes().toString(Charsets.UTF_8)
                        break
                    }
                    entry = zip.nextEntry
                }
            }
            if (opf.isBlank()) return null
            fun extract(tag: String): String {
                val regex = Regex("<(?:\\w+:)?$tag\\b[^>]*>(.*?)</(?:\\w+:)?$tag\\s*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                val value = regex.find(opf)?.groupValues?.getOrNull(1)?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
                return Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString().trim()
            }
            extract("title") to extract("creator")
        } catch (_: Exception) {
            null
        }
    }

    private fun renderCard() {
        val theme = themes[selectedThemeIdx]
        val raw = etQuote.text.toString().trim()
        val display = if (raw.isNotEmpty() && !raw.startsWith("«")) "«$raw»" else raw.ifEmpty { "متن نقل‌قول" }

        var size = 1080
        var fontSizePx = 50f
        val minFontPx = 34f

        fun buildLayout(w: Int, fPx: Float): StaticLayout {
            val padX = (w * 0.088f).toInt()
            val contentW = w - padX * 2
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.text
                textSize = fPx
                typeface = Typeface.DEFAULT
            }
            val builder = StaticLayout.Builder.obtain(display, 0, display.length, paint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.45f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
            }
            return builder.build()
        }

        var layout = buildLayout(size, fontSizePx)
        while (true) {
            val padTop = (size * 0.085f).toInt()
            val padBottom = (size * 0.072f).toInt()
            val qSpace = (size * 0.068f).toInt()
            val footerH = (size * 0.115f).toInt()
            val maxBodyH = size - padTop - qSpace - padBottom - footerH - (size * 0.04f).toInt()
            if (layout.height <= maxBodyH) break
            if (fontSizePx > minFontPx) {
                fontSizePx = (fontSizePx - 2f).coerceAtLeast(minFontPx)
            } else {
                size = (size * 1.15f).toInt()
            }
            layout = buildLayout(size, fontSizePx)
        }

        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(theme.bg)

        val padX = size * 0.088f
        val padTop = size * 0.085f
        val padBottom = size * 0.072f
        val qSpace = size * 0.068f
        val footerH = size * 0.115f
        val footerTop = size - padBottom - footerH

        // Guillemet
        val qPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent
            alpha = 85
            textSize = size * 0.055f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("«", size - padX, padTop + size * 0.04f, qPaint)

        // Body
        val availTop = padTop + qSpace
        val availBottom = footerTop - size * 0.035f
        val startY = availTop + maxOf(0f, (availBottom - availTop - layout.height) / 2f)
        canvas.save()
        canvas.translate(padX, startY)
        layout.draw(canvas)
        canvas.restore()

        // Divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.border
            strokeWidth = maxOf(2f, size / 540f)
        }
        canvas.drawLine(padX, footerTop, size - padX, footerTop, divPaint)

        // Book title & author
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.text
            textSize = size * 0.028f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(etTitle.text.toString().ifBlank { "عنوان کتاب" }, size - padX, footerTop + size * 0.048f, titlePaint)

        val author = etAuthor.text.toString().trim()
        if (author.isNotEmpty()) {
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.meta
                textSize = size * 0.022f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(author, size - padX, footerTop + size * 0.088f, metaPaint)
        }

        lastBitmap = bmp
        previewImg.setImageBitmap(bmp)
    }

    private fun saveToGallery() {
        val bmp = lastBitmap ?: return
        val filename = "fidibo_quote_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FidiboQuotes")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                Toast.makeText(this, "در گالری ذخیره شد", Toast.LENGTH_SHORT).show()
            }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "FidiboQuotes")
            dir.mkdirs()
            val file = File(dir, filename)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(this, "ذخیره شد: ${file.absolutePath}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareCard() {
        val bmp = lastBitmap ?: return
        val file = File(cacheDir, "quote_share.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "اشتراک‌گذاری نقل‌قول"))
    }
}
