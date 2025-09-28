package com.example.impostorgame

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.random.Random

// ---------- Data ----------
data class QuestionPair(val normal: String, val impostor: String)

// ---------- ViewModel ----------
class GameViewModel : ViewModel() {
    var screen by mutableStateOf(Screen.Start)
    var numPlayers by mutableIntStateOf(0)
    var names = mutableStateListOf<String>()
    var index by mutableIntStateOf(0)
    var impostorIndices = mutableStateListOf<Int>()
    var currentQ by mutableStateOf<QuestionPair?>(null)
    var showQuestion by mutableStateOf(false)

    // sliders interpreted as percent 0..10 -> 0%..10%, defaults 1%
    var doublePct by mutableFloatStateOf(1.0f)
    var allPct by mutableFloatStateOf(1.0f)
    var nonePct by mutableFloatStateOf(1.0f) // probability nobody is impostor

    // question pool: initially empty; will be set from JSON
    private var pool: List<QuestionPair> = emptyList()

    // set pool (assign as-is; may be empty)
    fun setQuestionPool(list: List<QuestionPair>) { pool = list }

    private fun chooseImpostors() {
        impostorIndices.clear()

        // convert sliders (0..10) to probabilities 0.0..1.0
        val noneProb = nonePct / 100f
        val allProb = allPct / 100f
        val doubleProb = doublePct / 100f

        // 1) maybe no impostor
        if (Random.nextFloat() < noneProb) {
            return
        }

        // 2) maybe all impostors
        if (Random.nextFloat() < allProb) {
            for (i in 0 until numPlayers) impostorIndices.add(i)
            return
        }

        // 3) maybe two impostors
        if (numPlayers >= 2 && Random.nextFloat() < doubleProb) {
            val a = Random.nextInt(numPlayers)
            var b = Random.nextInt(numPlayers)
            while (b == a) b = Random.nextInt(numPlayers)
            impostorIndices.add(a)
            impostorIndices.add(b)
            return
        }

        // 4) default single impostor (if any players)
        if (numPlayers > 0) impostorIndices.add(Random.nextInt(numPlayers))
    }

    fun setup() {
        names.clear()
        if (numPlayers <= 0) numPlayers = 3
        repeat(numPlayers) { names.add("") }
        index = 0
        currentQ = pool.randomOrNull() // may be null if pool empty
        showQuestion = false
        chooseImpostors()
        screen = Screen.Names
    }

    fun toQuestions() {
        currentQ = pool.randomOrNull()
        showQuestion = false
        screen = Screen.Questions
    }

    fun nextOrReveal() {
        if (index < numPlayers - 1) { index++; showQuestion = false }
        else screen = Screen.Reveal
    }

    fun prev() { if (index > 0) { index--; showQuestion = false } }

    fun resetRound() {
        index = 0
        chooseImpostors()
        currentQ = pool.randomOrNull()
        showQuestion = false
        screen = Screen.Questions
    }

    fun allNamesFilled() = names.size == numPlayers && names.all { it.isNotBlank() }
}

enum class Screen { Start, Names, Questions, Reveal, Result }

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    private val vm = GameViewModel()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load questions from assets (no fallback). If file missing or empty, pool will be empty.
        val loaded = QuestionsLoader.loadFromAssets(this, "questions_el.json")
        vm.setQuestionPool(loaded)

        val colors = darkColorScheme(
            primary = Color(0xFF2E7D32),
            onPrimary = Color.White,
            secondary = Color(0xFF1565C0),
            onSecondary = Color.White,
            background = Color(0xFF0F1113),
            onBackground = Color.White,
            surface = Color(0xFF121416),
            onSurface = Color.White
        )

        setContent {
            MaterialTheme(colorScheme = colors) {
                Surface(modifier = androidx.compose.ui.Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // App() composable is implemented in UI.kt
                    App(vm)
                }
            }
        }
    }
}

// ---------- Loader utility ----------
object QuestionsLoader {
    private val gson = Gson()
    fun loadFromAssets(context: Context, filename: String = "questions_el.json"): List<QuestionPair> {
        return try {
            val text = context.assets.open(filename).bufferedReader().use { it.readText() }
            val listType = object : TypeToken<List<QuestionPair>>() {}.type
            gson.fromJson<List<QuestionPair>>(text, listType) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
