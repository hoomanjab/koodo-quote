package com.fidiboquote.koodo.reader.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fidiboquote.koodo.reader.model.*

/** Local-first library. No account, subscription or remote book quota is involved. */
class LibraryDatabase(context: Context) : SQLiteOpenHelper(context, "reader-library.db", null, 1) {
 override fun onCreate(db: SQLiteDatabase) {
  db.execSQL("CREATE TABLE books(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,author TEXT NOT NULL DEFAULT '',format TEXT NOT NULL,local_path TEXT NOT NULL UNIQUE,cover_path TEXT,added_at INTEGER NOT NULL,last_opened_at INTEGER NOT NULL DEFAULT 0,progress REAL NOT NULL DEFAULT 0,current_location TEXT NOT NULL DEFAULT '')")
  db.execSQL("CREATE TABLE annotations(id INTEGER PRIMARY KEY AUTOINCREMENT,book_id INTEGER NOT NULL REFERENCES books(id) ON DELETE CASCADE,type TEXT NOT NULL,selected_text TEXT NOT NULL DEFAULT '',note TEXT NOT NULL DEFAULT '',location TEXT NOT NULL DEFAULT '',color INTEGER NOT NULL DEFAULT 0,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)")
  db.execSQL("CREATE INDEX annotations_book_idx ON annotations(book_id)")
  db.execSQL("CREATE INDEX books_title_idx ON books(title COLLATE NOCASE)")
 }
 override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { /* Add explicit migrations; never discard user data. */ }
 fun addBook(title:String,author:String,format:BookFormat,path:String,now:Long):Long {
  val v=ContentValues().apply { put("title",title);put("author",author);put("format",format.name);put("local_path",path);put("added_at",now) }
  val id=writableDatabase.insertWithOnConflict("books",null,v,SQLiteDatabase.CONFLICT_IGNORE)
  return if(id!=-1L) id else readableDatabase.rawQuery("SELECT id FROM books WHERE local_path=?",arrayOf(path)).use { if(it.moveToFirst()) it.getLong(0) else -1L }
 }
 fun books(query:String=""):List<Book> {
  val sql=if(query.isBlank()) "SELECT * FROM books ORDER BY last_opened_at DESC,added_at DESC" else "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? ORDER BY title COLLATE NOCASE"
  val args=if(query.isBlank()) emptyArray() else arrayOf("%$query%","%$query%")
  return readableDatabase.rawQuery(sql,args).use { c -> buildList { while(c.moveToNext()) add(Book(c.getLong(0),c.getString(1),c.getString(2),BookFormat.valueOf(c.getString(3)),c.getString(4),c.getString(5),c.getLong(6),c.getLong(7),c.getFloat(8),c.getString(9))) } }
 }
 fun saveProgress(bookId:Long,location:String,fraction:Float,now:Long) { writableDatabase.execSQL("UPDATE books SET current_location=?,progress=?,last_opened_at=? WHERE id=?",arrayOf(location,fraction.coerceIn(0f,1f),now,bookId)) }
 fun addAnnotation(a:BookAnnotation):Long {
  val v=ContentValues().apply { put("book_id",a.bookId);put("type",a.type.name);put("selected_text",a.selectedText);put("note",a.note);put("location",a.location);put("color",a.color);put("created_at",a.createdAt);put("updated_at",a.updatedAt) }
  return writableDatabase.insert("annotations",null,v)
 }
 fun deleteBook(id:Long) { writableDatabase.delete("annotations","book_id=?",arrayOf(id.toString()));writableDatabase.delete("books","id=?",arrayOf(id.toString())) }
}
