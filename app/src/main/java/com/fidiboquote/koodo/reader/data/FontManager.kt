package com.fidiboquote.koodo.reader.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

data class ReaderFont(val family:String,val fileName:String)
object FontManager {
 fun importFont(context:Context,uri:Uri):ReaderFont {
  val display=context.contentResolver.query(uri,null,null,null,null)?.use{c->
   val i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(c.moveToFirst()&&i>=0)c.getString(i)else null
  }?: "CustomFont.ttf"
  val ext=display.substringAfterLast('.', "ttf").lowercase()
  require(ext=="ttf"||ext=="otf"){"Only TTF and OTF fonts are supported."}
  val dir=File(context.filesDir,"fonts").apply{mkdirs()}
  val safe=display.replace(Regex("[^\\p{L}\\p{N}._ -]"),"_").take(120)
  val target=File(dir,safe)
  context.contentResolver.openInputStream(uri).use{input->requireNotNull(input);target.outputStream().use{input.copyTo(it)}}
  return ReaderFont(safe.substringBeforeLast('.'),safe)
 }
 fun fonts(context:Context):List<ReaderFont> = File(context.filesDir,"fonts").listFiles()?.filter{it.isFile&&it.extension.lowercase() in setOf("ttf","otf")}?.map{ReaderFont(it.nameWithoutExtension,it.name)}?:emptyList()
}
