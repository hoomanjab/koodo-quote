package com.fidiboquote.koodo.reader.net

import android.content.Context
import android.util.Base64
import android.util.Xml
import com.fidiboquote.koodo.reader.data.LibraryDatabase
import com.fidiboquote.koodo.reader.model.BookFormat
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class OpdsItem(val title:String,val author:String,val summary:String,val url:String,val mediaType:String)
class OpdsClient(private val context:Context,private val db:LibraryDatabase){
 private fun open(address:String,user:String,password:String):HttpURLConnection{
  val c=(URL(address).openConnection() as HttpURLConnection).apply{requestMethod="GET";connectTimeout=20000;readTimeout=90000;setRequestProperty("Accept","application/atom+xml, application/xml, */*")}
  if(user.isNotBlank())c.setRequestProperty("Authorization","Basic "+Base64.encodeToString("$user:$password".toByteArray(),Base64.NO_WRAP))
  return c
 }
 fun browse(address:String,user:String="",password:String=""):List<OpdsItem>{
  require(address.startsWith("https://")||address.startsWith("http://")){"OPDS URL must use HTTP or HTTPS"}
  val c=open(address,user,password)
  try{
   val status=c.responseCode
   if(status !in 200..299)throw IllegalStateException("OPDS HTTP $status")
   val parser=Xml.newPullParser();c.inputStream.use{parser.setInput(it,null)}
   val items=mutableListOf<OpdsItem>()
   var inEntry=false;var title="";var author="";var summary="";var href="";var media=""
   var event=parser.eventType
   while(event!=XmlPullParser.END_DOCUMENT){
    if(event==XmlPullParser.START_TAG){
     when(parser.name){
      "entry"->{inEntry=true;title="";author="";summary="";href="";media=""}
      "title"->if(inEntry)title=parser.nextText().trim()
      "name"->if(inEntry&&author.isBlank())author=parser.nextText().trim()
      "summary","content"->if(inEntry&&summary.isBlank())summary=parser.nextText().trim()
      "link"->if(inEntry){
       val rel=parser.getAttributeValue(null,"rel").orEmpty()
       val candidate=parser.getAttributeValue(null,"href").orEmpty()
       val type=parser.getAttributeValue(null,"type").orEmpty()
       if(candidate.isNotBlank()&&(rel.contains("acquisition",true)||type in setOf("application/epub+zip","application/pdf","application/x-mobipocket-ebook","text/plain"))){
        href=runCatching{URI(address).resolve(candidate).toString()}.getOrDefault(candidate);media=type
       }
      }
     }
    }else if(event==XmlPullParser.END_TAG&&parser.name=="entry"){
     if(href.isNotBlank()&&title.isNotBlank())items.add(OpdsItem(title,author,summary,href,media))
     inEntry=false
    }
    event=parser.next()
   }
   return items
  }finally{c.disconnect()}
 }
 fun download(item:OpdsItem,user:String="",password:String=""):Long{
  val c=open(item.url,user,password)
  try{
   val status=c.responseCode
   if(status !in 200..299)throw IllegalStateException("Book download HTTP $status")
   val pathExt=runCatching{URI(item.url).path.substringAfterLast('.').lowercase()}.getOrDefault("")
   val mimeExt=when(item.mediaType.lowercase()){"application/epub+zip"->"epub";"application/pdf"->"pdf";"application/x-mobipocket-ebook"->"mobi";"text/plain"->"txt";"application/vnd.comicbook+zip"->"cbz";else->""}
   val ext=if(pathExt in BookFormat.entries.map{it.extension})pathExt else mimeExt
   val format=BookFormat.fromName("book.$ext")
   require(format!=BookFormat.UNKNOWN){"Unsupported OPDS book format"}
   val dir=File(context.filesDir,"books").apply{mkdirs()}
   val safe=item.title.replace(Regex("[^\\p{L}\\p{N}._ -]"),"_").take(80).ifBlank{"book"}
   val file=File(dir,"$safe-${System.currentTimeMillis()}.$ext")
   c.inputStream.use{input->file.outputStream().use{input.copyTo(it)}}
   val id=db.addBook(item.title,item.author,format,file.absolutePath,System.currentTimeMillis())
   check(id>0){"Could not add downloaded book"}
   return id
  }finally{c.disconnect()}
 }
}
