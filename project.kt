package com.example.mathtrainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MathTrainerTheme {
                MathTrainerApp()
            }
        }
    }
}

// ========== DATA MODELS ==========
enum class MathOperation(val symbol: String, val title: String) {
    ADDITION("+", "Сложение"),
    SUBTRACTION("-", "Вычитание"),
    MULTIPLICATION("×", "Умножение"),
    DIVISION("÷", "Деление")
}

enum class Difficulty(val range: IntRange, val timeLimit: Int) {
    EASY(1..20, 90),
    MEDIUM(1..50, 60),
    HARD(1..100, 45)
}

data class MathProblem(
    val id: Int,
    val number1: Int,
    val number2: Int,
    val operation: MathOperation,
    val correctAnswer: Int,
    val difficulty: Difficulty
) {
    fun displayText(): String = "$number1 ${operation.symbol} $number2 = ?"
}

data class GameStats(
    val score: Int = 0,
    val correctAnswers: Int = 0,
    val totalProblems: Int = 0,
    val timeLeft: Int = 60,
    val accuracy: Float = 0f,
    val streak: Int = 0
)

// ========== VIEWMODEL ==========
class MathTrainerViewModel : ViewModel() {
    // Game state
    var currentProblem by mutableStateOf(createProblem())
        private set
    var userAnswer by mutableStateOf("")
        private set
    var gameStats by mutableStateOf(GameStats())
        private set
    var isGameActive by mutableStateOf(false)
        private set
    var selectedOperations by mutableStateOf(setOf(MathOperation.ADDITION, MathOperation.SUBTRACTION))
        private set
    var selectedDifficulty by mutableStateOf(Difficulty.MEDIUM)
        private set
    var gameMessage by mutableStateOf("Готовы начать тренировку?")
        private set
    var isAnswerCorrect by mutableStateOf<Boolean?>(null)
        private set
    
    // Session history
    var sessionHistory by mutableStateOf<List<MathProblem>>(emptyList())
        private set
    
    private fun createProblem(): MathProblem {
        val operation = selectedOperations.random()
        val range = selectedDifficulty.range
        var num1: Int
        var num2: Int
        var answer: Int
        
        when (operation) {
            MathOperation.ADDITION -> {
                num1 = Random.nextInt(range.first, range.last)
                num2 = Random.nextInt(range.first, range.last)
                answer = num1 + num2
            }
            MathOperation.SUBTRACTION -> {
                num1 = Random.nextInt(range.first * 2, range.last)
                num2 = Random.nextInt(range.first, num1)
                answer = num1 - num2
            }
            MathOperation.MULTIPLICATION -> {
                num1 = Random.nextInt(2, 15)
                num2 = Random.nextInt(2, 15)
                answer = num1 * num2
            }
            MathOperation.DIVISION -> {
                answer = Random.nextInt(2, 12)
                num2 = Random.nextInt(2, 12)
                num1 = answer * num2
            }
        }
        
        return MathProblem(
            id = Random.nextInt(),
            number1 = num1,
            number2 = num2,
            operation = operation,
            correctAnswer = answer,
            difficulty = selectedDifficulty
        )
    }
    
    fun onNumberInput(number: String) {
        if (!isGameActive) return
        if (userAnswer.length < 4) {
            userAnswer += number
            isAnswerCorrect = null
        }
    }
    
    fun onDelete() {
        if (userAnswer.isNotEmpty()) {
            userAnswer = userAnswer.dropLast(1)
            isAnswerCorrect = null
        }
    }
    
    fun onClear() {
        userAnswer = ""
        isAnswerCorrect = null
    }
    
