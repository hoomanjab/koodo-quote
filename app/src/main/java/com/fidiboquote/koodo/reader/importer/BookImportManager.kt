package com.fidiboquote.koodo.reader.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.model.BookFormat
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile
import org.xmlpull.v1.XmlPullParser

data class ImportResult(val bookId:Long,val title:String,val author:String,val format:BookFormat)
class BookImportManager(private val context:Context,private val db:LibraryDatabase) {
 fun import(uri:Uri):ImportResult {
  val name=context.contentResolver.query(uri,null,null,null,null)?.use { c -> val i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(c.moveToFirst()&&i>=0)c.getString(i) else null } ?: "Imported-${System.currentTimeMillis()}"
  val format=BookFormat.fromName(name)
  require(format!=BookFormat.UNKNOWN) { "Unsupported format: $name" }
  val dir=File(context.filesDir,"books").apply{mkdirs()}
  val target=File(dir,safeName(name))
  if(!target.exists()) context.contentResolver.openInputStream(uri).use { input -> requireNotNull(input);FileOutputStream(target).use { output->input.copyTo(output) } }
  val meta=if(format==BookFormat.EPUB) epubMetadata(target) else name.substringBeforeLast('.') to ""
  val id=db.addBook(meta.first,meta.second,format,target.absolutePath,System.currentTimeMillis())
  check(id>0) { "Could not register imported book" }
  return ImportResult(id,meta.first,meta.second,format)
 }
 private fun safeName(n:String)=n.replace(Regex("[^\\p{L}\\p{N}._ -]"),"_").take(160)
 private fun epubMetadata(file:File):Pair<String,String> = runCatching {
  ZipFile(file).use { zip ->
   val container=zip.getEntry("META-INF/container.xml") ?: return@use null
   val p=Xml.newPullParser();zip.getInputStream(container).use{p.setInput(it,"UTF-8")}
   var opfPath:String?=null;var e=p.eventType
   while(e!=XmlPullParser.END_DOCUMENT){if(e==XmlPullParser.START_TAG&&p.name=="rootfile"){opfPath=p.getAttributeValue(null,"full-path");break};e=p.next()}
   val entry=opfPath?.let{zip.getEntry(it)} ?: return@use null
   val m=Xml.newPullParser();zip.getInputStream(entry).use{m.setInput(it,"UTF-8")}
   var title=file.nameWithoutExtension;var author="";e=m.eventType
   while(e!=XmlPullParser.END_DOCUMENT){if(e==XmlPullParser.START_TAG&&(m.name=="dc:title"||m.name=="dc:creator")){val tag=m.name;val value=m.nextText().trim();if(tag=="dc:title"&&value.isNotEmpty())title=value;if(tag=="dc:creator"&&value.isNotEmpty())author=value;e=m.eventType}else e=m.next()}
   title to author
  }
 }.getOrNull() ?: (file.nameWithoutExtension to "")
}
