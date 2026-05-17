package com.englishwords.data.entity
import androidx.room.Entity
import androidx.room.PrimaryKey
/**
 * 单词实体类
 */
@Entity(tableName = "words")
data class Word(
    @PrimaryKey
    val id: Int,              // lessonId*1000 + lessonOrder
    val lessonId: Int,         // 课程序号 (1-160)
    val lessonOrder: Int,      // 课内序号
    val word: String,
    val phonetic: String,      // 音标
    val pos: String,          // 词性: a/vi/ni/ci/du/pi/pti
    val definition: String, // 释义
    val rank: Int,            // 页码/难度值
    val mnemonic: String,      // 助记
    val collocation: String,    // 搭配
    val etymology: String,    // 词源
    val derivation: String,    // 派生
    val mastery: Int = 0,         // 掌握度 0-5
    val isLearned: Boolean = false,   // 是否已学习
    val isFavorite: Boolean = false, // 是否收藏
    val reviewCount: Int = 0,      // 复习次数
    val wrongCount: Int = 0       // 错误次数
)
