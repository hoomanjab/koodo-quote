package com.fidiboquote.koodo.reader.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.fidiboquote.koodo.reader.model.*

/** Local-first storage. No account, subscription or remote quota is required. */
class LibraryDatabase(context:Context):SQLiteOpenHelper(context,"reader-library.db",null,3) {
 override fun onCreate(db:SQLiteDatabase) {
  db.execSQL("CREATE TABLE books(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,author TEXT NOT NULL DEFAULT '',format TEXT NOT NULL,local_path TEXT NOT NULL UNIQUE,cover_path TEXT,added_at INTEGER NOT NULL,last_opened_at INTEGER NOT NULL DEFAULT 0,progress REAL NOT NULL DEFAULT 0,current_location TEXT NOT NULL DEFAULT '')")
  db.execSQL("CREATE TABLE annotations(id INTEGER PRIMARY KEY AUTOINCREMENT,book_id INTEGER NOT NULL REFERENCES books(id) ON DELETE CASCADE,type TEXT NOT NULL,selected_text TEXT NOT NULL DEFAULT '',note TEXT NOT NULL DEFAULT '',location TEXT NOT NULL DEFAULT '',color INTEGER NOT NULL DEFAULT 0,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL,range_data TEXT NOT NULL DEFAULT '')")
  db.execSQL("CREATE TABLE collections(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE,created_at INTEGER NOT NULL)")
  db.execSQL("CREATE TABLE collection_books(collection_id INTEGER NOT NULL,book_id INTEGER NOT NULL,PRIMARY KEY(collection_id,book_id))")
  db.execSQL("CREATE TABLE reading_sessions(id INTEGER PRIMARY KEY AUTOINCREMENT,book_id INTEGER NOT NULL,seconds INTEGER NOT NULL,read_at INTEGER NOT NULL)")
  db.execSQL("CREATE INDEX annotations_book_idx ON annotations(book_id)")
  db.execSQL("CREATE INDEX books_title_idx ON books(title COLLATE NOCASE)")
 }
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
  if(oldVersion<2) {
   db.execSQL("ALTER TABLE annotations ADD COLUMN range_data TEXT NOT NULL DEFAULT ''")
   db.execSQL("CREATE TABLE IF NOT EXISTS collections(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE,created_at INTEGER NOT NULL)")
   db.execSQL("CREATE TABLE IF NOT EXISTS collection_books(collection_id INTEGER NOT NULL,book_id INTEGER NOT NULL,PRIMARY KEY(collection_id,book_id))")
  }
  if(oldVersion<3)db.execSQL("CREATE TABLE IF NOT EXISTS reading_sessions(id INTEGER PRIMARY KEY AUTOINCREMENT,book_id INTEGER NOT NULL,seconds INTEGER NOT NULL,read_at INTEGER NOT NULL)")
 }
 fun addBook(title:String,author:String,format:BookFormat,path:String,now:Long):Long {
  val v=ContentValues().apply{put("title",title);put("author",author);put("format",format.name);put("local_path",path);put("added_at",now)}
  val id=writableDatabase.insertWithOnConflict("books",null,v,SQLiteDatabase.CONFLICT_IGNORE)
  return if(id!=-1L)id else readableDatabase.rawQuery("SELECT id FROM books WHERE local_path=?",arrayOf(path)).use{if(it.moveToFirst())it.getLong(0)else -1L}
 }
 fun books(query:String="",sort:String="recent"):List<Book> {
  val order=when(sort){"title"->"title COLLATE NOCASE";"author"->"author COLLATE NOCASE";"added"->"added_at DESC";"progress"->"progress DESC";else->"last_opened_at DESC,added_at DESC"}
  val sql=if(query.isBlank())"SELECT * FROM books ORDER BY $order" else "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? ORDER BY $order"
  val args=if(query.isBlank())emptyArray()else arrayOf("%$query%","%$query%")
  return readableDatabase.rawQuery(sql,args).use{c->buildList{while(c.moveToNext())add(Book(c.getLong(0),c.getString(1),c.getString(2),BookFormat.valueOf(c.getString(3)),c.getString(4),c.getString(5),c.getLong(6),c.getLong(7),c.getFloat(8),c.getString(9)))}}
 }
 fun updateBookMetadata(bookId:Long,title:String,author:String){writableDatabase.execSQL("UPDATE books SET title=?,author=? WHERE id=?",arrayOf(title,author,bookId))}
 fun saveProgress(bookId:Long,location:String,fraction:Float,now:Long){writableDatabase.execSQL("UPDATE books SET current_location=?,progress=?,last_opened_at=? WHERE id=?",arrayOf(location,fraction.coerceIn(0f,1f),now,bookId))}
 fun addAnnotation(a:BookAnnotation):Long {
  val v=ContentValues().apply{put("book_id",a.bookId);put("type",a.type.name);put("selected_text",a.selectedText);put("note",a.note);put("location",a.location);put("color",a.color);put("created_at",a.createdAt);put("updated_at",a.updatedAt);put("range_data",a.rangeData)}
  return writableDatabase.insert("annotations",null,v)
 }
 fun annotations(bookId:Long):List<BookAnnotation> =
  readableDatabase.rawQuery("SELECT * FROM annotations WHERE book_id=? ORDER BY created_at DESC",arrayOf(bookId.toString())).use{c->
   buildList{while(c.moveToNext())add(BookAnnotation(c.getLong(0),c.getLong(1),AnnotationType.valueOf(c.getString(2)),c.getString(3),c.getString(4),c.getString(5),c.getInt(6),c.getLong(7),c.getLong(8),c.getString(9)))}
  }
 fun deleteAnnotation(id:Long){writableDatabase.delete("annotations","id=?",arrayOf(id.toString()))}
 fun createCollection(name:String,now:Long=System.currentTimeMillis()):Long{val v=ContentValues().apply{put("name",name);put("created_at",now)};return writableDatabase.insertWithOnConflict("collections",null,v,SQLiteDatabase.CONFLICT_IGNORE)}
 fun collections():List<BookCollection> = readableDatabase.rawQuery("SELECT id,name,created_at FROM collections ORDER BY name COLLATE NOCASE",null).use{c->buildList{while(c.moveToNext())add(BookCollection(c.getLong(0),c.getString(1),c.getLong(2)))}}
 fun addBookToCollection(collectionId:Long,bookId:Long){writableDatabase.execSQL("INSERT OR IGNORE INTO collection_books(collection_id,book_id) VALUES(?,?)",arrayOf(collectionId,bookId))}
 fun booksInCollection(collectionId:Long):List<Book> = readableDatabase.rawQuery("SELECT b.* FROM books b JOIN collection_books cb ON b.id=cb.book_id WHERE cb.collection_id=? ORDER BY b.title COLLATE NOCASE",arrayOf(collectionId.toString())).use{c->buildList{while(c.moveToNext())add(Book(c.getLong(0),c.getString(1),c.getString(2),BookFormat.valueOf(c.getString(3)),c.getString(4),c.getString(5),c.getLong(6),c.getLong(7),c.getFloat(8),c.getString(9)))}}
 fun recordReadingSession(bookId:Long,seconds:Long,readAt:Long){if(seconds>0)writableDatabase.execSQL("INSERT INTO reading_sessions(book_id,seconds,read_at) VALUES(?,?,?)",arrayOf(bookId,seconds,readAt))}
 fun readingStats():ReadingStats = readableDatabase.rawQuery("SELECT COALESCE((SELECT SUM(seconds) FROM reading_sessions),0),(SELECT COUNT(*) FROM reading_sessions),(SELECT COUNT(*) FROM books WHERE progress>=0.999),(SELECT COUNT(*) FROM books)",null).use{c->if(c.moveToFirst())ReadingStats(c.getLong(0),c.getInt(1),c.getInt(2),c.getInt(3))else ReadingStats(0,0,0,0)}
 fun deleteBook(id:Long){writableDatabase.delete("annotations","book_id=?",arrayOf(id.toString()));writableDatabase.delete("collection_books","book_id=?",arrayOf(id.toString()));writableDatabase.delete("books","id=?",arrayOf(id.toString()))}
}
