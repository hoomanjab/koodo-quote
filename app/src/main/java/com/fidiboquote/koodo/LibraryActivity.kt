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
  Toast.makeText(this,"فونت‌ها به کتاب‌خوان اضافه شدند",Toast.LENGTH_SHORT).show()
 }
 private val backupExport=registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
  if(uri!=null){db.close();val result=runCatching{com.fidiboquote.koodo.reader.data.BackupManager.export(this,uri)};db=LibraryDatabase(this);result.onSuccess{Toast.makeText(this,"نسخهٔ پشتیبان ذخیره شد",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Backup failed",Toast.LENGTH_LONG).show()}}
 }
 private val backupImport=registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null){db.close();val result=runCatching{com.fidiboquote.koodo.reader.data.BackupManager.restore(this,uri)};db=LibraryDatabase(this);result.onSuccess{renderBooks();Toast.makeText(this,"بازیابی انجام شد",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Restore failed",Toast.LENGTH_LONG).show()}}
 }
 private val markdownExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"md")}.onSuccess{Toast.makeText(this,"یادداشت‌ها صادر شدند.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val htmlExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/html")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"html")}.onSuccess{Toast.makeText(this,"فایل HTML ذخیره شد.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val txtExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"txt")}.onSuccess{Toast.makeText(this,"فایل متنی ذخیره شد.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
 }
 private val csvExport=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
  if(uri!=null)runCatching{AnnotationExportManager.export(this,uri,"csv")}.onSuccess{Toast.makeText(this,"فایل CSV ذخیره شد.",Toast.LENGTH_LONG).show()}.onFailure{Toast.makeText(this,it.message?:"Export failed",Toast.LENGTH_LONG).show()}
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
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("اتاق کنترل")
   .setItems(arrayOf("مجموعه‌ها","آمار مطالعه","تنظیم هوش مصنوعی","افزودن فونت TTF / OTF","خروجی یادداشت‌ها و هایلایت‌ها","تنظیم قفل PIN","کتابخانهٔ آنلاین (OPDS)","همگام‌سازی ابری (WebDAV)","پشتیبان‌گیری و بازیابی","نقل‌قول‌ساز")){_,which->when(which){
    0->showCollections();1->showStats();2->AiSettingsDialog.show(this);3->fontPicker.launch(arrayOf("font/ttf","font/otf","application/octet-stream"))
    4->showAnnotationExport();5->showPinSettings();6->showOpdsDialog();7->showWebDavDialog()
    8->androidx.appcompat.app.AlertDialog.Builder(this).setTitle("پشتیبان کتابخانه").setItems(arrayOf("ساخت نسخهٔ پشتیبان","بازیابی از نسخهٔ پشتیبان")){_,i->if(i==0)backupExport.launch("Reader-Backup-${System.currentTimeMillis()}.zip")else backupImport.launch(arrayOf("application/zip","application/octet-stream"))}.show()
    9->startActivity(Intent(this,MainActivity::class.java))
   }}.setNegativeButton("بستن",null).show()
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
  brand.addView(label("کتابخانه",30f,paper,true))
  brand.addView(label("اتاق مطالعهٔ شخصی شما",12f,muted))
  top.addView(brand)
  val tools=TextView(this).apply{text="•••";textSize=23f;gravity=Gravity.CENTER;setTextColor(paper);background=rounded(panel,18);layoutParams=LinearLayout.LayoutParams(dp(48),dp(48));setOnClickListener{showToolsMenu()}}
  top.addView(tools);content.addView(top)

  val hero=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(20),dp(20),dp(20))
   background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(wine,Color.rgb(43,25,34))).apply{cornerRadius=dp(22).toFloat()}
   layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(22);bottomMargin=dp(20)}
  }
  hero.addView(label("THE PRIVATE READING ROOM",10f,amber,true))
  hero.addView(label("هر کتاب، یک جهانِ دیگر.",23f,paper,true).apply{setPadding(0,dp(8),0,dp(5))})
  hero.addView(label("کتاب‌هایت را نگه دار؛ مسیرت را از همان‌جا ادامه بده.",12f,0xFFE2D3C9.toInt()))
  val heroActions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val add=TextView(this).apply{text="＋  افزودن کتاب";textSize=14f;setTextColor(ink);typeface=Typeface.DEFAULT_BOLD;gravity=Gravity.CENTER;setPadding(dp(16),dp(11),dp(16),dp(11));background=rounded(amber,14);setOnClickListener{picker.launch(arrayOf("*/*"))}}
  heroActions.addView(add)
  heroActions.addView(TextView(this).apply{text="نقل‌قول‌ساز ↗";textSize=13f;setTextColor(paper);gravity=Gravity.CENTER;setPadding(dp(14),dp(11),dp(14),dp(11));setOnClickListener{startActivity(Intent(this@LibraryActivity,MainActivity::class.java))}})
  hero.addView(heroActions.apply{setPadding(0,dp(14),0,0)})
  content.addView(hero)

  val searchRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=rounded(panel,15);setPadding(dp(12),0,dp(12),0)}
  search=EditText(this).apply{
   hint="جست‌وجوی عنوان یا نویسنده";textSize=14f;setTextColor(paper);setHintTextColor(muted)
   setSingleLine(true);background=null;setPadding(dp(6),dp(13),dp(6),dp(13))
  }
  searchRow.addView(label("⌕",23f,amber,true))
  searchRow.addView(search,LinearLayout.LayoutParams(0,-2,1f))
  content.addView(searchRow)

  val section=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(22),0,dp(10))}
  section.addView(label("قفسهٔ کتاب‌ها",18f,paper,true),LinearLayout.LayoutParams(0,-2,1f))
  section.addView(label("YOUR LIBRARY",9f,muted,true))
  content.addView(section)

  val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val sort=Spinner(this).apply{
   adapter=ArrayAdapter(this@LibraryActivity,android.R.layout.simple_spinner_dropdown_item,listOf("آخرین مطالعه","عنوان","نویسنده","تاریخ افزودن","میزان پیشرفت"))
   onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
    override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
    override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){sortMode=listOf("recent","title","author","added","progress")[position];renderBooks()}
   }
  }
  controls.addView(sort,LinearLayout.LayoutParams(0,-2,1f))
  controls.addView(actionChip("مجموعه‌ها"){showCollections()})
  content.addView(controls)
  list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  content.addView(list)
  val shortcuts=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false}
  val shortcutRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(0,dp(20),0,dp(6))}
  shortcutRow.addView(actionChip("هوش مصنوعی"){AiSettingsDialog.show(this@LibraryActivity)})
  shortcutRow.addView(actionChip("OPDS"){showOpdsDialog()})
  shortcutRow.addView(actionChip("WebDAV"){showWebDavDialog()})
  shortcutRow.addView(actionChip("پشتیبان‌گیری"){backupExport.launch("Reader-Backup-${System.currentTimeMillis()}.zip")})
  shortcutRow.addView(actionChip("فونت‌ها"){fontPicker.launch(arrayOf("font/ttf","font/otf","application/octet-stream"))})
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
   empty.addView(label(if(search.text.isNotBlank())"کتابی با این مشخصات پیدا نشد" else "قفسه هنوز خالی است",16f,paper,true))
   empty.addView(label(if(search.text.isNotBlank())"عبارت دیگری را امتحان کن." else "اولین کتابت را وارد کن تا اینجا جان بگیرد.",12f,muted).apply{setPadding(0,dp(8),0,0)})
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
   details.addView(label(book.author.ifBlank{"نویسنده نامشخص"},11f,muted).apply{setPadding(0,dp(4),0,dp(7))})
   details.addView(label("${book.format.name.uppercase()}   ·   ${(book.progress*100).toInt()}٪",9f,amber,true))
   val track=View(this).apply{background=rounded(0xFF454049.toInt(),4);layoutParams=LinearLayout.LayoutParams(-1,dp(3)).apply{topMargin=dp(9)}}
   details.addView(track)
   val progress=View(this).apply{background=rounded(scarlet,4);layoutParams=LinearLayout.LayoutParams((dp(160)*book.progress.coerceIn(0f,1f)).toInt().coerceAtLeast(dp(2)),dp(3)).apply{topMargin=-dp(3)}}
   details.addView(progress)
   card.addView(cover);card.addView(details)
   card.setOnClickListener{startActivity(Intent(this,ReaderActivity::class.java).putExtra("book_id",book.id))}
   card.setOnLongClickListener{
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle(book.title)
     .setItems(arrayOf("حذف از کتابخانه","علامت‌گذاری به‌عنوان خوانده‌شده","افزودن به مجموعه","ویرایش اطلاعات کتاب")){_,which->
      when(which){0->{db.deleteBook(book.id);renderBooks()};1->{db.saveProgress(book.id,"",1f,System.currentTimeMillis());renderBooks()};2->assignBookToCollection(book.id);3->editBook(book.id,book.title,book.author)}
     }.show();true
   }
   list.addView(card)
  }
 }
 private fun editBook(id:Long,title:String,author:String){
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val titleInput=EditText(this).apply{setText(title);hint="عنوان کتاب"}
  val authorInput=EditText(this).apply{setText(author);hint="نویسنده"}
  panel.addView(titleInput);panel.addView(authorInput)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("ویرایش اطلاعات کتاب").setView(panel).setPositiveButton("ذخیره"){_,_->
   db.updateBookMetadata(id,titleInput.text.toString().trim(),authorInput.text.toString().trim());renderBooks()
  }.setNegativeButton("لغو",null).show()
 }

 private fun showWebDavDialog(){
  val prefs=getSharedPreferences("reader_sync",MODE_PRIVATE)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val url=EditText(this).apply{hint="نشانی کامل فایل پشتیبان در WebDAV";setText(prefs.getString("url",""));inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI}
  val user=EditText(this).apply{hint="نام کاربری (اختیاری)";setText(prefs.getString("user",""))}
  val pass=EditText(this).apply{hint="رمز عبور (برای این نوبت)";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
  panel.addView(url);panel.addView(user);panel.addView(pass)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("همگام‌سازی WebDAV").setMessage("نشانی باید مسیر یک فایل ZIP باشد؛ مثلاً پوشهٔ پشتیبان در Nextcloud یا سرور شخصی. رمز عبور ذخیره نمی‌شود.")
   .setView(panel).setPositiveButton("ارسال پشتیبان"){_,_->runWebDav(true,url.text.toString().trim(),user.text.toString(),pass.text.toString())}
   .setNeutralButton("دریافت و بازیابی"){_,_->runWebDav(false,url.text.toString().trim(),user.text.toString(),pass.text.toString())}
   .setNegativeButton("لغو",null).show()
 }
 private fun runWebDav(upload:Boolean,url:String,user:String,password:String){
  if(!url.startsWith("https://")&&!url.startsWith("http://")){Toast.makeText(this,"نشانی معتبر HTTP یا HTTPS وارد کن.",Toast.LENGTH_LONG).show();return}
  getSharedPreferences("reader_sync",MODE_PRIVATE).edit().putString("url",url).putString("user",user).apply()
  db.close()
  Toast.makeText(this,if(upload)"در حال ارسال نسخهٔ پشتیبان…" else "در حال دریافت نسخهٔ پشتیبان…",Toast.LENGTH_SHORT).show()
  Thread{
   val result=runCatching{if(upload)WebDavSync.upload(this,url,user,password)else WebDavSync.download(this,url,user,password)}
   runOnUiThread{
    db=LibraryDatabase(this)
    if(result.isSuccess){if(!upload)renderBooks();Toast.makeText(this,if(upload)"پشتیبان روی WebDAV ذخیره شد." else "بازیابی کامل شد.",Toast.LENGTH_LONG).show()}
    else Toast.makeText(this,result.exceptionOrNull()?.message?: "همگام‌سازی ناموفق بود.",Toast.LENGTH_LONG).show()
   }
  }.start()
 }
 private fun showOpdsDialog(){
  val prefs=getSharedPreferences("reader_opds",MODE_PRIVATE)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val url=EditText(this).apply{hint="نشانی فید OPDS";setText(prefs.getString("url",""));inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI}
  val user=EditText(this).apply{hint="نام کاربری (اختیاری)"}
  val pass=EditText(this).apply{hint="رمز عبور (اختیاری)";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
  panel.addView(url);panel.addView(user);panel.addView(pass)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("مرور کتابخانهٔ OPDS").setMessage("نشانی فید کاتالوگ را وارد کن. کتاب‌های قابل دریافت در فهرست نمایش داده می‌شوند.")
   .setView(panel).setPositiveButton("دریافت فهرست"){_,_->
    val address=url.text.toString().trim();val username=user.text.toString();val password=pass.text.toString()
    if(address.isBlank()){Toast.makeText(this,"نشانی فید را وارد کن.",Toast.LENGTH_SHORT).show();return@setPositiveButton}
    prefs.edit().putString("url",address).apply()
    Toast.makeText(this,"در حال دریافت فهرست…",Toast.LENGTH_SHORT).show()
    Thread{
     val result=runCatching{OpdsClient(this,db).browse(address,username,password)}
     runOnUiThread{
      if(result.isFailure){Toast.makeText(this,result.exceptionOrNull()?.message?:"خطا در دریافت فهرست",Toast.LENGTH_LONG).show()}
      else{
       val items=result.getOrDefault(emptyList())
       if(items.isEmpty()){Toast.makeText(this,"کتاب قابل‌دریافتی در این فید پیدا نشد.",Toast.LENGTH_LONG).show()}
       else androidx.appcompat.app.AlertDialog.Builder(this).setTitle("کتاب‌های موجود (${items.size})")
        .setItems(items.map{"${it.title} — ${it.author}".take(120)}.toTypedArray()){_,index->
         Toast.makeText(this,"در حال دریافت کتاب…",Toast.LENGTH_SHORT).show()
         Thread{
          val imported=runCatching{OpdsClient(this,db).download(items[index],username,password)}
          runOnUiThread{if(imported.isSuccess){renderBooks();Toast.makeText(this,"کتاب به کتابخانه اضافه شد.",Toast.LENGTH_LONG).show()}else Toast.makeText(this,imported.exceptionOrNull()?.message?:"دانلود ناموفق بود.",Toast.LENGTH_LONG).show()}
         }.start()
        }.setNegativeButton("بستن",null).show()
      }
     }
    }.start()
   }.setNegativeButton("لغو",null).show()
 }


 private fun showAnnotationExport(){
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("خروجی یادداشت‌ها و هایلایت‌ها")
   .setItems(arrayOf("Markdown","CSV","HTML","متن ساده")){_,which->when(which){0->markdownExport.launch("Reader-Notes.md");1->csvExport.launch("Reader-Notes.csv");2->htmlExport.launch("Reader-Notes.html");3->txtExport.launch("Reader-Notes.txt")}}.setNegativeButton("لغو",null).show()
 }
 private fun showPinSettings(){
  val enabled=PinLockManager.isEnabled(this)
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val old=EditText(this).apply{hint="PIN فعلی (در صورت فعال بودن)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val fresh=EditText(this).apply{hint="PIN جدید (حداقل ۴ رقم)";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val confirm=EditText(this).apply{hint="تکرار PIN جدید";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  if(enabled)panel.addView(old)
  panel.addView(fresh);panel.addView(confirm)
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle(if(enabled)"تغییر PIN کتابخانه" else "فعال‌سازی قفل کتابخانه").setView(panel)
   .setPositiveButton("ذخیره"){_,_->
    if(enabled&&!PinLockManager.verify(this,old.text.toString())){Toast.makeText(this,"PIN فعلی درست نیست.",Toast.LENGTH_LONG).show()}
    else if(fresh.text.length<4||fresh.text.toString()!=confirm.text.toString()){Toast.makeText(this,"PIN باید حداقل ۴ رقم باشد و با تکرار آن مطابقت داشته باشد.",Toast.LENGTH_LONG).show()}
    else{PinLockManager.setPin(this,fresh.text.toString());unlockedForSession=true;Toast.makeText(this,"قفل PIN فعال شد.",Toast.LENGTH_LONG).show()}
   }.setNeutralButton(if(enabled)"حذف قفل" else "لغو"){_,_->
    if(enabled&&PinLockManager.verify(this,old.text.toString())){PinLockManager.clear(this);Toast.makeText(this,"قفل غیرفعال شد.",Toast.LENGTH_LONG).show()}
    else if(enabled)Toast.makeText(this,"PIN فعلی درست نیست.",Toast.LENGTH_LONG).show()
   }.setNegativeButton("لغو",null).show()
 }
 private fun showUnlockDialog(){
  val input=EditText(this).apply{hint="PIN کتابخانه";inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
  val dialog=androidx.appcompat.app.AlertDialog.Builder(this).setTitle("قفل کتابخانه").setMessage("برای دسترسی به کتابخانه PIN را وارد کن.").setView(input).setPositiveButton("باز کردن",null).create()
  dialog.setCancelable(false);dialog.setCanceledOnTouchOutside(false)
  dialog.setOnShowListener{dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   if(PinLockManager.verify(this,input.text.toString())){unlockedForSession=true;dialog.dismiss()}
   else input.error="PIN نادرست است"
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
  val text="زمان مطالعه: ${hours} ساعت و ${minutes%60} دقیقه\\nجلسه‌های مطالعه: ${stats.sessions}\\nکتاب‌های خوانده‌شده: ${stats.completedBooks} از ${stats.totalBooks}"
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("آمار مطالعه").setMessage(text).setPositiveButton("باشه",null).show()
 }
 private fun showCollections(){
  val items=db.collections();val labels=items.map{it.name}.toMutableList();labels.add(0,"+ ساخت مجموعهٔ جدید")
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("مجموعه‌های کتابخانه").setItems(labels.toTypedArray()){_,which->
   if(which==0){
    val input=EditText(this).apply{hint="نام مجموعه"}
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle("مجموعهٔ تازه").setView(input).setPositiveButton("ساخت"){_,_->val name=input.text.toString().trim();if(name.isNotEmpty()){db.createCollection(name);showCollections()}}.setNegativeButton("لغو",null).show()
   }else{
    val collection=items[which-1];val titles=db.booksInCollection(collection.id).joinToString("\n"){it.title}
    androidx.appcompat.app.AlertDialog.Builder(this).setTitle(collection.name).setMessage(titles.ifBlank{"این مجموعه هنوز کتابی ندارد."}).setPositiveButton("باشه",null).show()
   }
  }.setNegativeButton("بستن",null).show()
 }
 private fun assignBookToCollection(bookId:Long){
  val items=db.collections()
  if(items.isEmpty()){Toast.makeText(this,"ابتدا یک مجموعه بساز.",Toast.LENGTH_SHORT).show();showCollections();return}
  androidx.appcompat.app.AlertDialog.Builder(this).setTitle("افزودن کتاب به مجموعه").setItems(items.map{it.name}.toTypedArray()){_,which->
   db.addBookToCollection(items[which].id,bookId);Toast.makeText(this,"به مجموعه اضافه شد",Toast.LENGTH_SHORT).show()
  }.show()
 }
}
