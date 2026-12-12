package com.fidiboquote.koodo.reader.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiService {
 fun complete(context:Context,kind:String,text:String):String {
  val prefs=context.getSharedPreferences("reader_ai",Context.MODE_PRIVATE)
  val base=prefs.getString("base_url","https://api.openai.com/v1")!!.trimEnd('/')
  val key=prefs.getString("api_key","").orEmpty()
  val model=prefs.getString("model","gpt-4o-mini").orEmpty()
  val target=prefs.getString("target_language","Persian").orEmpty()
  require(key.isNotBlank()){"ابتدا کلید API را در تنظیمات هوش مصنوعی وارد کن."}
  val instruction=when(kind){
   "translate"->"Translate the supplied passage into $target. Preserve tone, terminology, paragraphing and meaning. Return only the translation."
   "dictionary"->"Create a concise learner dictionary entry for the supplied word or phrase. Include pronunciation if known, part of speech, clear English definition, Persian meaning, usage notes and two short examples. Use the surrounding text as context."
   "explain"->"Explain the supplied passage in clear, accurate $target. Clarify difficult references and concepts without inventing facts."
   "summarize"->"Summarize the supplied passage in $target. Preserve its main claims and important distinctions."
   else->"You are a careful reading assistant. Answer in $target, refer closely to the supplied book passage and distinguish facts from interpretation."
  }
  val body=JSONObject().put("model",model).put("temperature",0.3).put("messages",JSONArray()
   .put(JSONObject().put("role","system").put("content",instruction))
   .put(JSONObject().put("role","user").put("content",text)))
  val connection=(URL("$base/chat/completions").openConnection() as HttpURLConnection).apply{
   requestMethod="POST";connectTimeout=20000;readTimeout=90000;doOutput=true
   setRequestProperty("Authorization","Bearer $key");setRequestProperty("Content-Type","application/json")
   setRequestProperty("Accept","application/json")
  }
  return try{
   connection.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
   val status=connection.responseCode
   val stream=if(status in 200..299)connection.inputStream else connection.errorStream
   val response=stream.bufferedReader().use{it.readText()}
   if(status !in 200..299)throw IllegalStateException("AI API ($status): "+runCatching{JSONObject(response).optJSONObject("error")?.optString("message")}.getOrNull().orEmpty().ifBlank{"درخواست ناموفق بود."})
   val content=JSONObject(response).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
   content.ifBlank{"پاسخ خالی از سرویس دریافت شد."}
  }finally{connection.disconnect()}
 }
 fun recognizeImage(context:Context,dataUrl:String):String {
  val prefs=context.getSharedPreferences("reader_ai",Context.MODE_PRIVATE)
  val base=prefs.getString("base_url","https://api.openai.com/v1")!!.trimEnd('/')
  val key=prefs.getString("api_key","").orEmpty()
  val model=prefs.getString("model","gpt-4o-mini").orEmpty()
  require(key.isNotBlank()){"برای OCR ابتدا کلید API را تنظیم کن."}
  val content=JSONArray()
   .put(JSONObject().put("type","text").put("text","Extract all readable text from this scanned book page. Preserve paragraphs and language. Return only the extracted text."))
   .put(JSONObject().put("type","image_url").put("image_url",JSONObject().put("url",dataUrl)))
  val body=JSONObject().put("model",model).put("temperature",0).put("messages",JSONArray()
   .put(JSONObject().put("role","user").put("content",content)))
  val connection=(URL("$base/chat/completions").openConnection() as HttpURLConnection).apply{
   requestMethod="POST";connectTimeout=30000;readTimeout=120000;doOutput=true
   setRequestProperty("Authorization","Bearer $key");setRequestProperty("Content-Type","application/json")
  }
  return try{
   connection.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
   val status=connection.responseCode
   val response=(if(status in 200..299)connection.inputStream else connection.errorStream).bufferedReader().use{it.readText()}
   if(status !in 200..299)throw IllegalStateException("OCR API ($status): "+runCatching{JSONObject(response).optJSONObject("error")?.optString("message")}.getOrNull().orEmpty())
   JSONObject(response).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
  }finally{connection.disconnect()}
 }

}
