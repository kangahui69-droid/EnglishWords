package com.englishwords.repository
import com.englishwords.data.dao.WordDao
import com.englishwords.data.entity.Word
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
/** 单词数据仓库 */
class WordRepository(private val wordDao: WordDao) {
    fun getAllWords(): Flow<List<Word>> = wordDao.getAllWords()
    fun getLearnedWords(): Flow<List<Word>> = wordDao.getLearnedWords()
    suspend fun getLearnedWordsList(): List<Word> = wordDao.getLearnedWordsList()
    suspend fun getWordsByPage(page: Int, pageSize: Int): List<Word> {
        val offset = (page - 1) * pageSize
        return wordDao.getWordsByPage(offset, pageSize)
    }
    suspend fun getWordById(id: Int): Word? = wordDao.getWordById(id)
    fun searchWords(keyword: String): Flow<List<Word>> = wordDao.searchWords(keyword)
    fun getWordsByPos(pos: String): Flow<List<Word>> = wordDao.getWordsByPos(pos)
    fun getFavorites(): Flow<List<Word>> = wordDao.getFavoriteWords()
    fun getReviewWords(): Flow<List<Word>> = wordDao.getReviewWords()
    suspend fun getReviewWordsList(): List<Word> {
        return wordDao.getReviewWords().first()
    }
    suspend fun getWordsByIds(ids: List<Int>): List<Word> = wordDao.getWordsByIds(ids)
    suspend fun getNewWords(count: Int): List<Word> = wordDao.getNewWords(count)
    suspend fun getNewWordsExclude(count: Int, excludeIds: List<Int>): List<Word> = wordDao.getNewWordsExclude(count, excludeIds)
    suspend fun getNextUnlearnedWords(lessonId: Int, lessonOrder: Int, limit: Int): List<Word> =
        wordDao.getNextUnlearnedWords(lessonId, lessonOrder, limit)
    fun getWordsByLesson(lessonId: Int): Flow<List<Word>> = wordDao.getWordsByLesson(lessonId)
    suspend fun toggleFavorite(id: Int) = wordDao.toggleFavorite(id)
    suspend fun markAsLearned(id: Int, mastery: Int) = wordDao.markAsLearned(id, mastery)
    suspend fun updateMastery(id: Int, mastery: Int, wrongDelta: Int = 0) =
        wordDao.updateMastery(id, mastery, wrongDelta)
    suspend fun updateWord(word: Word) = wordDao.updateWord(word)
    suspend fun getWordCount(): Int = wordDao.getWordCount()
    suspend fun getLearnedCount(): Int = wordDao.getLearnedCount()
    suspend fun getFavoriteCount(): Int = wordDao.getFavoriteCount()
}
