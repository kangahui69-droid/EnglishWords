package com.englishwords.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englishwords.data.entity.Word
import com.englishwords.util.MotivationalQuotes
import com.englishwords.util.PreferencesManager
import com.englishwords.util.TtsHelper
import com.englishwords.viewmodel.WordViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    onNavigateBack: () -> Unit,
    viewModel: WordViewModel = viewModel()
) {
    val context = LocalContext.current
    val currentWord by viewModel.currentWord.collectAsState()
    val progress by viewModel.studyProgress.collectAsState()
    var showDefinition by remember { mutableStateOf(false) }
    var showMotivational by remember { mutableStateOf(false) }
    var motivationalText by remember { mutableStateOf("") }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var dailyTarget by remember { mutableIntStateOf(PreferencesManager.getDailyTarget(context)) }
    var hasMoreWords by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(PreferencesManager.getSoundEnabled(context)) }
    var autoPronounce by remember { mutableStateOf(PreferencesManager.getAutoPronounce(context)) }

    // 初始化 TTS
    LaunchedEffect(Unit) {
        if (soundEnabled) {
            val rate = if (soundEnabled) PreferencesManager.getSpeechRate(context) else 0.9f
            // 初始化TTS，使用系统TTS（讯飞语记设置为默认后会自动使用）
            TtsHelper.init(context, rate, useOnlineTTS = false) { available ->
                if (!available) {
                    // 系统没有TTS，跳转下载讯飞语记
                    TtsHelper.openTTSDownloadPage(context)
                }
            }
        }
    }

    // 页面退出时释放 TTS
    DisposableEffect(Unit) {
        onDispose {
            TtsHelper.shutdown()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.startStudy(dailyTarget)
        // 每次进入背单词，清空之前记录的今日单词（如果是新的一天）
        if (PreferencesManager.isFirstStudyToday(context)) {
            PreferencesManager.clearTestResult(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("背单词 (每日" + dailyTarget + "词)") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                progress = { progress.totalCount.toFloat() / dailyTarget },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            Text(text = progress.totalCount.toString() + "/" + dailyTarget, fontSize = 14.sp)

            if (currentWord != null) {
                WordCard(
                    word = currentWord!!,
                    showDefinition = showDefinition,
                    onShowDefinition = {
                        showDefinition = true
                        // 自动发音
                        if (soundEnabled && autoPronounce) {
                            TtsHelper.speakWord(currentWord!!.word, currentWord!!.phonetic, context)
                        }
                    },
                    onFavoriteClick = { viewModel.toggleFavorite(currentWord!!.id) },
                    onSpeak = { if (soundEnabled) TtsHelper.speakWord(currentWord!!.word, currentWord!!.phonetic, context) }
                )
                Spacer(modifier = Modifier.weight(1f))

                AnimatedVisibility(visible = showMotivational, enter = fadeIn() + slideInVertically()) {
                    Card(
                        modifier = Modifier.padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Text(text = motivationalText, modifier = Modifier.padding(16.dp), fontSize = 16.sp, textAlign = TextAlign.Center)
                    }
                }

                if (showDefinition) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = {
                                showMotivational = true
                                motivationalText = MotivationalQuotes.getWrongQuote()
                                viewModel.answerWrong()
                                showDefinition = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("不认识") }
                        Button(
                            onClick = {
                                showMotivational = true
                                motivationalText = MotivationalQuotes.getCorrectQuote()
                                viewModel.answerCorrect()
                                showDefinition = false
                            }
                        ) { Text("认识") }
                    }
                } else {
                    Button(
                        onClick = {
                            showDefinition = true
                            // 自动发音
                            if (soundEnabled && autoPronounce) {
                                TtsHelper.speakWord(currentWord!!.word, currentWord!!.phonetic, context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) { Text("显示释义") }
                }
            } else {
                // 判断是否已完成目标
                val isTargetReached = progress.totalCount >= dailyTarget
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        if (isTargetReached) "今日目标已完成！" else "本轮学习完成！",
                        fontSize = 24.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("正确: " + progress.correctCount + " | 错误: " + progress.wrongCount, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(24.dp))

                    if (isTargetReached) {
                        // 已完成目标，显示继续学习按钮
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(onClick = onNavigateBack) { Text("返回首页") }
                            Button(
                                onClick = {
                                    viewModel.continueStudy()
                                    showDefinition = false
                                }
                            ) { Text("继续学习") }
                        }
                    } else {
                        Button(onClick = onNavigateBack) { Text("返回首页") }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordCard(
    word: Word,
    showDefinition: Boolean,
    onShowDefinition: () -> Unit,
    onFavoriteClick: () -> Unit,
    onSpeak: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 收藏按钮和课程序号
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("L" + word.lessonId, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                Row {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            Icons.Default.VolumeUp,
                            contentDescription = "发音",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            if (word.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "收藏",
                            tint = if (word.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(word.word, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(word.pos, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            if (word.phonetic.isNotEmpty()) {
                Text(word.phonetic, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
            if (showDefinition) {
                Text(word.definition, fontSize = 18.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(12.dp))
                // rank
                if (word.rank > 0) {
                    Text("Rank: " + word.rank, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                // mnemonic
                if (word.mnemonic.isNotEmpty()) {
                    Text("助记: " + word.mnemonic, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                // collocation
                if (word.collocation.isNotEmpty()) {
                    Text("搭配: " + word.collocation, fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                // etymology
                if (word.etymology.isNotEmpty()) {
                    Text("词源: " + word.etymology, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                // derivation
                if (word.derivation.isNotEmpty()) {
                    Text("派生: " + word.derivation, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                TextButton(onClick = onShowDefinition) { Text("点击显示释义") }
            }
        }
    }
}