    fun onSubmit() {
        if (!isGameActive || userAnswer.isEmpty()) return
        
        val userAnswerInt = userAnswer.toIntOrNull() ?: 0
        val isCorrect = userAnswerInt == currentProblem.correctAnswer
        
        // Update stats
        val newCorrect = if (isCorrect) gameStats.correctAnswers + 1 else gameStats.correctAnswers
        val newStreak = if (isCorrect) gameStats.streak + 1 else 0
        val scoreIncrement = when {
            isCorrect && newStreak >= 5 -> 20  // Bonus for streak
            isCorrect && currentProblem.difficulty == Difficulty.HARD -> 15
            isCorrect -> 10
            else -> 0
        }
        
        gameStats = gameStats.copy(
            score = gameStats.score + scoreIncrement,
            correctAnswers = newCorrect,
            totalProblems = gameStats.totalProblems + 1,
            streak = newStreak,
            accuracy = if (gameStats.totalProblems + 1 > 0) {
                newCorrect.toFloat() / (gameStats.totalProblems + 1) * 100
            } else 0f
        )
        
        // Update message
        gameMessage = when {
            isCorrect && newStreak >= 3 -> "Отлично! Серия: $newStreak ✓"
            isCorrect -> "Правильно! +${scoreIncrement} очков"
            else -> "Ошибка! Правильный ответ: ${currentProblem.correctAnswer}"
        }
        
        isAnswerCorrect = isCorrect
        sessionHistory = sessionHistory + currentProblem
        
        // Prepare next problem
        userAnswer = ""
        currentProblem = createProblem()
    }
    
    fun startGame() {
        isGameActive = true
        userAnswer = ""
        gameStats = GameStats(timeLeft = selectedDifficulty.timeLimit)
        gameMessage = "Решайте примеры! Время: ${selectedDifficulty.timeLimit}с"
        sessionHistory = emptyList()
        isAnswerCorrect = null
        currentProblem = createProblem()
    }
    
    fun pauseGame() {
        isGameActive = false
        gameMessage = "Игра приостановлена"
    }
    
    fun toggleOperation(operation: MathOperation) {
        val newSet = selectedOperations.toMutableSet()
        if (operation in newSet) {
            newSet.remove(operation)
        } else {
            newSet.add(operation)
        }
        if (newSet.isNotEmpty()) {
            selectedOperations = newSet
        }
    }
    
    fun setDifficulty(difficulty: Difficulty) {
        selectedDifficulty = difficulty
    }
    
    fun onTimeTick() {
        if (!isGameActive) return
        
        if (gameStats.timeLeft > 0) {
            gameStats = gameStats.copy(timeLeft = gameStats.timeLeft - 1)
        } else {
            endGame()
        }
    }
    
    private fun endGame() {
        isGameActive = false
        gameMessage = "Время вышло! Итоговый счет: ${gameStats.score}"
    }
}

