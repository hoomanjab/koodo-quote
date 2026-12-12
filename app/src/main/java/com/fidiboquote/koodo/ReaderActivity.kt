package com.fidiboquote.koodo

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.model.AnnotationType
import com.fidiboquote.koodo.reader.model.BookAnnotation
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ReaderActivity:AppCompatActivity() {
 private lateinit var web:WebView
 private lateinit var db:LibraryDatabase
 private lateinit var assetLoader:WebViewAssetLoader
 private var bookId:Long=-1
 private var bookFile:File?=null
 private var bookTitle=""
 private var bookAuthor=""
 private var bookFileName=""
 private var readingStartedAt:Long=0
 @Volatile private var latestProgressLocation:String=""
 @Volatile private var latestProgressFraction:Float=0f
 @Volatile private var lastProgressPersistAt:Long=0L
 private var tts:TextToSpeech?=null
 private var ttsReady=false
 private val fontPicker=registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
  val imported=uris.orEmpty().mapNotNull{uri->runCatching{com.fidiboquote.koodo.reader.data.FontManager.importFont(this,uri)}.getOrNull()}
  if(::web.isInitialized)web.evaluateJavascript("window.refreshReaderFonts && window.refreshReaderFonts()",null)
  Toast.makeText(this,if(imported.isNotEmpty())"${imported.size} font(s) added to the reader" else "No fonts were imported",Toast.LENGTH_LONG).show()
 }

 @SuppressLint("SetJavaScriptEnabled")
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  db=LibraryDatabase(this)
  tts=TextToSpeech(this){status->ttsReady=status==TextToSpeech.SUCCESS;if(ttsReady)tts?.language=Locale("fa","IR")}
  assetLoader=WebViewAssetLoader.Builder().addPathHandler("/assets/",WebViewAssetLoader.AssetsPathHandler(this)).build()
  bookId=intent.getLongExtra("book_id",-1)
  val book=db.books().firstOrNull{it.id==bookId} ?: run { finish();return }
  bookFile=File(book.localPath)
  bookFileName=bookFile?.name.orEmpty()
  bookTitle=book.title.ifBlank{bookFile?.nameWithoutExtension.orEmpty()}
  bookAuthor=book.author
  if(bookFile?.isFile!=true){Toast.makeText(this,"Book file not found",Toast.LENGTH_LONG).show();finish();return}
  web=WebView(this).apply {
   settings.javaScriptEnabled=true;settings.domStorageEnabled=true
   settings.allowFileAccess=false;settings.allowContentAccess=false
   settings.javaScriptCanOpenWindowsAutomatically=false;settings.setSupportMultipleWindows(false)
   settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
   settings.setSupportZoom(false);addJavascriptInterface(ReaderBridge(),"AndroidReader")
   webViewClient=object:WebViewClient(){
    override fun shouldInterceptRequest(view:WebView?,request:WebResourceRequest?):WebResourceResponse?{
     val url=request?.url?:return null
     assetLoader.shouldInterceptRequest(url)?.let{return it}
     if(url.host=="reader.local"&&url.path?.startsWith("/fonts/")==true){
      val name=Uri.decode(url.lastPathSegment?:return null)
      val font=File(filesDir,"fonts/$name")
      if(font.isFile){
       val mime=if(font.extension.equals("otf",true))"font/otf" else "font/ttf"
       return WebResourceResponse(mime,null,200,"OK",mapOf("Access-Control-Allow-Origin" to "*","Cache-Control" to "no-store"),font.inputStream())
      }
     }
     if(url.host=="reader.local"&&url.path=="/book/$bookId"){
      val stream=bookFile?.inputStream()?:return null
      val mime=when(book.format.name){"EPUB"->"application/epub+zip";"PDF"->"application/pdf";else->"application/octet-stream"}
      return WebResourceResponse(mime,"UTF-8",200,"OK",mapOf("Access-Control-Allow-Origin" to "*","Cache-Control" to "no-store"),stream)
     }
     return super.shouldInterceptRequest(view,request)
    }
    override fun onReceivedError(view:WebView?,request:WebResourceRequest?,error:WebResourceError?){
     super.onReceivedError(view,request,error)
     if(request?.isForMainFrame==true)Toast.makeText(this@ReaderActivity,"Failed to load book",Toast.LENGTH_LONG).show()
    }
   }
  }
  setContentView(web)
  web.loadUrl("https://appassets.androidplatform.net/assets/reader/index.html?bookId=$bookId&format=${Uri.encode(book.format.extension)}&title=${Uri.encode(book.title)}&location=${Uri.encode(book.currentLocation)}")
 }
 inner class ReaderBridge {
  @JavascriptInterface fun onProgress(location:String,fraction:Float){
   latestProgressLocation=location
   latestProgressFraction=if(fraction.isFinite())fraction.coerceIn(0f,1f)else 0f
   val now=System.currentTimeMillis()
   if(now-lastProgressPersistAt>=1000L){lastProgressPersistAt=now;db.saveProgress(bookId,latestProgressLocation,latestProgressFraction,now)}
  }
  @JavascriptInterface fun onError(message:String){runOnUiThread{Toast.makeText(this@ReaderActivity,message,Toast.LENGTH_LONG).show()}}
  @JavascriptInterface fun onLog(message:String){}
  @JavascriptInterface fun speak(text:String){runOnUiThread{if(ttsReady)tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"reader-tts")else onError("System speech engine is not ready.")}}
  @JavascriptInterface fun stopSpeaking(){runOnUiThread{tts?.stop()}}
  @JavascriptInterface fun isSpeaking():Boolean=tts?.isSpeaking?:false

  private fun renderPdfPageDataUrl(index:Int):String{
   val file=bookFile?:error("PDF file is unavailable")
   ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use{descriptor->
   PdfRenderer(descriptor).use{renderer->
    require(index in 0 until renderer.pageCount){"Invalid PDF page index"}
    val page=renderer.openPage(index)
    val scale=minOf(2f,2000f/maxOf(page.width,page.height).toFloat())
    val bitmap=Bitmap.createBitmap((page.width*scale).toInt().coerceAtLeast(1),(page.height*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
    page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    page.close()
    val bytes=ByteArrayOutputStream().use{out->bitmap.compress(Bitmap.CompressFormat.PNG,100,out);out.toByteArray()}
    bitmap.recycle()
    return "data:image/png;base64,"+Base64.encodeToString(bytes,Base64.NO_WRAP)
   }
   }
  }
  @JavascriptInterface fun performOcr(index:Int,dataUrl:String){
   Thread{
    val answer=runCatching{
     val image=if(dataUrl.isBlank())renderPdfPageDataUrl(index)else dataUrl
     com.fidiboquote.koodo.reader.ai.AiService.recognizeImage(this@ReaderActivity,image)
    }.getOrElse{"OCR error: "+(it.message?:"request failed")}
    val payload=JSONObject().put("event","ocr-result").put("index",index).put("text",answer).toString()
    runOnUiThread{web.evaluateJavascript("document.dispatchEvent(new MessageEvent('message',{data:"+JSONObject.quote(payload)+"}))",null)}
   }.start()
  }
  @JavascriptInterface fun askAi(kind:String,text:String){
   Thread{
    val answer=runCatching{com.fidiboquote.koodo.reader.ai.AiService.complete(this@ReaderActivity,kind,text)}.getOrElse{"Error: "+(it.message?:"Request failed.")}
    runOnUiThread{web.evaluateJavascript("window.receiveAiResult("+JSONObject.quote(answer)+")",null)}
   }.start()
  }
  @JavascriptInterface fun saveHighlight(text:String,location:String,range:String,color:Int){
   if(text.isBlank()||range.isBlank())return
   val now=System.currentTimeMillis()
   db.addAnnotation(BookAnnotation(0,bookId,AnnotationType.HIGHLIGHT,text,"",location,color,now,now,range))
   runOnUiThread{Toast.makeText(this@ReaderActivity,"Highlight saved",Toast.LENGTH_SHORT).show()}
  }
  @JavascriptInterface fun saveNote(text:String,location:String,range:String,note:String){
   val now=System.currentTimeMillis()
   db.addAnnotation(BookAnnotation(0,bookId,AnnotationType.NOTE,text,note,location,0xffffd54f.toInt(),now,now,range))
  }
  @JavascriptInterface fun addBookmark(location:String){
   val now=System.currentTimeMillis()
   db.addAnnotation(BookAnnotation(0,bookId,AnnotationType.BOOKMARK,"","",location,0xff78909c.toInt(),now,now))
   runOnUiThread{Toast.makeText(this@ReaderActivity,"Bookmark saved",Toast.LENGTH_SHORT).show()}
  }
  @JavascriptInterface fun pickFonts(){runOnUiThread{fontPicker.launch(arrayOf("font/ttf","font/otf","application/octet-stream"))}}
  @JavascriptInterface fun getFonts():String{
   val result=JSONArray()
   com.fidiboquote.koodo.reader.data.FontManager.fonts(this@ReaderActivity).forEach{font->
    result.put(JSONObject().put("family",font.family).put("url","https://reader.local/fonts/"+Uri.encode(font.fileName)))
   }
   return result.toString()
  }
  @JavascriptInterface fun getAnnotations():String{
   val items=JSONArray()
   db.annotations(bookId).forEach{a->items.put(JSONObject().apply{put("key",a.id.toString());put("type",a.type.name);put("text",a.selectedText);put("range",a.rangeData);put("color",a.color);put("notes",a.note);put("location",a.location)})}
   return items.toString()
  }
  @JavascriptInterface fun deleteAnnotation(id:Long){db.deleteAnnotation(id)}
  @JavascriptInterface fun openQuote(text:String){
   runOnUiThread{
    val intent=Intent(this@ReaderActivity,MainActivity::class.java).apply{
     action=Intent.ACTION_PROCESS_TEXT;type="text/plain"
     putExtra(Intent.EXTRA_PROCESS_TEXT,text);putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY,false)
     putExtra("book_title",bookTitle.ifBlank{bookFileName.substringBeforeLast('.')});putExtra("book_author",bookAuthor);putExtra("book_filename",bookFileName)
    }
    startActivity(intent)
   }
  }
 }
 override fun onResume(){super.onResume();readingStartedAt=System.currentTimeMillis()}
 override fun onPause(){
  val now=System.currentTimeMillis()
  if(latestProgressLocation.isNotBlank())db.saveProgress(bookId,latestProgressLocation,latestProgressFraction,now)
  if(readingStartedAt>0){val seconds=(now-readingStartedAt)/1000;db.recordReadingSession(bookId,seconds,now);readingStartedAt=0}
  super.onPause()
 }
 override fun onDestroy(){
  if(::web.isInitialized){web.stopLoading();web.removeJavascriptInterface("AndroidReader");web.destroy()}
  tts?.stop();tts?.shutdown();db.close();super.onDestroy()
 }
 @Suppress("DEPRECATION")
 override fun onBackPressed(){if(::web.isInitialized&&web.canGoBack())web.goBack()else super.onBackPressed()}
}
