package com.fidiboquote.koodo.reader.engine

import android.net.Uri
import java.io.File
import java.util.ArrayDeque
import java.util.zip.ZipFile

data class EpubChapter(val id:String,val title:String,val html:String,val href:String)
/** EPUB package reader: resolves manifest resources and follows the spine order. */
class EpubContentLoader {
 fun chapters(file:File):List<EpubChapter> = ZipFile(file).use { zip ->
  val container=zip.getInputStream(zip.getEntry("META-INF/container.xml")).bufferedReader().use{it.readText()}
  val opfPath=Regex("""full-path=["']([^"']+)["']""").find(container)?.groupValues?.get(1) ?: error("Missing EPUB package document")
  val opf=zip.getInputStream(zip.getEntry(opfPath) ?: error("Missing OPF file")).bufferedReader().use{it.readText()}
  val base=opfPath.substringBeforeLast('/',"")
  val manifest=Regex("""<item\\b([^>]+)>""",RegexOption.IGNORE_CASE).findAll(opf).associate { m ->
   val a=m.groupValues[1];val id=Regex("""id=["']([^"']+)["']""").find(a)?.groupValues?.get(1).orEmpty()
   id to (Regex("""href=["']([^"']+)["']""").find(a)?.groupValues?.get(1).orEmpty() to Regex("""media-type=["']([^"']+)["']""").find(a)?.groupValues?.get(1).orEmpty())
  }
  val spine=Regex("""<itemref\\b[^>]*idref=["']([^"']+)["'][^>]*/?>""",RegexOption.IGNORE_CASE).findAll(opf).map{it.groupValues[1]}.toList()
  spine.mapIndexedNotNull { index,id ->
   val (href,mime)=manifest[id] ?: return@mapIndexedNotNull null
   if(!mime.contains("html")&&!href.endsWith(".xhtml",true)&&!href.endsWith(".html",true)) return@mapIndexedNotNull null
   val path=normalize("$base/$href");val entry=zip.getEntry(path) ?: return@mapIndexedNotNull null
   val html=zip.getInputStream(entry).bufferedReader().use{it.readText()}
   EpubChapter(id,"Chapter ${index+1}",html,path)
  }
 }
 private fun normalize(path:String):String {
  val parts=ArrayDeque<String>();path.split('/').forEach{when(it){ "", "."->Unit;".."->if(parts.isNotEmpty())parts.removeLast();else->parts.addLast(it)}}
  return parts.joinToString("/")
 }
 fun htmlDocument(chapter:EpubChapter):String = """<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;padding:1.2em;font-family:serif;font-size:1.05rem;line-height:1.85;overflow-wrap:anywhere;direction:auto;text-align:start}img{max-width:100%;height:auto}pre{white-space:pre-wrap}</style></head><body>${chapter.html}</body></html>"""
}