// ========== COMPOSABLE UI ==========
@Composable
fun MathTrainerApp(
    viewModel: MathTrainerViewModel = viewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    
    // Timer logic
    LaunchedEffect(key1 = viewModel.isGameActive) {
        while (viewModel.isGameActive) {
            delay(1000L)
            viewModel.onTimeTick()
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🧠 Математический Тренажёр") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stats Card
            StatsCard(viewModel.gameStats)
            
            // Problem Display
            ProblemCard(
                problem = viewModel.currentProblem,
                isAnswerCorrect = viewModel.isAnswerCorrect
            )
            
            // Answer Input
            AnswerInput(
                userAnswer = viewModel.userAnswer,
                onNumberInput = viewModel::onNumberInput,
                onDelete = viewModel::onDelete,
                onClear = viewModel::onClear,
                isGameActive = viewModel.isGameActive
            )
            
            // Operations & Difficulty Selector
            SettingsPanel(
                selectedOperations = viewModel.selectedOperations,
                selectedDifficulty = viewModel.selectedDifficulty,
                onOperationToggle = viewModel::toggleOperation,
                onDifficultyChange = viewModel::setDifficulty,
                isGameActive = viewModel.isGameActive
            )
            
            // Control Buttons
            ControlButtons(
                isGameActive = viewModel.isGameActive,
                onStart = viewModel::startGame,
                onPause = viewModel::pauseGame,
                onSubmit = viewModel::onSubmit,
                canSubmit = viewModel.userAnswer.isNotEmpty()
            )
            
            // Game Message
            GameMessage(viewModel.gameMessage)
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Footer
            Text(
                text = "Точность: ${String.format("%.1f", viewModel.gameStats.accuracy)}%",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun StatsCard(stats: GameStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem("Очки", stats.score.toString(), Color(0xFF4CAF50))
            StatItem("Время", "${stats.timeLeft}с", Color(0xFF2196F3))
            StatItem("Серия", stats.streak.toString(), Color(0xFFFF9800))
            StatItem("Точность", "${String.format("%.0f", stats.accuracy)}%", Color(0xFF9C27B0))
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun ProblemCard(problem: MathProblem, isAnswerCorrect: Boolean?) {
    val backgroundColor = when (isAnswerCorrect) {
        true -> Color(0xFF4CAF50).copy(alpha = 0.1f)
        false -> Color(0xFFF44336).copy(alpha = 0.1f)
        null -> MaterialTheme.colorScheme.surface
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = problem.difficulty.name,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = problem.displayText(),
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Text(
                text = problem.operation.title,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun AnswerInput(
    userAnswer: String,
    onNumberInput: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    isGameActive: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Ваш ответ:",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Answer display
        Surface(
            modifier = Modifier.fillMaxWidth(0.8f),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = 8.dp
        ) {
            Text(
                text = if (userAnswer.isEmpty()) "0" else userAnswer,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        
        // Number pad
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Rows 1-3
            listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3")
            ).forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    row.forEach { number ->
                        NumberButton(number, isGameActive, onNumberInput)
                    }
                }
            }
            
            // Bottom row with 0 and control buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                // Clear button
                Button(
                    onClick = onClear,
                    modifier = Modifier.size(70.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = isGameActive && userAnswer.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("C", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                
                // 0 button
                NumberButton("0", isGameActive, onNumberInput)
                
                // Delete button
                Button(
                    onClick = onDelete,
                    modifier = Modifier.size(70.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = isGameActive && userAnswer.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("⌫", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NumberButton(
    number: String,
    isEnabled: Boolean,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = { onClick(number) },
        modifier = modifier.size(70.dp),
        shape = RoundedCornerShape(16.dp),
        enabled = isEnabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Text(number, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingsPanel(
    selectedOperations: Set<MathOperation>,
    selectedDifficulty: Difficulty,
    onOperationToggle: (MathOperation) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit,
    isGameActive: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Настройки тренировки:",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Operations
        Text(
            text = "Операции:",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MathOperation.entries.forEach { operation ->
                val isSelected = operation in selectedOperations
                FilterChip(
                    selected = isSelected,
                    onClick = { onOperationToggle(operation) },
                    label = { 
                        Text("${operation.symbol} ${operation.title}", fontSize = 12.sp) 
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    enabled = !isGameActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Difficulty
        Text(
            text = "Сложность:",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Difficulty.entries.forEach { difficulty ->
                val isSelected = difficulty == selectedDifficulty
                FilterChip(
                    selected = isSelected,
                    onClick = { onDifficultyChange(difficulty) },
                    label = { 
                        Text(difficulty.name, fontSize = 12.sp) 
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF9800),
                        selectedLabelColor = Color.White
                    ),
                    enabled = !isGameActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ControlButtons(
    isGameActive: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onSubmit: () -> Unit,
    canSubmit: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Start/Pause button
        Button(
            onClick = {
                if (isGameActive) onPause() else onStart()
            },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isGameActive) MaterialTheme.colorScheme.secondary 
                               else MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (isGameActive) "⏸ Пауза" else "🚀 Старт",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Submit button
        Button(
            onClick = onSubmit,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            enabled = isGameActive && canSubmit,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF4CAF50),
                contentColor = Color.White
            )
        ) {
            Text(
                text = "✓ Проверить",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GameMessage(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            textAlign = TextAlign.Center
        )
    }
}

// Theme
@Composable
fun MathTrainerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF2196F3),
            secondary = Color(0xFFFF9800),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF000000),
            primaryContainer = Color(0xFFE3F2FD),
            secondaryContainer = Color(0xFFFFF3E0),
            surfaceVariant = Color(0xFFF5F5F5)
        ),
        content = content
    )
}
