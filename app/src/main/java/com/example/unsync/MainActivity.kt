package com.example.unsync

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ініціалізація бази даних Room
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "unsync-db"
        ).build()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UnSyncApp(db)
                }
            }
        }
    }
}

// Функція для вібрації при завершенні квесту
fun triggerVibration(context: Context) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        vibrator.vibrate(500)
    }
}
@Composable
fun UnSyncApp(database: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope() // Потрібно для запуску операцій з БД
    val userStatsDao = database.userStatsDao()

    // Стан програми
    var isStarted by remember { mutableStateOf(false) }
    var currentQuest by remember { mutableStateOf("Натисніть кнопку, щоб отримати завдання") }
    var secondsLeft by remember { mutableIntStateOf(60) }
    var totalCompleted by remember { mutableIntStateOf(0) }

    // Список квестів
    val quests = listOf(
        "Знайди за вікном 3 червоні машини. Телефон не чіпай!",
        "Зроби 10 присідань і глибоко дихай.",
        "Відкрий будь-яку книгу на сторінці 15 і прочитай абзац.",
        "Приготуй собі чай, зосередившись на звуках води.",
        "Напиши на папері 3 речі, за які ти вдячний сьогодні.",
        "Наведи лад на робочому столі, поки йде таймер."
    )

    // Завантаження статистики при старті
    LaunchedEffect(Unit) {
        val stats = userStatsDao.getStats()
        if (stats != null) {
            totalCompleted = stats.completedQuests
        }
    }

    // Логіка автоматичного таймера
    LaunchedEffect(isStarted) {
        if (isStarted) {
            secondsLeft = 60
            while (secondsLeft > 0) {
                kotlinx.coroutines.delay(1000L)
                secondsLeft--
            }
            if (isStarted) { // Якщо квест не був перерваний або завершений кнопкою
                isStarted = false
                totalCompleted++
                userStatsDao.updateStats(UserStats(id = 1, completedQuests = totalCompleted))
                currentQuest = "Час вийшов! Квест зараховано."
                triggerVibration(context)
            }
        }
    }

    // Визначення рангу
    val rank = when {
        totalCompleted < 3 -> "Новачок"
        totalCompleted < 7 -> "Мандрівник"
        totalCompleted < 15 -> "Майстер фокусу"
        else -> "Легенда офлайну"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Картка статистики (Ранг)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Твій ранг: $rank", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF2E7D32))
                Text(text = "Виконано квестів: $totalCompleted", fontSize = 14.sp)
            }
        }

        // Картка поточного завдання
        Card(
            modifier = Modifier.fillMaxWidth().height(260.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Text(text = currentQuest, fontSize = 22.sp, textAlign = TextAlign.Center, lineHeight = 32.sp)
            }
        }

        // Блок кнопок
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isStarted) {
                Text(text = "Залишилось: $secondsLeft с", fontSize = 26.sp, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(20.dp))

                // КНОПКА ЗАВЕРШЕННЯ (ЗЕЛЕНА)
                Button(
                    onClick = {
                        scope.launch {
                            isStarted = false
                            totalCompleted++
                            userStatsDao.updateStats(UserStats(id = 1, completedQuests = totalCompleted))
                            currentQuest = "Чудово! Ви впорались швидше. Прогрес збережено!"
                            triggerVibration(context)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                ) {
                    Text("ЗАВЕРШИТИ КВЕСТ", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // КНОПКА СТАРТУ / ПЕРЕРВАТИ
            Button(
                onClick = {
                    if (!isStarted) {
                        currentQuest = quests.random()
                        isStarted = true
                    } else {
                        isStarted = false
                        currentQuest = "Квест скасовано."
                    }
                },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isStarted) Color(0xFFD32F2F) else Color(0xFF4CAF50)
                )
            ) {
                Text(
                    text = if (isStarted) "ПЕРЕРВАТИ КВЕСТ" else "ОТРИМАТИ КВЕСТ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}