package com.englishwords.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englishwords.data.entity.Word
import com.englishwords.viewmodel.WordViewModel

/** 收藏夹页面 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onNavigateBack: () -> Unit,
    onWordClick: (Word) -> Unit = {},
    viewModel: WordViewModel = viewModel()
) {
    val words by viewModel.favorites.collectAsState()

    var showDetailMode by remember { mutableStateOf(false) }
    var currentWord by remember { mutableStateOf<Word?>(null) }
    var showAnswer by remember { mutableStateOf(false) }

    // 加载收藏
    LaunchedEffect(Unit) {
        viewModel.loadFavorites()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (showDetailMode) "单词详情" else "我的收藏 (${words.size}词)")
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (showDetailMode) {
                            showDetailMode = false
                            currentWord = null
                            showAnswer = false
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (words.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.FavoriteBorder,
                    null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("收藏夹为空", fontSize = 18.sp)
                Text("点击单词列表中的星星收藏单词", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (showDetailMode && currentWord != null) {
            // 单词详情模式
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                            Text("L${currentWord!!.lessonId}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            IconButton(onClick = { viewModel.toggleFavorite(currentWord!!.id) }) {
                                Icon(
                                    if (currentWord!!.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    null,
                                    tint = if (currentWord!!.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(currentWord!!.word, fontSize = 32.sp, fontWeight = FontWeight.Bold)

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(currentWord!!.pos, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

                        if (currentWord!!.phonetic.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(currentWord!!.phonetic, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (showAnswer) {
                            Text(currentWord!!.definition, fontSize = 18.sp, textAlign = TextAlign.Center)

                            // 显示助记等信息
                            if (currentWord!!.mnemonic.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("助记: " + currentWord!!.mnemonic, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (currentWord!!.collocation.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("搭配: " + currentWord!!.collocation, fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                            }
                            if (currentWord!!.etymology.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("词源: " + currentWord!!.etymology, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            if (currentWord!!.derivation.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("派生: " + currentWord!!.derivation, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            TextButton(onClick = { showAnswer = true }) {
                                Text("点击显示释义")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 显示释义按钮
                if (showAnswer) {
                    Button(
                        onClick = {
                            // 取消收藏
                            viewModel.toggleFavorite(currentWord!!.id)
                            // 返回列表
                            showDetailMode = false
                            currentWord = null
                            showAnswer = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("取消收藏")
                    }
                }
            }
        } else {
            // 列表模式
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(words) { word ->
                    ListItem(
                        headlineContent = { Text(word.word, fontWeight = FontWeight.Medium) },
                        supportingContent = { Text("${word.pos} · ${word.definition.take(30)}...") },
                        leadingContent = { Text("L${word.lessonId}", fontSize = 12.sp) },
                        trailingContent = { Icon(Icons.Default.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.clickable {
                            currentWord = word
                            showDetailMode = true
                            onWordClick(word)
                        }
                    )
                }
            }
        }
    }
}