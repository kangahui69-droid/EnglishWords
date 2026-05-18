package com.englishwords.util

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * TTS 发音助手（支持系统TTS + 在线TTS + 错误处理）
 */
object TtsHelper {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var useOnline = false
    private var mediaPlayer: MediaPlayer? = null
    private var context: Context? = null
    private var initCallback: ((Boolean) -> Unit)? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 初始化 TTS 引擎
     * @return true 表示系统TTS可用
     */
    fun init(ctx: Context, speechRate: Float = 0.9f, useOnlineTTS: Boolean = false, onInit: (Boolean) -> Unit = {}) {
        useOnline = useOnlineTTS
        context = ctx
        initCallback = onInit

        if (isInitialized) {
            onInit(true)
            return
        }

        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                isInitialized = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED

                if (isInitialized) {
                    tts?.setSpeechRate(speechRate)
                    tts?.setPitch(1.0f)
                    onInit(true)
                } else {
                    // 系统没有英语TTS，提示安装
                    onInit(false)
                }
            } else {
                onInit(false)
            }
        }
    }

    /**
     * 检查TTS是否可用
     */
    fun isAvailable(): Boolean = isInitialized

    /**
     * 打开讯飞语记下载页面
     */
    fun openTTSDownloadPage(ctx: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                // 讯飞语记应用商店链接
                data = Uri.parse("market:////details?id=com.iflytek.recording")
            }
            ctx.startActivity(intent)
        } catch (e: Exception) {
            // 如果没有应用商店，尝试浏览器
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://www.apkpure.com/iflytek-recording/com.iflytek.recording")
                }
                ctx.startActivity(intent)
            } catch (e2: Exception) {}
        }
    }

    /**
     * 释放 TTS 引擎
     */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        releaseMediaPlayer()
    }

    /**
     * 释放 MediaPlayer
     */
    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {}
        mediaPlayer = null
    }

    /**
     * 检查是否正在发音
     */
    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true || mediaPlayer?.isPlaying == true
    }

    /**
     * 停止发音
     */
    fun stop() {
        if (isSpeaking()) {
            tts?.stop()
            releaseMediaPlayer()
        }
    }

    /**
     * 朗读单词 - 自动初始化后再发音
     */
    fun speakWord(word: String, phonetic: String = "", ctx: Context? = null) {
        val appContext = ctx ?: context

        // 如果未初始化，先初始化
        if (!isInitialized && appContext != null) {
            init(appContext, 0.9f, useOnlineTTS = false) { initSuccess ->
                if (initSuccess) {
                    speakWithSystemTTS(word, phonetic)
                }
            }
            return
        }

        if (useOnline && appContext != null) {
            tryOnlineTTS(word) {
                if (isInitialized) {
                    speakWithSystemTTS(word, phonetic)
                }
            }
        } else if (isInitialized) {
            speakWithSystemTTS(word, phonetic)
        }
    }

    /**
     * 系统TTS朗读
     */
    private fun speakWithSystemTTS(word: String, phonetic: String = "") {
        if (!isInitialized) return
        stop()
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word")
        if (phonetic.isNotEmpty()) {
            tts?.speak(phonetic, TextToSpeech.QUEUE_ADD, null, "phonetic")
        }
    }

    /**
     * 尝试在线TTS
     */
    private fun tryOnlineTTS(text: String, onError: () -> Unit) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = fetchTTSAudio(text)
                if (result != null) {
                    playAudioData(result)
                } else {
                    onError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onError()
            }
        }
    }

    /**
     * 获取TTS音频数据
     */
    private fun fetchTTSAudio(text: String): ByteArray? {
        return try {
            val encoded = java.net.URLEncoder.encode(text, "UTF-8")
            // 尝试直接的音频链接
            val url = "https://translate.google.com/translate_tts?ie=UTF-8&q=$encoded&tl=en"

            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/88.0.4324.180 Mobile Safari/537.36")
                .addHeader("Referer", "https://translate.google.com/")
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body
            val contentType = body?.contentType()?.toString()

            // 检查是否是音频
            if (contentType?.contains("audio") == true || contentType?.contains("mp3") == true) {
                body?.bytes()
            } else {
                // 不是音频，返回null
                android.util.Log.d("TtsHelper", "不是音频: $contentType")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("TtsHelper", "获取音频失败: ${e.message}")
            null
        }
    }

    /**
     * 播放音频数据
     */
    private fun playAudioData(data: ByteArray) {
        releaseMediaPlayer()
        try {
            val tempFile = File.createTempFile("tts", ".mp3", context?.cacheDir)
            FileOutputStream(tempFile).use { it.write(data) }

            mediaPlayer = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    releaseMediaPlayer()
                    tempFile.delete()
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    tempFile.delete()
                    true
                }
            }
            mediaPlayer?.prepare()
            mediaPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
            releaseMediaPlayer()
        }
    }

    /**
     * 简单朗读单词
     */
    fun speakSimple(word: String) {
        if (isInitialized) {
            speakWithSystemTTS(word)
        } else if (useOnline && context != null) {
            tryOnlineTTS(word) {}
        }
    }
}