package com.fidiboquote.koodo.reader.net

import android.content.Context
import android.util.Base64
import com.fidiboquote.koodo.reader.data.BackupManager
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object WebDavSync{
 private fun connection(address:String,user:String,password:String,method:String):HttpURLConnection{
  require(address.startsWith("https://")||address.startsWith("http://")){"WebDAV URL must use HTTP or HTTPS"}
  return (URL(address).openConnection() as HttpURLConnection).apply{
   requestMethod=method;connectTimeout=30000;readTimeout=180000
   if(user.isNotBlank())setRequestProperty("Authorization","Basic "+Base64.encodeToString("$user:$password".toByteArray(),Base64.NO_WRAP))
  }
 }
 fun upload(context:Context,address:String,user:String,password:String){
  val temp=File(context.cacheDir,"reader-webdav-backup.zip")
  try{
   BackupManager.exportFile(context,temp)
   val c=connection(address,user,password,"PUT")
   try{
    c.doOutput=true;c.setRequestProperty("Content-Type","application/zip");c.setFixedLengthStreamingMode(temp.length())
    temp.inputStream().use{input->c.outputStream.use{input.copyTo(it)}}
    val status=c.responseCode
    if(status !in 200..299)throw IllegalStateException("WebDAV upload HTTP $status")
   }finally{c.disconnect()}
  }finally{temp.delete()}
 }
 fun download(context:Context,address:String,user:String,password:String){
  val temp=File(context.cacheDir,"reader-webdav-restore.zip")
  try{
   val c=connection(address,user,password,"GET")
   try{
    val status=c.responseCode
    if(status !in 200..299)throw IllegalStateException("WebDAV download HTTP $status")
    if(c.contentLengthLong>512L*1024*1024)throw IllegalStateException("Backup is larger than 512 MB")
    c.inputStream.use{input->temp.outputStream().use{input.copyTo(it)}}
   }finally{c.disconnect()}
   BackupManager.restoreFile(context,temp)
  }finally{temp.delete()}
 }
}
