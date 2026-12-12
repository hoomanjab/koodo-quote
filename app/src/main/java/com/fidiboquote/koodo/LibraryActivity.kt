package com.fidiboquote.koodo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.importer.BookImportManager
import com.fidiboquote.koodo.reader.model.Book
import com.fidiboquote.koodo.reader.ui.SimpleTextWatcher

class LibraryActivity : AppCompatActivity() {
 private lateinit var db: LibraryDatabase
 private lateinit var list: LinearLayout
 private lateinit var search: EditText
 private val importer by lazy { BookImportManager(this, db) }
 private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
  uris.orEmpty().forEach { uri -> runCatching { importer.import(uri) }.onFailure { Toast.makeText(this,it.message ?: "Import failed",Toast.LENGTH_LONG).show() } }
  renderBooks()
 }
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  db=LibraryDatabase(this)
  val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(24,24,24,24);layoutDirection=View.LAYOUT_DIRECTION_RTL }
  val title=TextView(this).apply { text="کتابخانه";textSize=26f;gravity=Gravity.CENTER_VERTICAL;setPadding(0,0,0,18) }
  root.addView(title)
  val actions=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
  actions.addView(Button(this).apply { text="افزودن کتاب";setOnClickListener { picker.launch(arrayOf("*/*")) } },LinearLayout.LayoutParams(0,-2,1f))
  actions.addView(Button(this).apply { text="ساخت نقل‌قول";setOnClickListener { startActivity(Intent(this@LibraryActivity,MainActivity::class.java)) } },LinearLayout.LayoutParams(0,-2,1f))
  root.addView(actions)
  search=EditText(this).apply { hint="جست‌وجوی عنوان یا نویسنده";addTextChangedListener(SimpleTextWatcher { renderBooks() }) }
  root.addView(search)
  val scroll=ScrollView(this)
  list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
  scroll.addView(list)
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  setContentView(root)
  renderBooks()
 }
 private fun renderBooks() {
  if(!::list.isInitialized) return
  list.removeAllViews()
  db.books(if(::search.isInitialized) search.text.toString() else "").forEach { book ->
   val row=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(12,16,12,16);setBackgroundResource(android.R.drawable.list_selector_background) }
   row.addView(TextView(this).apply { text=book.title;textSize=18f })
   row.addView(TextView(this).apply { text=listOf(book.author,book.format.name, "${(book.progress*100).toInt()}%").filter{it.isNotBlank()}.joinToString(" · ");textSize=12f })
   row.setOnClickListener { startActivity(Intent(this,ReaderActivity::class.java).putExtra("book_id",book.id)) }
   row.setOnLongClickListener { androidx.appcompat.app.AlertDialog.Builder(this).setTitle(book.title).setItems(arrayOf("حذف از کتابخانه","علامت‌گذاری به‌عنوان خوانده‌شده")) { _,which ->
    if(which==0) { db.deleteBook(book.id);renderBooks() } else { db.saveProgress(book.id,"",1f,System.currentTimeMillis());renderBooks() }
   }.show();true }
   list.addView(row)
   list.addView(View(this).apply { setBackgroundColor(0x22000000);layoutParams=LinearLayout.LayoutParams(-1,1) })
  }
 }
}
