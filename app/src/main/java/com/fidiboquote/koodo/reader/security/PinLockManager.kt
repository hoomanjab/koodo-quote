package com.fidiboquote.koodo.reader.security

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinLockManager{
 private const val PREFS="reader_pin"
 private const val ITERATIONS=120000
 private fun prefs(context:Context)=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
 fun isEnabled(context:Context)=prefs(context).contains("hash")&&prefs(context).contains("salt")
 fun setPin(context:Context,pin:String){
  require(pin.length>=4){"PIN must contain at least four digits"}
  val salt=ByteArray(16).also{SecureRandom().nextBytes(it)}
  val hash=derive(pin,salt)
  prefs(context).edit().putString("salt",Base64.encodeToString(salt,Base64.NO_WRAP)).putString("hash",Base64.encodeToString(hash,Base64.NO_WRAP)).apply()
 }
 fun verify(context:Context,pin:String):Boolean{
  val p=prefs(context);val salt=p.getString("salt",null)?:return false;val expected=p.getString("hash",null)?:return false
  val actual=runCatching{derive(pin,Base64.decode(salt,Base64.NO_WRAP))}.getOrNull()?:return false
  return java.security.MessageDigest.isEqual(actual,Base64.decode(expected,Base64.NO_WRAP))
 }
 fun clear(context:Context){prefs(context).edit().clear().apply()}
 private fun derive(pin:String,salt:ByteArray):ByteArray{
  val spec=PBEKeySpec(pin.toCharArray(),salt,ITERATIONS,256)
  return try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}finally{spec.clearPassword()}
 }
}
