package com.fidiboquote.koodo

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.model.AnnotationType
import com.fidiboquote.koodo.reader.model.BookAnnotation
import java.io.File

class ReaderActivity:AppCompatActivity() {
 private lateinit var web:WebView
 private lateinit var db:LibraryDatabase
 private var bookId:Long=-1
 private var bookFile:File?=null

 @SuppressLint("SetJavaScriptEnabled")
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  db=LibraryDatabase(this)
  bookId=intent.getLongExtra("book_id",-1)
  val book=db.books().firstOrNull{it.id==bookId} ?: run { finish();return }
  bookFile=File(book.localPath)
  if(!bookFile!!.isFile) { Toast.makeText(this,"فایل کتاب پیدا نشد",Toast.LENGTH_LONG).show();finish();return }
  web=WebView(this).apply {
   settings.javaScriptEnabled=true
   settings.domStorageEnabled=true
   settings.allowFileAccess=true
   settings.allowContentAccess=false
   settings.allowFileAccessFromFileURLs=true
   settings.allowUniversalAccessFromFileURLs=true
   settings.setSupportZoom(false)
   addJavascriptInterface(ReaderBridge(),"AndroidReader")
   webViewClient=object:WebViewClient() {
    override fun shouldInterceptRequest(view:WebView?,request:WebResourceRequest?):WebResourceResponse? {
     val url=request?.url ?: return null
     if(url.host=="reader.local" && url.path=="/book/$bookId") {
      val stream=bookFile?.inputStream() ?: return null
      val mime=when(book.format.name) { "EPUB"->"application/epub+zip";"PDF"->"application/pdf";else->"application/octet-stream" }
      return WebResourceResponse(mime,"UTF-8",200,"OK",mapOf("Access-Control-Allow-Origin" to "*","Cache-Control" to "no-store"),stream)
     }
     return super.shouldInterceptRequest(view,request)
    }
    override fun onPageStarted(view:WebView?,url:String?,favicon:Bitmap?) { super.onPageStarted(view,url,favicon) }
    override fun onReceivedError(view:WebView?,request:WebResourceRequest?,error:WebResourceError?) {
     super.onReceivedError(view,request,error)
     if(request?.isForMainFrame==true) Toast.makeText(this@ReaderActivity,"خطا در بارگذاری کتاب",Toast.LENGTH_LONG).show()
    }
   }
  }
  setContentView(web)
  web.loadUrl("file:///android_asset/reader/index.html?bookId=$bookId&format=${Uri.encode(book.format.extension)}&title=${Uri.encode(book.title)}&location=${Uri.encode(book.currentLocation)}")
 }

 inner class ReaderBridge {
  @JavascriptInterface fun onProgress(location:String,fraction:Float) { runOnUiThread { db.saveProgress(bookId,location,fraction,System.currentTimeMillis()) } }
  @JavascriptInterface fun onError(message:String) { runOnUiThread { Toast.makeText(this@ReaderActivity,message,Toast.LENGTH_LONG).show() } }
  @JavascriptInterface fun saveHighlight(text:String,location:String,color:Int) {
   if(text.isBlank()) return
   val now=System.currentTimeMillis()
   db.addAnnotation(BookAnnotation(0,bookId,AnnotationType.HIGHLIGHT,text,"",location,color,now,now))
   runOnUiThread { Toast.makeText(this@ReaderActivity,"یادداشت/هایلایت ذخیره شد",Toast.LENGTH_SHORT).show() }
  }
  @JavascriptInterface fun saveNote(text:String,location:String,note:String) {
   val now=System.currentTimeMillis()
   db.addAnnotation(BookAnnotation(0,bookId,AnnotationType.NOTE,text,note,location,0xffffd54f.toInt(),now,now))
  }
 }
 override fun onBackPressed() { if(::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed() }
}
