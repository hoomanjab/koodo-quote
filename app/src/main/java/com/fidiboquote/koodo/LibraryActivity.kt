package com.fidiboquote.koodo

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.importer.BookImportManager
import com.fidiboquote.koodo.reader.net.OpdsClient
import com.fidiboquote.koodo.reader.net.WebDavSync
import com.fidiboquote.koodo.reader.data.AnnotationExportManager
import com.fidiboquote.koodo.reader.security.PinLockManager
import com.fidiboquote.koodo.reader.ui.SimpleTextWatcher

class LibraryActivity:AppCompatActivity(){
 private lateinit var db:LibraryDatabase
 private lateinit var list:LinearLayout
 private lateinit var search:EditText
 private var sortMode="recent"
 private var unlockedForSession=false
 private val importer by lazy{BookImportManager(this,db)}
 private val fontPicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  uris.orEmpty().forEach{uri->runCatching{com.fidiboquote.koodo.reader.data.FontManager.importFont(this,uri)}.onFailure{Toast.makeText(this,it.message?:"Font import failed",Toast.LENGTH_LONG).show()}}
  Toast.makeText(this,"Fonts added to reader",Toast.LENGTH_SHORT).show()
 }
 private val backupExport=registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
  if(uri!=null){db.close();val result=runCatching{com.fidiboquote.koodo.reader.data.BackupManager.export(this,uri)};db=LibraryDatabase(this);result.onSuccess{Toast.makeText(this,"Backup saved",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Backup failed",Toast.LENGTH_LONG).show()}}
 }
 private val backupImport=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null){db.close();val result=runCatching{com.fidiboquote.koodo.reader.data.BackupManager.restore(this,uri)};db=LibraryDatabase(this);result.onSuccess{renderBooks();Toast.makeText(this,"Backup restored",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Restore failed",Toast.LENGTH_LONG).show()}}
 }
 private val markdownExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"md")}.onSuccess{Toast.makeText(this,"Annotations exported.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val htmlExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/html")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"html")}.onSuccess{Toast.makeText(this,"HTML file saved.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val txtExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"txt")}.onSuccess{Toast.makeText(this,"Text file saved.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val csvExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"csv")}.onSuccess{Toast.makeText(this,"CSV file saved.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val picker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  uris.orEmpty().forEach{uri->runCatching{importer.import(uri)}.onFailure{Toast.makeText(this,it.message?:"Import failed",Toast.LENGTH_LONG).show()}}
  renderBooks()
 }
 private fun dp(value:Int)= (value*resources.displayMetrics.density).toInt()
 private val ink=Color.rgb(16,16,20)
 private val panel=Color.rgb(29,28,34)
 private val wine=Color.rgb(103,27,45)
 private val scarlet=Color.rgb(199,67,78)
 private val amber=Color.rgb(216,164,94)
 private val paper=Color.rgb(242,231,211)
 private val muted=Color.rgb(157,148,140)

 private fun label(value:String,size:Float,color:Int=paper,bold:Boolean=false)=TextView(this).apply{
  text=value;textSize=size;setTextColor(color);if(bold)typeface=Typeface.DEFAULT_BOLD
  gravity=Gravity.CENTER_VERTICAL
 }
 private fun rounded(color:Int,radius:Int=18,stroke:Int=0)=android.graphics.drawable.GradientDrawable().apply{
  setColor(color);cornerRadius=dp(radius).toFloat();if(stroke!=0)setStroke(dp(1),stroke)
 }
 private fun actionChip(title:String,onClick:()->Unit)=TextView(this).apply{
  text=title;textSize=13f;setTextColor(paper);gravity=Gravity.CENTER
  setPadding(dp(15),dp(11),dp(15),dp(11));background=rounded(panel,22,0xFF39343B.toInt())
  setOnClickListener{onClick()}
  layoutParams=LinearLayout.LayoutParams(-2,-2).apply{marginEnd=dp(8)}
 }
 private fun showToolsMenu(){
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Control Center")
   .setItems(arrayOf("Collections","Reading statistics","AI settings","Import TTF / OTF fonts","Export notes & highlights","PIN lock settings","Online catalog (OPDS)","Cloud sync (WebDAV)","Backup & restore","Quote Studio")){_,which->when(which){
    0->showCollections();1->showStats();2->AiSettingsDialog.show(this);3->fontPicker.launch(arrayOf("font/ttf","font/otf","application/octet-stream"))
    4->showAnnotationExport();5->showPinSettings();6->showOpdsDialog();7->showWebDavDialog()
    8->androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Library backup").setItems(arrayOf("Create backup","Restore backup")){_,i->if(i==0)backupExport.launch("Reader-Backup-${System.currentTimeMillis()}.zip")else backupImport.launch(arrayOf("application/zip","application/octet-stream"))}.show()
    9->startActivity(Intent(this,MainActivity::class.java))
   }}.setNegativeButton("Close",null).show()
 }

 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState);db=LibraryDatabase(this)
  window.statusBarColor=ink;window.navigationBarColor=ink
  window.decorView.systemUiVisibility=0
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(ink);layoutDirection=View.LAYOUT_DIRECTION_RTL}
  val scroll=ScrollView(this).apply{clipToPadding=false;setPadding(dp(20),dp(16),dp(20),dp(28))}
  val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  scroll.addView(content)
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))

  val top=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val brand=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
  brand.addView(label("AFTER HOURS  /  READER",10f,amber,true))
  brand.addView(label("LIBRARY",30f,paper,true))
  brand.addView(label("YOUR PERSONAL READING ROOM",12f,muted))
  top.addView(brand)
  val tools=TextView(this).apply{text="•••";textSize=23f;gravity=Gravity.CENTER;setTextColor(paper);background=rounded(panel,18);layoutParams=LinearLayout.LayoutParams(dp(48),dp(48));setOnClickListener{showToolsMenu()}}
  top.addView(tools);content.addView(top)

  val hero=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(20),dp(20),dp(20))
   background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(wine,Color.rgb(43,25,34))).apply{cornerRadius=dp(22).toFloat()}
   layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(22);bottomMargin=dp(20)}
  }
  hero.addView(label("THE PRIVATE READING ROOM",10f,amber,true))
  hero.addView(label("Every book opens another world.",23f,paper,true).apply{setPadding(0,dp(8),0,dp(5))})
  hero.addView(label("Keep your books. Pick up where you left off.",12f,0xFFE2D3C9.toInt()))
  val heroActions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val add=TextView(this).apply{text="＋  Add book";textSize=14f;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER;setPadding(dp(16),dp(11),dp(16),dp(11));background=rounded(amber,14);setOnClickListener{picker.launch(arrayOf("*/*"))}}
  heroActions.addView(add)
  heroActions.addView(TextView(this).apply{text="Quote Studio ↗";textSize=13f;setTextColor(paper);gravity=Gravity.CENTER;setPadding(dp(14),dp(11),dp(14),dp(11));setOnClickListener{startActivity(Intent(this@LibraryActivity,MainActivity::class.java))}})
  hero.addView(heroActions.apply{setPadding(0,dp(14),0,0)})
  content.addView(hero)

  val searchRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=rounded(panel,15);setPadding(dp(12),0,dp(12),0)}
  search=EditText(this).apply{
   hint="Search titles or authors";textSize=14f;setTextColor(paper);setHintTextColor(muted)
   setSingleLine(true);background=null;setPadding(dp(6),dp(13),dp(6),dp(13))
  }
  searchRow.addView(label("⌕",23f,amber,true))
  searchRow.addView(search,LinearLayout.LayoutParams(0,-2,1f))
  content.addView(searchRow)

  val section=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(22),0,dp(10))}
  section.addView(label("Your Library",18f,paper,true),LinearLayout.LayoutParams(0,-2,1f))
  section.addView(label("YOUR LIBRARY",9f,muted,true))
  content.addView(section)

  val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val sort=Spinner(this).apply{
   adapter=ArrayAdapter(this@LibraryActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Recently read","Title","Author","Date added","Progress"))
   onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
    override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
    override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){sortMode=listOf("recent","title","author","added","progress")[position];renderBooks()}
   }
  }
  controls.addView(sort,LinearLayout.LayoutParams(0,-2,1f))
  controls.addView(actionChip("Collections"){showCollections()})
  content.addView(controls)
  list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  content.addView(list)
  val shortcuts=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false}
  val shortcutRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(0,dp(20),0,dp(6))}
  shortcutRow.addView(actionChip("AI tools"){AiSettingsDialog.show(this@LibraryActivity)})
  shortcutRow.addView(actionChip("OPDS"){showOpdsDialog()})
  shortcutRow.addView(actionChip("WebDAV"){showWebDavDialog()})
  shortcutRow.addView(actionChip("Backup"){backupExport.launch("Reader-Backup-${System.currentTimeMillis()}.zip")})
  shortcutRow.addView(actionChip("Fonts"){fontPicker.launch(arrayOf("font/ttf","font/otf","application/octet-stream"))})
  shortcuts.addView(shortcutRow);content.addView(shortcuts)
  search.addTextChangedListener(SimpleTextWatcher{renderBooks()})
  setContentView(root);renderBooks()
 }
 private fun renderBooks(){
  if(!::list.isInitialized)return
  list.removeAllViews()
  val books=db.books(if(::search.isInitialized)search.text.toString() else "",sortMode)
  if(books.isEmpty()){
   val empty=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(18),dp(34),dp(18),dp(34));background=rounded(panel,18)}
   empty.addView(label(if(search.text.isNotBlank())"No matching books found" else "Your shelf is empty",16f,paper,true))
   empty.addView(label(if(search.text.isNotBlank())"Try another search." else "Add your first book to get started.",12f,muted).apply{setPadding(0,dp(8),0,0)})
   list.addView(empty);return
  }
  books.forEachIndexed{index,book->
   val card=LinearLayout(this).apply{
    orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(13),dp(13),dp(13),dp(13))
    background=rounded(panel,17,0xFF353039.toInt())
    layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)}
   }
   val cover=LinearLayout(this).apply{
    orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER
    background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
     intArrayOf(if(index%4==0)wine else if(index%4==1)Color.rgb(91,57,38) else if(index%4==2)Color.rgb(42,63,62) else Color.rgb(59,48,66),Color.rgb(22,21,27))).apply{cornerRadius=dp(9).toFloat()}
    layoutParams=LinearLayout.LayoutParams(dp(56),dp(78)).apply{marginEnd=dp(13)}
   }
   cover.addView(label(book.title.take(1).uppercase(),24f,amber,true))
   val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutParams=LinearLayout.LayoutParams(0,-2,1f)}
   details.addView(label(book.title,15f,paper,true))
   details.addView(label(book.author.ifBlank{"Author نامشخص"},11f,muted).apply{setPadding(0,dp(4),0,dp(7))})
   details.addView(label("${book.format.name.uppercase()}   ·   ${(book.progress*100).toInt()}٪",9f,amber,true))
   val track=View(this).apply{background=rounded(0xFF454049.toInt(),4);layoutParams=LinearLayout.LayoutParams(-1,dp(3)).apply{topMargin=dp(9)}}
   details.addView(track)
   val progress=View(this).apply{background=rounded(scarlet,4);layoutParams=LinearLayout.LayoutParams((dp(160)*book.progress.coerceIn(0f,1f)).toInt().coerceAtLeast(dp(2)),dp(3)).apply{topMargin=-dp(3)}}
   details.addView(progress)
   card.addView(cover);card.addView(details)
   card.setOnClickListener{startActivity(Intent(this,ReaderActivity::class.java).putExtra("book_id",book.id))}
   card.setOnLongClickListener{
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle(book.title)
     .setItems(arrayOf("حذف of LIBRARY","علامت‌گذاری به‌Title خوانده‌شده","Add to collection","Edit book details")){_,which->
      when(which){0->{db.deleteBook(book.id);renderBooks()};1->{db.saveProgress(book.id,"",1f,System.currentTimeMillis());renderBooks()};2->assignBookToCollection(book.id);3->editBook(book.id,book.title,book.author)}
     }.show();true
   }
   list.addView(card)
  }
 }
 private fun editBook(id:Long,title:String,author:String){
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val titleInput=EditText(this).apply{setText(title);hint="Title کتاب"}
  val authorInput=EditText(this).apply{setText(author);hint="Author"}
  panel.addView(titleInput);panel.addView(authorInput)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Edit book details").setView(panel).setPositiveButton("Save"){_,_->
   db.updateBookMetadata(id,titleInput.text.toString().trim(),authorInput.text.toString().trim());renderBooks()
  }.setNegativeButton("Cancel",null).show()
 }

 private fun showWebDavDialog(){
  val prefs=getSharedPreferences("reader_sync",MODE_PRIVATE)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val url=EditText(this).apply{hint="Full WebDAV backup file URL";setText(prefs.getString("url",""));inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI}
  val user=EditText(this).apply{hint="Username (optional)";setText(prefs.getString("user",""))}
  val pass=EditText(this).apply{hint="Password (this session only)";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
  panel.addView(url);panel.addView(user);panel.addView(pass)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("WebDAV sync").setMessage("نشانی باید مسیر یک فایل ZIP باشد؛ مثلاً پوشهٔ پشتیبان در Nextcloud یا سرور شخصی. رمز عبور Save نمی‌شود.")
   .setView(panel).setPositiveButton("Upload backup"){_,_->runWebDav(true,url.text.toString().trim(),user.text.toString(),pass.text.toString())}
   .setNeutralButton("Download & restore"){_,_->runWebDav(false,url.text.toString().trim(),user.text.toString(),pass.text.toString())}
   .setNegativeButton("Cancel",null).show()
 }
 private fun runWebDav(upload:Boolean,url:String,user:String,password:String){
  if(!url.startsWith("https://")&&!url.startsWith("http://")){Toast.makeText(this,"Enter a valid HTTP or HTTPS URL.",Toast.LENGTH_LONG).show();return}
  getSharedPreferences("reader_sync",MODE_PRIVATE).edit().putString("url",url).putString("user",user).apply()
  db.close()
  Toast.makeText(this,if(upload)"Uploading backup…" else "Downloading backup…",Toast.LENGTH_SHORT).show()
  Thread{
   val result=runCatching{if(upload)WebDavSync.upload(this,url,user,password)else WebDavSync.download(this,url,user,password)}
   runOnUiThread{
    db=LibraryDatabase(this)
    if(result.isSuccess){if(!upload)renderBooks();Toast.makeText(this,if(upload)"پشتیبان روی WebDAV Save شد." else "Restore completed.",Toast.LENGTH_LONG).show()}
    else Toast.makeText(this,result.exceptionOrNull()?.message?: "Sync failed.",Toast.LENGTH_LONG).show()
   }
  }.start()
 }
 private fun showOpdsDialog(){
  val prefs=getSharedPreferences("reader_opds",MODE_PRIVATE)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val url=EditText(this).apply{hint="OPDS feed URL";setText(prefs.getString("url",""));inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI}
  val user=EditText(this).apply{hint="Username (optional)"}
  val pass=EditText(this).apply{hint="Password (optional)";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
  panel.addView(url);panel.addView(user);panel.addView(pass)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("مرور LIBRARYٔ OPDS").setMessage("Enter a catalog feed URL. Available books will appear in the list.")
   .setView(panel).setPositiveButton("Load catalog"){_,_->
    val address=url.text.toString().trim();val username=user.text.toString();val password=pass.text.toString()
    if(address.isBlank()){Toast.makeText(this,"Enter a feed URL.",Toast.LENGTH_SHORT).show();return@setPositiveButton}
    prefs.edit().putString("url",address).apply()
    Toast.makeText(this,"در حال Load catalog…",Toast.LENGTH_SHORT).show()
    Thread{
     val result=runCatching{OpdsClient(this,db).browse(address,username,password)}
     runOnUiThread{
      if(result.isFailure){Toast.makeText(this,result.exceptionOrNull()?.message?:"خطا در Load catalog",Toast.LENGTH_LONG).show()}
      else{
       val items=result.getOrDefault(emptyList())
       if(items.isEmpty()){Toast.makeText(this,"No downloadable books found in this feed.",Toast.LENGTH_LONG).show()}
       else androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Available books (${items.size})")
        .setItems(items.map{"${it.title} — ${it.author}".take(120)}.toTypedArray()){_,index->
         Toast.makeText(this,"Downloading book…",Toast.LENGTH_SHORT).show()
         Thread{
          val imported=runCatching{OpdsClient(this,db).download(items[index],username,password)}
          runOnUiThread{if(imported.isSuccess){renderBooks();Toast.makeText(this,"کتاب به LIBRARY اضافه شد.",Toast.LENGTH_LONG).show()}else Toast.makeText(this,imported.exceptionOrNull()?.message?:"Download failed.",Toast.LENGTH_LONG).show()}
         }.start()
        }.setNegativeButton("Close",null).show()
      }
     }
    }.start()
   }.setNegativeButton("Cancel",null).show()
 }


 private fun showAnnotationExport(){
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Export notes & highlights")
   .setItems(arrayOf("Markdown","CSV","HTML","Plain text")){_,which->when(which){0->markdownExport.launch("Reader-Notes.md");1->csvExport.launch("Reader-Notes.csv");2->htmlExport.launch("Reader-Notes.html");3->txtExport.launch("Reader-Notes.txt")}}.setNegativeButton("Cancel",null).show()
 }
 private fun showPinSettings(){
  val enabled=PinLockManager.isEnabled(this)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val old=EditText(this).apply{hint="Current PIN (if enabled)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val fresh=EditText(this).apply{hint="New PIN (at least 4 digits)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val confirm=EditText(this).apply{hint="Confirm new PIN";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  if(enabled)panel.addView(old)
  panel.addView(fresh);panel.addView(confirm)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle(if(enabled)"تغییر PIN LIBRARY" else "فعال‌سازی قفل LIBRARY").setView(panel)
   .setPositiveButton("Save"){_,_->
    if(enabled&&!PinLockManager.verify(this,old.text.toString())){Toast.makeText(this,"Current PIN is incorrect.",Toast.LENGTH_LONG).show()}
    else if(fresh.text.length<4||fresh.text.toString()!=confirm.text.toString()){Toast.makeText(this,"PIN must contain at least 4 digits and match the confirmation.",Toast.LENGTH_LONG).show()}
    else{PinLockManager.setPin(this,fresh.text.toString());unlockedForSession=true;Toast.makeText(this,"PIN lock enabled.",Toast.LENGTH_LONG).show()}
   }.setNeutralButton(if(enabled)"Remove lock" else "Cancel"){_,_->
    if(enabled&&PinLockManager.verify(this,old.text.toString())){PinLockManager.clear(this);Toast.makeText(this,"Lock disabled.",Toast.LENGTH_LONG).show()}
    else if(enabled)Toast.makeText(this,"Current PIN is incorrect.",Toast.LENGTH_LONG).show()
   }.setNegativeButton("Cancel",null).show()
 }
 private fun showUnlockDialog(){
  val input=EditText(this).apply{hint="PIN LIBRARY";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val dialog=androidx.appcompat.app.AlertDialog.Builder(this).setTitle("قفل LIBRARY").setMessage("برای دسترسی به LIBRARY PIN را وارد کن.").setView(input).setPositiveButton("Unlock",null).create()
  dialog.setCancelable(false);dialog.setCanceledOnTouchOutside(false)
  dialog.setOnShowListener{dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   if(PinLockManager.verify(this,input.text.toString())){unlockedForSession=true;dialog.dismiss()}
   else input.error="Incorrect PIN"
  }}
  dialog.show()
 }
 override fun onResume(){
  super.onResume()
  if(!unlockedForSession){
   if(PinLockManager.isEnabled(this))showUnlockDialog() else unlockedForSession=true
  }
 }

 private fun showStats(){
  val stats=db.readingStats()
  val minutes=stats.totalSeconds/60
  val hours=minutes/60
  val text="Reading time: ${hours} hours and ${minutes%60} minutes\\nReading sessions: ${stats.sessions}\\nBooks completed: ${stats.completedBooks} of ${stats.totalBooks}"
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Reading statistics").setMessage(text).setPositiveButton("OK",null).show()
 }
 private fun showCollections(){
  val items=db.collections();val labels=items.map{it.name}.toMutableList();labels.add(0,"+ Create a collection")
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Collectionsی LIBRARY").setItems(labels.toTypedArray()){_,which->
   if(which==0){
    val input=EditText(this).apply{hint="Collection name"}
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle("New collection").setView(input).setPositiveButton("Create"){_,_->val name=input.text.toString().trim();if(name.isNotEmpty()){db.createCollection(name);showCollections()}}.setNegativeButton("Cancel",null).show()
   }else{
    val collection=items[which-1];val titles=db.booksInCollection(collection.id).joinToString("\n"){it.title}
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle(collection.name).setMessage(titles.ifBlank{"This collection is empty."}).setPositiveButton("OK",null).show()
   }
  }.setNegativeButton("Close",null).show()
 }
 private fun assignBookToCollection(bookId:Long){
  val items=db.collections()
  if(items.isEmpty()){Toast.makeText(this,"Create a collection first.",Toast.LENGTH_SHORT).show();showCollections();return}
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Add book to collection").setItems(items.map{it.name}.toTypedArray()){_,which->
   db.addBookToCollection(items[which].id,bookId);Toast.makeText(this,"Added to collection",Toast.LENGTH_SHORT).show()
  }.show()
 }
}
