# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

英语单词学习 Android APP，基于 160课课堂笔记（约12,396个单词）。纯离线版本，Kotlin + Jetpack Compose + Room 数据库。

## 开发命令

```bash
cd E:/java/EnglishWords
gradlew assembleDebug    # 编译 Debug APK
gradlew clean          # 清理构建
```

## 技术栈

| 组件 | 版本 |
|------|------|
| AGP | 8.2.2 |
| Kotlin | 1.9.22 |
| Compose BOM | 2024.02.00 |
| Room | 2.6.1 |
| Navigation | 2.7.7 |

## 项目结构

```
E:/java/EnglishWords/
├── app/src/main/
│   ├── java/com/englishwords/
│   │   ├── data/
│   │   │   ├── entity/Word.kt        # 单词实体
│   │   │   ├── dao/WordDao.kt       # 数据库操作
│   │   │   └── database/AppDatabase.kt # 数据库实例
│   │   ├── repository/WordRepository.kt # 数据仓库
│   │   ├── viewmodel/WordViewModel.kt   # ViewModel
│   │   ├── ui/
│   │   │   ├── AppNavigation.kt      # 导航
│   │   │   ├── screens/            # 页面
│   │   │   │   ├── HomeScreen.kt
│   │   │   │   ├── StudyScreen.kt
│   │   │   │   ├── WordListScreen.kt
│   │   │   │   ├── ReviewScreen.kt
│   │   │   │   ├── FavoritesScreen.kt
│   │   │   │   └── SettingsScreen.kt
│   │   │   └── theme/              # 主题
│   │   └── util/
│   │       ├── PreferencesManager.kt  # SharedPreferences 管理
│   │       └── MotivationalQuotes.kt # 激励语句
│   └── res/raw/words.utf8             # 单词数据 (160课)
```

## 单词数据结构

```kotlin
data class Word(
    @PrimaryKey val id: Int,           // lessonId * 1000 + lessonOrder
    val lessonId: Int,                // 课程序号 (1-160)
    val lessonOrder: Int,              // 课内序号
    val word: String,
    val phonetic: String,              // 音标
    val pos: String,                  // 词性
    val definition: String,             // 释义
    val rank: Int,                    // 页码/难度
    val mnemonic: String,              // 助记
    val collocation: String,           // 搭配
    val etymology: String,             // 词源
    val derivation: String,            // 派生
    val mastery: Int = 0,             // 掌握度 0-5
    val isLearned: Boolean = false,
    val isFavorite: Boolean = false,
    val reviewCount: Int = 0,
    val wrongCount: Int = 0
)
```

## 核心业务逻辑

### 学习流程 - 每日连续

**第一天**:
- 学 N 个单词 (N = dailyTarget)
- 保存到 `today_learned_ids` + `all_learned_ids` (历史)
- 保存 `currentStudyWordId` = 最后一个单词ID

**第二天**:
- `clearProgress()` 清空 `today_learned_ids`，重置 `totalCount`
- 保留 `all_learned_ids` 和 `currentStudyWordId`
- `startStudy()` 使用历史记录跳过已学单词，从保存位置继续

### 背单词 (StudyScreen)
- 显示单词 → 点击"显示释义" → 答对+1 / 答错-1 (mastery 0-5)
- 达到每日目标后自动继续加载新单词
- 使用 `currentStudyWordId` 记住上次位置

### 复习巩固 (ReviewScreen)
- 复习范围: `all_learned_ids + today_learned_ids` (所有学过的)
- **记得**: mastery >= 5 → 从列表删除; 否则 mastery + 1
- **不记得**: mastery - 1
- 收藏按钮: toggleFavorite

### 单词测试 (TestScreen)
- 四选一模式
- 从所有学过的单词中随机抽取

## 数据文件
- `app/src/main/res/raw/words.utf8` - 原始数据 (12,396条)
- `app/src/main/res/raw/words.json` - Room预填充用 JSON

## 待完善功能
1. 艾宾浩斯遗忘曲线复习算法
2. 后端 API (Flask + MySQL)
3. AI 发音/对话
4. 成就系统
5. 学习统计图表

## 关键代码模式

### 加载新单词 (跳过已学)
```kotlin
val allLearnedIds = PreferencesManager.getAllLearnedIds(getApplication())
val newWords = repository.getNewWordsExclude(count * 2, allLearnedIds)
```

### 保存学习进度
```kotlin
PreferencesManager.addTodayLearnedId(context, wordId)  // 同时保存到今日和历史
currentStudyWordId = word.id
PreferencesManager.saveCurrentStudyWordId(context, currentStudyWordId)
```

### 复习/测试使用历史+今日
```kotlin
val allIds = PreferencesManager.getAllLearnedIds(context).toMutableSet()
val todayIds = PreferencesManager.getTodayLearnedIds(context)
allIds.addAll(todayIds)
val words = repository.getWordsByIds(allIds.toList())
```