package com.englishwords.viewmodel
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.englishwords.data.database.AppDatabase
import com.englishwords.data.entity.Word
import com.englishwords.repository.WordRepository
import com.englishwords.util.PreferencesManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
class WordViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WordRepository
    private val _words = MutableStateFlow<List<Word>>(emptyList())
    val words: StateFlow<List<Word>> = _words.asStateFlow()
    private val _currentWord = MutableStateFlow<Word?>(null)
    val currentWord: StateFlow<Word?> = _currentWord.asStateFlow()
    private val _favorites = MutableStateFlow<List<Word>>(emptyList())
    val favorites: StateFlow<List<Word>> = _favorites.asStateFlow()
    private val _studyProgress = MutableStateFlow(StudyProgress())
    val studyProgress: StateFlow<StudyProgress> = _studyProgress.asStateFlow()
    private val _stats = MutableStateFlow(StudyStats())
    val stats: StateFlow<StudyStats> = _stats.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // 测试相关
    private val _testWords = MutableStateFlow<List<Word>>(emptyList())
    val testWords: StateFlow<List<Word>> = _testWords.asStateFlow()
    private val _testCurrentIndex = MutableStateFlow(0)
    val testCurrentIndex: StateFlow<Int> = _testCurrentIndex.asStateFlow()
    private val _testCorrect = MutableStateFlow(0)
    val testCorrect: StateFlow<Int> = _testCorrect.asStateFlow()
    private val _testWrong = MutableStateFlow(0)
    val testWrong: StateFlow<Int> = _testWrong.asStateFlow()
    private val _testTotalCount = MutableStateFlow(0)
    val testTotalCount: StateFlow<Int> = _testTotalCount.asStateFlow()
    // 保存所有测试单词的定义，用于生成错误选项
    private val _testAllDefinitions = MutableStateFlow<List<String>>(emptyList())
    val testAllDefinitions: StateFlow<List<String>> = _testAllDefinitions.asStateFlow()

    // 当前学习位置
    private var currentStudyWordId = 0

    init {
        val dao = AppDatabase.getDatabase(application).wordDao()
        repository = WordRepository(dao)

        // 检查是否是今天第一次学习，如果是则重置每日进度
        if (PreferencesManager.isFirstStudyToday(application)) {
            PreferencesManager.clearProgress(application)
            // 保留历史记录和当前位置
        }
        // 加载保存的进度
        val (correct, wrong, total) = PreferencesManager.getProgress(application)
        _studyProgress.value = StudyProgress(correctCount = correct, wrongCount = wrong, totalCount = total)
        // 更新最后学习日期
        PreferencesManager.setLastStudyDate(application, PreferencesManager.getTodayDate())
        viewModelScope.launch {
            try {
                // 先填充数据库，确保数据准备好
                AppDatabase.prepopulate(application)
                // 再加载统计和单词（确保顺序）
                loadStats()
                loadWords()
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    fun loadWords(page: Int = 1, pageSize: Int = 20, lessonId: Int? = null) {
        viewModelScope.launch {
            try {
                val wordList = if (lessonId != null) {
                    repository.getWordsByLesson(lessonId).first()
                } else {
                    repository.getWordsByPage(page, pageSize)
                }
                _words.value = wordList
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    fun searchWords(keyword: String) {
        viewModelScope.launch {
            repository.searchWords(keyword).collect { list ->
                _words.value = list
            }
        }
    }
    fun startStudy(count: Int = 20) {
        viewModelScope.launch {
            try {
                val dailyTarget = PreferencesManager.getDailyTarget(getApplication())
                val savedWordId = PreferencesManager.getCurrentStudyWordId(getApplication())

                // 获取下一个未学的单词（不依赖 allLearnedIds）
                val newWords = if (savedWordId > 0) {
                    val savedWord = repository.getWordById(savedWordId)
                    if (savedWord != null) {
                        // 只有已学才查下一个，否则从当前单词继续
                        if (savedWord.isLearned) {
                            repository.getNextUnlearnedWords(savedWord.lessonId, savedWord.lessonOrder, count)
                        } else {
                            // 没学过的，从当前单词开始（单个单词）
                            listOf(savedWord)
                        }
                    } else {
                        repository.getNewWords(count)
                    }
                } else {
                    repository.getNewWords(count)
                }

                if (newWords.isNotEmpty()) {
                    setupNewStudySession(newWords)
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    /** 继续学习的内部实现，返回是否成功加载新单词 */
    private suspend fun continueStudyInternal(): Boolean {
        return try {
            val dailyTarget = PreferencesManager.getDailyTarget(getApplication())
            val savedWordId = PreferencesManager.getCurrentStudyWordId(getApplication())

            // 获取下一个未学的单词
            val moreWords = if (savedWordId > 0) {
                val savedWord = repository.getWordById(savedWordId)
                if (savedWord != null) {
                    // 只有已学才查下一个，否则从当前单词继续
                    if (savedWord.isLearned) {
                        repository.getNextUnlearnedWords(savedWord.lessonId, savedWord.lessonOrder, dailyTarget)
                    } else {
                        listOf(savedWord)
                    }
                } else {
                    repository.getNewWords(dailyTarget)
                }
            } else {
                repository.getNewWords(dailyTarget)
            }

            return if (moreWords.isNotEmpty()) {
                setupNewStudySession(moreWords)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            _error.value = e.message
            false
        }
    }

    /** 设置新的学习会话 */
    private suspend fun setupNewStudySession(words: List<Word>): Boolean {
        if (words.isEmpty()) return false
        currentStudyWordId = words.first().id
        _currentWord.value = words.first()
        _words.value = words
        // 不在这里添加单词！只有用户点击"认识/不认识"后才添加到 allLearnedIds
        PreferencesManager.saveCurrentStudyWordId(getApplication(), currentStudyWordId)
        return true
    }

    /** 继续学习（供UI调用） */
    fun continueStudy() {
        viewModelScope.launch {
            continueStudyInternal()
        }
    }
    fun startReview(count: Int = 50) {
        viewModelScope.launch {
            try {
                val reviewWords = repository.getReviewWordsList()
                if (reviewWords.isNotEmpty()) {
                    _currentWord.value = reviewWords.first()
                    _words.value = reviewWords
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    fun loadReviewWords() {
        viewModelScope.launch {
            try {
                val reviewWords = repository.getReviewWordsList()
                _words.value = reviewWords
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /** 加载今日复习单词：从数据库中查询所有学过的单词 */
    fun loadTodayReviewWords() {
        viewModelScope.launch {
            try {
                // 强制清空再查询，确保刷新
                _words.value = emptyList()
                // 直接从数据库查询所有学过的单词
                val learnedWords = repository.getLearnedWordsList()
                _words.value = learnedWords
                // Debug: check mastery values
                val m0 = learnedWords.count { it.mastery == 0 }
                val m1 = learnedWords.count { it.mastery >= 1 }
                _error.value = "Debug: $m0 (m=0), $m1 (m>=1)"
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    fun setCurrentWord(word: Word) {
        _currentWord.value = word
    }
    fun removeFromReview(wordId: Int) {
        viewModelScope.launch {
            // 直接将 mastery 设置为5，表示完全掌握
            repository.markAsLearned(wordId, 5)
            // 从今日学习列表中移除
            PreferencesManager.removeTodayLearnedId(getApplication(), wordId)
            // 从列表中移除
            val list = _words.value.filter { it.id != wordId }
            _words.value = list
            // 设置下一个
            _currentWord.value = list.firstOrNull()
        }
    }
    fun answerCorrect() {
        viewModelScope.launch {
            try {
                val word = _currentWord.value ?: return@launch
                val newMastery = min(word.mastery + 1, 5)
                repository.markAsLearned(word.id, newMastery)
                showNextWord()
                updateProgress(correct = true)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
        // 在ViewModel级别调用suspend函数
        viewModelScope.launch {
            loadStats()
        }
    }

    fun answerWrong() {
        viewModelScope.launch {
            try {
                val word = _currentWord.value ?: return@launch
                val newMastery = max(word.mastery - 1, 0)
                repository.markAsLearned(word.id, newMastery)
                showNextWord()
                updateProgress(correct = false)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
        // 在ViewModel级别调用suspend函数
        viewModelScope.launch {
            loadStats()
        }
    }
    private fun showNextWord() {
        val list = _words.value
        val current = _currentWord.value
        val index = list.indexOf(current)
        val dailyTarget = PreferencesManager.getDailyTarget(getApplication())

        if (index < list.size - 1) {
            // 检查是否已达到目标
            if (_studyProgress.value.totalCount >= dailyTarget) {
                // 已达到目标，不再继续
                _currentWord.value = null
                return
            }
            currentStudyWordId = list[index + 1].id
            PreferencesManager.saveCurrentStudyWordId(getApplication(), currentStudyWordId)
            // 不在这里添加！只有点击认识/不认识后才添加
            _currentWord.value = list[index + 1]
        } else {
            // 当前单词列表已学完，检查是否需要继续加载
            if (_studyProgress.value.totalCount >= dailyTarget) {
                // 已达到目标
                _currentWord.value = null
            } else {
                // 未达到目标，自动继续加载
                // 先清空当前单词，避免界面卡死显示旧单词
                _currentWord.value = null
                viewModelScope.launch {
                    val loaded = continueStudyInternal()
                    if (!loaded) {
                        // 没有加载到新单词，说明学完了
                        _currentWord.value = null
                    }
                }
            }
        }
    }
    private fun updateProgress(correct: Boolean) {
        val progress = _studyProgress.value
        val newProgress = progress.copy(
            correctCount = progress.correctCount + if (correct) 1 else 0,
            wrongCount = progress.wrongCount + if (!correct) 1 else 0,
            totalCount = progress.totalCount + 1
        )
        _studyProgress.value = newProgress
        // 保存进度到本地
        getApplication<Application>().let {
            PreferencesManager.setProgress(it, newProgress.correctCount, newProgress.wrongCount, newProgress.totalCount)
        }
    }
    private suspend fun loadStats() {
        _stats.value = StudyStats(
            total = repository.getWordCount(),
            learned = repository.getLearnedCount(),
            favorites = repository.getFavoriteCount()
        )
    }

    /** 公开的加载统计方法（供UI调用） */
    fun refreshStats() {
        viewModelScope.launch {
            loadStats()
        }
    }
    fun loadFavorites() {
        viewModelScope.launch {
            repository.getFavorites().collect { list ->
                _favorites.value = list
            }
        }
    }
    fun toggleFavorite(id: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(id)
            // 更新当前单词的收藏状态
            _currentWord.value?.let {
                if (it.id == id) {
                    _currentWord.value = it.copy(isFavorite = !it.isFavorite)
                }
            }
            // 同时更新列表中的收藏状态
            _words.value = _words.value.map { word ->
                if (word.id == id) word.copy(isFavorite = !word.isFavorite) else word
            }
            // 刷新收藏列表
            loadFavorites()
            loadStats()
        }
    }

    /** 开始测试：从今天新学的单词中加载 */
    fun startTest() {
        viewModelScope.launch {
            try {
                // 从数据库查询已学的单词（isLearned=1）
                val learnedWords = repository.getLearnedWordsList()

                if (learnedWords.isEmpty()) {
                    _error.value = "今天还没有学习新单词"
                    return@launch
                }

                _testWords.value = learnedWords.shuffled()
                _testCurrentIndex.value = 0
                // 加载已保存的测试结果
                _testCorrect.value = PreferencesManager.getTestCorrect(getApplication())
                _testWrong.value = PreferencesManager.getTestWrong(getApplication())
                _testTotalCount.value = learnedWords.size
                // 保存所有定义用于生成错误选项
                _testAllDefinitions.value = learnedWords.mapNotNull {
                    it.definition.split("|").firstOrNull()
                }.distinct()
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /** 获取当前测试单词 */
    fun getCurrentTestWord(): Word? {
        val index = _testCurrentIndex.value
        return if (index < _testWords.value.size) _testWords.value[index] else null
    }

    /** 回答正确 */
    fun answerTestCorrect() {
        _testCorrect.value = _testCorrect.value + 1
        // 保存测试结果
        PreferencesManager.setTestResult(getApplication(), _testCorrect.value, _testWrong.value)
    }

    /** 回答错误 */
    fun answerTestWrong() {
        _testWrong.value = _testWrong.value + 1
        // 保存测试结果
        PreferencesManager.setTestResult(getApplication(), _testCorrect.value, _testWrong.value)
    }

    /** 移除当前测试单词（测试完后从列表中删除） */
    fun removeCurrentTestWord() {
        val list = _testWords.value.toMutableList()
        if (_testCurrentIndex.value < list.size) {
            list.removeAt(_testCurrentIndex.value)
            _testWords.value = list
        }
    }

    /** 下一题 */
    fun nextTestQuestion() {
        _testCurrentIndex.value = _testCurrentIndex.value + 1
    }

    /** 是否还有下一题 */
    fun hasMoreTestQuestions(): Boolean {
        return _testWords.value.isNotEmpty()
    }

    /** 获取测试正确数 */
    fun getTestCorrectCount(): Int = _testCorrect.value

    /** 获取测试错误数 */
    fun getTestWrongCount(): Int = _testWrong.value

    /** 获取测试单词列表 */
    fun getTestWordList(): List<Word> = _testWords.value

    fun resetProgress() {
        _studyProgress.value = StudyProgress()
        _currentWord.value = null
        currentStudyWordId = 0
        PreferencesManager.saveCurrentStudyWordId(getApplication(), 0)
        // 清除保存的进度
        getApplication<Application>().let {
            PreferencesManager.clearProgress(it)
        }
    }
}
data class StudyProgress(
    val totalCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
) {
    val accuracy: Float
        get() = if (totalCount > 0) correctCount.toFloat() / totalCount else 0f
}
data class StudyStats(
    val total: Int = 0,
    val learned: Int = 0,
    val favorites: Int = 0
)
