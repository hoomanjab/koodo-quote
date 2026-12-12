package com.fidiboquote.koodo.reader.model

data class Book(val id:Long,val title:String,val author:String,val format:BookFormat,val localPath:String,val coverPath:String?,val addedAt:Long,val lastOpenedAt:Long,val progress:Float,val currentLocation:String)
enum class BookFormat(val extension:String) {
 EPUB("epub"),PDF("pdf"),TXT("txt"),MOBI("mobi"),AZW("azw"),AZW3("azw3"),FB2("fb2"),DOCX("docx"),DOC("doc"),RTF("rtf"),CBZ("cbz"),CBR("cbr"),CBT("cbt"),CB7("cb7"),DJVU("djvu"),DJV("djv"),XPS("xps"),OXPS("oxps"),OFD("ofd"),CHM("chm"),HTML("html"),XHTML("xhtml"),MHTML("mhtml"),HTM("htm"),XML("xml"),PPTX("pptx"),PPT("ppt"),MD("md"),UMD("umd"),KDZ("kdz"),UNKNOWN("");
 companion object { fun fromName(name:String)=entries.firstOrNull{it.extension==name.substringAfterLast('.',"").lowercase()}?:UNKNOWN }
}
enum class AnnotationType { HIGHLIGHT,NOTE,BOOKMARK,QUOTE }
data class BookAnnotation(val id:Long,val bookId:Long,val type:AnnotationType,val selectedText:String,val note:String,val location:String,val color:Int,val createdAt:Long,val updatedAt:Long,val rangeData:String="")
data class BookCollection(val id:Long,val name:String,val createdAt:Long)

data class ReadingStats(val totalSeconds:Long,val sessions:Int,val completedBooks:Int,val totalBooks:Int)
