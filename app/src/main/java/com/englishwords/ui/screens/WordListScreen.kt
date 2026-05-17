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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englishwords.data.entity.Word
import com.englishwords.viewmodel.WordViewModel
/** 单词列表页面 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordListScreen(
    onNavigateBack: () -> Unit,
    onWordClick: (Word) -> Unit,
    viewModel: WordViewModel = viewModel()
) {
    val words by viewModel.words.collectAsState()
    var searchText by remember { mutableStateOf("") }
    var selectedLessonId by remember { mutableStateOf<Int?>(null) }
    var selectedWord by remember { mutableStateOf<Word?>(null) }  // 添加：选中的单词用于显示详情
    val lessonTabs = listOf("全部") + (1..160).map { it.toString() }
    LaunchedEffect(Unit) { viewModel.loadWords(1, 100) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("单词列表") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "返回") }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadWords(1, 100, selectedLessonId) }) {
                        Icon(Icons.Default.Refresh, "刷新")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    if (it.isNotEmpty()) { viewModel.searchWords(it) }
                    else { viewModel.loadWords(1, 100) }
                },
                placeholder = { Text("搜索单词...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true
            )
            ScrollableTabRow(
                selectedTabIndex = if (selectedLessonId == null) 0 else selectedLessonId!!,
                modifier = Modifier.fillMaxWidth()
            ) {
                lessonTabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedLessonId == index || (index == 0 && selectedLessonId == null),
                        onClick = {
                            selectedLessonId = if (index == 0) null else index
                            viewModel.loadWords(1, 100, selectedLessonId)
                        },
                        text = { Text(if (index == 0) "全部" else "L$index") }
                    )
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(words) { word ->
                    WordListItem(
                        word = word,
                        onClick = { selectedWord = word },  // 点击显示详情
                        onFavoriteClick = { viewModel.toggleFavorite(word.id) }
                    )
                }
            }

            // 单词详情对话框
            if (selectedWord != null) {
                WordDetailDialog(
                    word = selectedWord!!,
                    onDismiss = { selectedWord = null }
                )
            }
        }
    }
}

// 添加：单词详情对话框
@Composable
private fun WordDetailDialog(word: Word, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    Text("L${word.lessonId}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("M${word.mastery}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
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

                Text(word.definition, fontSize = 18.sp, textAlign = TextAlign.Center)

                if (word.mnemonic.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("助记: ${word.mnemonic}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }

                if (word.collocation.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("搭配: ${word.collocation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                }

                if (word.etymology.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("词源: ${word.etymology}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(onClick = onDismiss) {
                    Text("关闭")
                }
            }
        }
    }
}
@Composable
private fun WordListItem(word: Word, onClick: () -> Unit, onFavoriteClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onClick)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("L${word.lessonId}.${word.lessonOrder}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.width(48.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(word.word, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("${word.pos} · ${word.definition.take(30)}...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    if (word.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null,
                    tint = if (word.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
