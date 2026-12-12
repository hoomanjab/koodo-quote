package com.fidiboquote.koodo

import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

object AiSettingsDialog {
 fun show(context:Context){
  val p=context.getSharedPreferences("reader_ai",Context.MODE_PRIVATE)
  val root=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(24,8,24,0)}
  val base=EditText(context).apply{hint="API Base URL";setText(p.getString("base_url","https://api.openai.com/v1"))}
  val key=EditText(context).apply{hint="API Key";setText(p.getString("api_key",""));inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD}
  val model=EditText(context).apply{hint="Model";setText(p.getString("model","gpt-4o-mini"))}
  val target=EditText(context).apply{hint="Target language";setText(p.getString("target_language","Persian"))}
  root.addView(base);root.addView(key);root.addView(model);root.addView(target)
  AlertDialog.Builder(context).setTitle("AI provider settings").setMessage("Compatible with OpenAI Chat Completions APIs. You will need an API key and, depending on the provider, available credits.").setView(root)
   .setPositiveButton("Save"){_,_->
    p.edit().putString("base_url",base.text.toString().trim()).putString("api_key",key.text.toString().trim()).putString("model",model.text.toString().trim()).putString("target_language",target.text.toString().trim()).apply()
    Toast.makeText(context,"تنظیمات Save شد",Toast.LENGTH_SHORT).show()
   }.setNegativeButton("Cancel",null).show()
 }
}
