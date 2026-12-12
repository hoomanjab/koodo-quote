package com.fidiboquote.koodo.reader.data

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AnnotationExportManager{
 fun export(context:Context,destination:Uri,format:String){
  val dbFile=context.getDatabasePath("reader-library.db")
  require(dbFile.isFile){"Library database not found"}
  val db=SQLiteDatabase.openDatabase(dbFile.path,null,SQLiteDatabase.OPEN_READONLY)
  val rows=mutableListOf<List<String>>()
  try{
   db.rawQuery("SELECT b.title,b.author,a.type,a.selected_text,a.note,a.location,a.created_at FROM annotations a JOIN books b ON b.id=a.book_id ORDER BY a.created_at",null).use{c->
    while(c.moveToNext())rows.add((0..6).map{c.getString(it).orEmpty()})
   }
  }finally{db.close()}
  val output=when(format){
   "txt"->buildString{rows.forEach{r->appendLine(r[0]);appendLine(r[2]);if(r[3].isNotBlank())appendLine(r[3]);if(r[4].isNotBlank())appendLine(r[4]);appendLine()}}
   "html"->buildString{
    append("<!doctype html><html lang=\"fa\"><meta charset=\"utf-8\"><title>Reading notes</title><body>")
    rows.forEach{r->append("<article><h2>").append(html(r[0])).append("</h2><p>").append(html(r[1])).append(" · ").append(html(r[2])).append("</p>");if(r[3].isNotBlank())append("<blockquote>").append(html(r[3])).append("</blockquote>");if(r[4].isNotBlank())append("<p>").append(html(r[4])).append("</p>");append("</article>")}
    append("</body></html>")
   }
   "csv"->buildString{
    appendLine("Book,Author,Type,Selected text,Note,Location,Created")
    rows.forEach{r->appendLine(r.joinToString(","){csv(it)})}
   }
   else->buildString{
    appendLine("# Reading notes and highlights")
    rows.forEach{r->
     appendLine()
     appendLine("## "+r[0])
     if(r[1].isNotBlank())appendLine("**Author:** "+r[1])
     appendLine("**Type:** "+r[2])
     if(r[3].isNotBlank())appendLine("> "+r[3].replace("\n","\n> "))
     if(r[4].isNotBlank())appendLine("\n"+r[4])
     if(r[5].isNotBlank())appendLine("\n**Location:** "+r[5])
     appendLine("\n**Created:** "+SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date(r[6].toLongOrNull()?:0L)))
    }
   }
  }
  context.contentResolver.openOutputStream(destination)?.use{it.write(output.toByteArray(Charsets.UTF_8))}?:error("Cannot write export file")
 }
 private fun html(value:String)=value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\\\"","&quot;")
 private fun csv(value:String):String="\""+value.replace("\"","\"\"")+"\""
}
