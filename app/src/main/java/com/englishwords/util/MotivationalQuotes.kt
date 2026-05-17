package com.englishwords.util

import kotlin.random.Random

/**
 * 激励语句
 */
object MotivationalQuotes {

    // 答对时的激励
    private val correctQuotes = listOf(
        "太棒了！继续保持！",
        "回答正确！你的努力在积累！",
        "完美！下一个单词等着你！",
        "答对了！成就感+1！",
        "词汇量又在增长！",
        "每天进步一点点！",
        "你真的很用心！",
        "记忆宫殿又添新成员！",
        "坚持就是胜利！",
        "为优秀的自己鼓掌！",
        "学习让你更强大！",
        "每个单词都是进步！",
        "解锁新词汇！",
        "知识就是力量！",
        "你在变得更好！"
    )

    // 错误时的鼓励
    private val wrongQuotes = listOf(
        "没关系，错了也能加深印象！",
        "这个单词值得再记一遍！",
        "错误是成功的垫脚石！",
        "下一次你一定记得！",
        "记单词就是不断重复的过程！",
        "再试一次，你可以的！",
        "这个单词在等你攻克它！",
        "错误让我们记得更牢！",
        "别放弃，继续加油！",
        "每一次尝试都是进步！"
    )

    // 阶段完成激励
    private val stageCompleteQuotes = listOf(
        "恭喜完成本轮学习！",
        "今天的你比昨天更优秀！",
        "学习目标达成！给自己点赞！",
        "又完成了一轮！太历害了！",
        "坚持学习的样子真美！",
        "今日任务全部完成！",
        "你已经在进步的路上了！",
        "词汇量涨涨涨！",
        "为自己庆祝一下！",
        "明天也继续加油！"
    )

    // 连胜激励
    private val streakQuotes = listOf(
        "连续学习{count}天！你太棒了！",
        "{count}天坚持，你的意志力惊人！",
        "连续{count}天，习惯已成！",
        "连续学习的你最美！",
        "连续{count}天，超越大多数人了！"
    )

    /**
     * 获取随机答对激励
     */
    fun getCorrectQuote(): String = correctQuotes.random()

    /**
     * 获取随机错误鼓励
     */
    fun getWrongQuote(): String = wrongQuotes.random()

    /**
     * 获取阶段完成激励
     */
    fun getStageCompleteQuote(): String = stageCompleteQuotes.random()

    /**
     * 获取连胜激励
     */
    fun getStreakQuote(streakDays: Int): String {
        val quote = streakQuotes.random()
        return quote.replace("{count}", streakDays.toString())
    }
}