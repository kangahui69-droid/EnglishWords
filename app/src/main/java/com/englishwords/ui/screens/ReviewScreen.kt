package com.englishwords.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englishwords.data.entity.Word
import com.englishwords.viewmodel.WordViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    onNavigateBack: () -> Unit,
    viewModel: WordViewModel = viewModel()
) {
    val words by viewModel.words.collectAsState()
    val currentWord by viewModel.currentWord.collectAsState()

    var showReviewMode by remember { mutableStateOf(false) }
    var showAnswer by remember { mutableStateOf(false) }

    // 加载复习单词列表（每次进入都重新加载）
    LaunchedEffect(Unit) {
        viewModel.loadTodayReviewWords()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (showReviewMode) "复习单词" else "复习巩固 (" + words.size + "词)")
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (showReviewMode) {
                            showReviewMode = false
                            showAnswer = false
                            viewModel.loadTodayReviewWords()
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadTodayReviewWords() }) {
                        Icon(Icons.Default.Refresh, "刷新")
                    }
                }
            )
        }
    ) { padding ->
        if (showReviewMode && currentWord != null) {
            // 复习卡片模式
            ReviewCardMode(
                word = currentWord!!,
                showAnswer = showAnswer,
                onShowAnswer = { showAnswer = true },
                onFavoriteClick = { viewModel.toggleFavorite(currentWord!!.id) },
                onRemember = {
                    // 记得：只有 mastery = 5 才从列表删除
                    if (currentWord!!.mastery >= 5) {
                        viewModel.removeFromReview(currentWord!!.id)
                    } else {
                        viewModel.answerCorrect()
                    }
                    showAnswer = false
                    // 检查是否还有下一个
                    val wordList = viewModel.words.value
                    if (wordList.isEmpty() || viewModel.currentWord.value == null) {
                        showReviewMode = false
                        viewModel.loadTodayReviewWords()
                    }
                },
                onForget = {
                    viewModel.answerWrong()
                    showAnswer = false
                },
                isFavorite = currentWord!!.isFavorite
            )
        } else {
            // 复习单词列表模式
            if (words.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("太棒了！已掌握所有单词！", fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(onClick = onNavigateBack) {
                        Text("返回")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    items(words) { word ->
                        ReviewListItem(
                            word = word,
                            onClick = {
                                viewModel.setCurrentWord(word)
                                showReviewMode = true
                                showAnswer = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewListItem(word: Word, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "L" + word.lessonId + "." + word.lessonOrder,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.width(48.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(word.word, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text(
                    word.pos + " · " + word.definition.take(30) + "...",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                "M" + word.mastery,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ReviewCardMode(
    word: Word,
    showAnswer: Boolean,
    onShowAnswer: () -> Unit,
    onFavoriteClick: () -> Unit,
    onRemember: () -> Unit,
    onForget: () -> Unit,
    isFavorite: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 卡片
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("L" + word.lessonId, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            null,
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(word.word, fontSize = 32.sp, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(8.dp))

                Text(word.pos, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

                if (word.phonetic.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(word.phonetic, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (showAnswer) {
                    Text(word.definition, fontSize = 18.sp, textAlign = TextAlign.Center)

                    // 显示助记等信息
                    if (word.mnemonic.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("助记: " + word.mnemonic, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    if (word.collocation.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("搭配: " + word.collocation, fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                } else {
                    TextButton(onClick = onShowAnswer) {
                        Text("点击显示释义")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 按钮
        if (showAnswer) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = onForget,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("忘记了")
                }
                Button(onClick = onRemember) {
                    Text("记得")
                }
            }
        } else {
            Button(onClick = onShowAnswer, modifier = Modifier.fillMaxWidth()) {
                Text("显示释义")
            }
        }
    }
}