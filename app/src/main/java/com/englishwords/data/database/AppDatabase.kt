package com.englishwords.data.database
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.englishwords.data.dao.WordDao
import com.englishwords.data.entity.Word
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
/** Room数据库 */
@Database(entities = [Word::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "english_words_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
        /** 从JSON预填充数据库 */
        suspend fun prepopulate(context: Context) {
            withContext(Dispatchers.IO) {
                val dao = getDatabase(context).wordDao()
                try {
                    val count = dao.getWordCount()
                    if (count > 0) {
                        return@withContext
                    }
                    val jsonString = context.resources.openRawResource(
                        context.resources.getIdentifier("words", "raw", context.packageName)
                    ).bufferedReader().readText()
                    val jsonObject = JSONObject(jsonString)
                    val wordsArray = jsonObject.getJSONArray("words")
                    val words = mutableListOf<Word>()
                    for (i in 0 until wordsArray.length()) {
                        val wordObj = wordsArray.getJSONObject(i)
                        val lessonId = wordObj.optInt("lessonId", 1)
                        val lessonOrder = wordObj.optInt("lessonOrder", i + 1)
                        val id = lessonId * 1000 + lessonOrder
                        words.add(
                            Word(
                                id = id,
                                lessonId = lessonId,
                                lessonOrder = lessonOrder,
                                word = wordObj.optString("word", ""),
                                phonetic = wordObj.optString("phonetic", ""),
                                pos = wordObj.optString("pos", ""),
                                definition = wordObj.optString("definition", ""),
                                rank = wordObj.optInt("rank", 0),
                                mnemonic = wordObj.optString("mnemonic", ""),
                                collocation = wordObj.optString("collocation", ""),
                                etymology = wordObj.optString("etymology", ""),
                                derivation = wordObj.optString("derivation", ""),
                                mastery = 0,
                                isLearned = false,
                                isFavorite = false,
                                reviewCount = 0,
                                wrongCount = 0
                            )
                        )
                    }
                    dao.insertAll(words)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
