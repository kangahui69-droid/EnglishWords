package com.englishwords.data.dao
import androidx.room.*
import com.englishwords.data.entity.Word
import kotlinx.coroutines.flow.Flow
/**
 *
 * 单词数据库操作
 */
@Dao
interface WordDao {
    @Query("SELECT * FROM words ORDER BY lessonId ASC, lessonOrder ASC")
    fun getAllWords(): Flow<List<Word>>
    @Query("SELECT * FROM words ORDER BY lessonId ASC, lessonOrder ASC LIMIT :limit OFFSET :offset")
    suspend fun getWordsByPage(offset: Int, limit: Int): List<Word>
    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getWordById(id: Int): Word?
    @Query("SELECT * FROM words WHERE word LIKE '%' || :keyword || '%' OR definition LIKE '%' || :keyword || '%' OR mnemonic LIKE '%' || :keyword || '%' ORDER BY lessonId ASC, lessonOrder ASC")
    fun searchWords(keyword: String): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE lessonId = :lessonId ORDER BY lessonOrder ASC")
    fun getWordsByLesson(lessonId: Int): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE pos = :pos ORDER BY lessonId ASC, lessonOrder ASC")
    fun getWordsByPos(pos: String): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE isFavorite = 1 ORDER BY lessonId ASC, lessonOrder ASC")
    fun getFavoriteWords(): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE isLearned = 1 ORDER BY lessonId ASC, lessonOrder ASC")
    fun getLearnedWords(): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE isLearned = 1 ORDER BY lessonId ASC, lessonOrder ASC")
    suspend fun getLearnedWordsList(): List<Word>
    @Query("SELECT * FROM words WHERE isLearned = 1 AND mastery < 5 ORDER BY lessonId ASC, lessonOrder ASC")
    fun getReviewWords(): Flow<List<Word>>
    @Query("SELECT * FROM words WHERE id IN (:ids) ORDER BY lessonId ASC, lessonOrder ASC")
    suspend fun getWordsByIds(ids: List<Int>): List<Word>
    @Query("SELECT * FROM words WHERE isLearned = 0 ORDER BY lessonId ASC, lessonOrder ASC LIMIT :limit")
    suspend fun getNewWords(limit: Int): List<Word>
    @Query("SELECT * FROM words WHERE id NOT IN (:excludeIds) AND mastery < 5 ORDER BY lessonId ASC, lessonOrder ASC LIMIT :limit")
    suspend fun getNewWordsExclude(limit: Int, excludeIds: List<Int>): List<Word>
    @Query("SELECT * FROM words WHERE isLearned = 0 AND (lessonId > :lessonId OR (lessonId = :lessonId AND lessonOrder > :lessonOrder)) ORDER BY lessonId ASC, lessonOrder ASC LIMIT :limit")
    suspend fun getNextUnlearnedWords(lessonId: Int, lessonOrder: Int, limit: Int): List<Word>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<Word>)
    @Update
    suspend fun updateWord(word: Word)
    @Update
    suspend fun updateWords(words: List<Word>)
    @Query("UPDATE words SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Int)
    @Query("UPDATE words SET isLearned = 1, mastery = :mastery, reviewCount = reviewCount + 1 WHERE id = :id")
    suspend fun markAsLearned(id: Int, mastery: Int)
    @Query("UPDATE words SET mastery = :mastery, wrongCount = wrongCount + :wrongDelta WHERE id = :id")
    suspend fun updateMastery(id: Int, mastery: Int, wrongDelta: Int)
    @Query("SELECT COUNT(*) FROM words")
    suspend fun getWordCount(): Int
    @Query("SELECT COUNT(*) FROM words WHERE isLearned = 1")
    suspend fun getLearnedCount(): Int
    @Query("SELECT COUNT(*) FROM words WHERE isFavorite = 1")
    suspend fun getFavoriteCount(): Int
}
