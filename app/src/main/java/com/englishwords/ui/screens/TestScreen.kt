package com.englishwords.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.englishwords.viewmodel.WordViewModel
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(
    onNavigateBack: () -> Unit,
    onNavigateToResult: () -> Unit,
    viewModel: WordViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.startTest()
    }

    val testWords by viewModel.testWords.collectAsState()
    val testCorrect by viewModel.testCorrect.collectAsState()
    val testWrong by viewModel.testWrong.collectAsState()
    val currentWord = viewModel.getCurrentTestWord()

    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var showResult by remember { mutableStateOf(false) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var questionKey by remember { mutableIntStateOf(0) }
    val totalTestCount by viewModel.testTotalCount.collectAsState()
    val testAllDefinitions by viewModel.testAllDefinitions.collectAsState()
    val answeredCount = testCorrect + testWrong

    LaunchedEffect(questionKey, testAllDefinitions) {
        val word = viewModel.getCurrentTestWord()
        if (testAllDefinitions.isNotEmpty() && word != null) {
            val correctDef = word.definition.split("|").firstOrNull() ?: word.definition
            val availableWrongDefs = testAllDefinitions.filter { it != correctDef }
            val wrongCount = min(3, availableWrongDefs.size)
            val wrongDefs = if (wrongCount > 0) {
                availableWrongDefs.shuffled().take(wrongCount)
            } else {
                listOf("暂无其他选项", "暂无其他选项", "暂无其他选项")
            }
            options = (listOf(correctDef) + wrongDefs).shuffled()
        }
    }

    val correctDefinition = currentWord?.definition?.split("|")?.firstOrNull() ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("单词测试 ($answeredCount/$totalTestCount)", fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        if (testWords.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("今日还没有学习单词", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNavigateBack) { Text("返回") }
            }
        } else if (currentWord != null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { answeredCount.toFloat() / totalTestCount.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("$answeredCount/$totalTestCount", fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))

                Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("L${currentWord.lessonId}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currentWord.word, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        if (currentWord.phonetic.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(currentWord.phonetic, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currentWord.pos, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { showDetailDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("单词详细") }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text("正确: $testCorrect | 错误: $testWrong", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Text(if (showResult) "已选择" else "请选择正确答案", fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    options.forEach { option ->
                        val isCorrectOption = option == correctDefinition
                        val isSelectedOption = option == selectedAnswer
                        val backgroundColor = when {
                            isSelectedOption && isCorrectOption -> Color(0xFF90EE90)
                            isSelectedOption && !isCorrectOption -> Color(0xFFFFB6C1)
                            !isSelectedOption && isCorrectOption && showResult -> Color(0xFF87CEEB)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val textColor = when {
                            isSelectedOption && isCorrectOption -> Color(0xFF006400)
                            isSelectedOption && !isCorrectOption -> Color(0xFF8B0000)
                            !isSelectedOption && isCorrectOption && showResult -> Color(0xFF00008B)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().height(60.dp).background(backgroundColor, RoundedCornerShape(12.dp))
                                .clickable(enabled = !showResult) {
                                    selectedAnswer = option
                                    showResult = true
                                    if (option == correctDefinition) viewModel.answerTestCorrect() else viewModel.answerTestWrong()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option, fontSize = 14.sp, color = textColor, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (viewModel.hasMoreTestQuestions()) {
                                viewModel.removeCurrentTestWord()
                                selectedAnswer = null
                                showResult = false
                                questionKey++
                            } else {
                                onNavigateToResult()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text(if (viewModel.hasMoreTestQuestions()) "下一题" else "查看结果", fontSize = 18.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showDetailDialog && currentWord != null) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                .clickable { showDetailDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp).clickable(enabled = false) { },
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("单词详细信息", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showDetailDialog = false }) {
                            Icon(Icons.Default.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(currentWord.word, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    if (currentWord.phonetic.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(currentWord.phonetic, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(currentWord.pos, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(currentWord.definition, fontSize = 18.sp, textAlign = TextAlign.Center)
                    if (currentWord.mnemonic.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("助记: ${currentWord.mnemonic}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    if (currentWord.collocation.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("搭配: ${currentWord.collocation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                    if (currentWord.etymology.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("词源: ${currentWord.etymology}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (currentWord.derivation.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("派生: ${currentWord.derivation}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}