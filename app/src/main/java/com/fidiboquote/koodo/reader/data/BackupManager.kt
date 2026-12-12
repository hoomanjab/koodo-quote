package com.fidiboquote.koodo.reader.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Portable local backup: database, imported book files and app preferences. */
object BackupManager {
 fun export(context:Context,destination:Uri){
  context.contentResolver.openOutputStream(destination)?.use{writeBackup(context,it)}?:error("Cannot create backup output")
 }
 fun exportFile(context:Context,destination:File){destination.outputStream().use{writeBackup(context,it)}}
 private fun writeBackup(context:Context,output:OutputStream){
  ZipOutputStream(output).use{zip->
   val db=context.getDatabasePath("reader-library.db")
   require(db.isFile){"Library database not found"}
   zipFile(zip,db,"reader-library.db")
   val books=File(context.filesDir,"books")
   if(books.exists())books.listFiles()?.filter{it.isFile}?.forEach{zipFile(zip,it,"books/${it.name}")}
   val fonts=File(context.filesDir,"fonts")
   if(fonts.exists())fonts.listFiles()?.filter{it.isFile}?.forEach{zipFile(zip,it,"fonts/${it.name}")}
   val prefs=File(context.applicationInfo.dataDir,"shared_prefs")
   if(prefs.exists())prefs.listFiles()?.filter{it.isFile&&it.extension=="xml"&&it.name!="reader_ai.xml"}?.forEach{zipFile(zip,it,"shared_prefs/${it.name}")}
  }
 }
 private fun zipFile(zip:ZipOutputStream,file:File,name:String){
  zip.putNextEntry(ZipEntry(name));file.inputStream().use{it.copyTo(zip)};zip.closeEntry()
 }
 fun restore(context:Context,source:Uri){
  context.contentResolver.openInputStream(source)?.use{restoreFromStream(context,it)}?:error("Cannot read backup")
 }
 fun restoreFile(context:Context,source:File){source.inputStream().use{restoreFromStream(context,it)}}
 private fun restoreFromStream(context:Context,input:InputStream){
  val temp=File(context.cacheDir,"reader-restore").apply{deleteRecursively();mkdirs()}
  var foundDatabase=false
  ZipInputStream(input).use{zip->
   var entry=zip.nextEntry
   while(entry!=null){
    val name=entry.name.replace('\\','/')
    require(!name.startsWith("/")&&!name.split('/').contains("..")){"Unsafe backup path"}
    val allowed=name=="reader-library.db"||name.startsWith("books/")||name.startsWith("fonts/")||name.startsWith("shared_prefs/")
    if(allowed&&!entry.isDirectory){
     val out=File(temp,name);out.parentFile?.mkdirs();out.outputStream().use{zip.copyTo(it)}
     if(name=="reader-library.db")foundDatabase=true
    }
    zip.closeEntry();entry=zip.nextEntry
   }
  }
  require(foundDatabase){"Backup does not contain the library database"}
  temp.resolve("reader-library.db").copyTo(context.getDatabasePath("reader-library.db"),overwrite=true)
  val books=temp.resolve("books")
  if(books.exists()){val target=File(context.filesDir,"books");target.deleteRecursively();target.mkdirs();books.listFiles()?.forEach{it.copyTo(File(target,it.name),overwrite=true)}}
  val fonts=temp.resolve("fonts")
  if(fonts.exists()){val target=File(context.filesDir,"fonts");target.deleteRecursively();target.mkdirs();fonts.listFiles()?.forEach{it.copyTo(File(target,it.name),overwrite=true)}}
  val prefs=temp.resolve("shared_prefs")
  if(prefs.exists()){val target=File(context.applicationInfo.dataDir,"shared_prefs");target.mkdirs();prefs.listFiles()?.forEach{it.copyTo(File(target,it.name),overwrite=true)}}
  temp.deleteRecursively()
 }
}
