package com.example.impostorgame

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.round
import java.util.Locale

// ---------- UI helper paddings ----------
private val TopSafePadding = 56.dp
private val BottomSafePadding = 64.dp
private val BigGap = 28.dp
private val MidGap = 16.dp
private val SmallGap = 8.dp

// ---------- UI ----------
@Composable
fun App(vm: GameViewModel) {
    when (vm.screen) {
        Screen.Start -> StartScreen(vm)
        Screen.Names -> NamesScreen(vm)
        Screen.Questions -> QuestionScreen(vm)
        Screen.Reveal -> RevealScreen(vm)
        Screen.Result -> ResultScreen(vm)
    }
}

@Composable
fun StartScreen(vm: GameViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) } // neutral
    var showRules by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp)
            .padding(top = TopSafePadding, bottom = BottomSafePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Επιλέξτε αριθμό παικτών", fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(BigGap))

        Button(
            onClick = { menuOpen = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text(if (selected == 0) "Επίλεξε..." else "$selected παίκτες", color = MaterialTheme.colorScheme.onPrimary)
        }

        Spacer(Modifier.height(BigGap))

        Button(
            onClick = { vm.numPlayers = selected; vm.setup() },
            enabled = selected in 3..10,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text("Start", color = MaterialTheme.colorScheme.onPrimary)
        }

        Spacer(Modifier.height(MidGap))

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Επίλεξε...") }, onClick = { selected = 0; menuOpen = false })
            (3..10).forEach { n ->
                DropdownMenuItem(text = { Text("$n") }, onClick = { selected = n; menuOpen = false })
            }
        }

        Spacer(Modifier.height(MidGap))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SmallGap),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(onClick = { showRules = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text("Οδηγίες", color = MaterialTheme.colorScheme.onPrimary)
            }
            Button(onClick = { showSettings = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text("Ρυθμίσεις", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            confirmButton = { TextButton(onClick = { showRules = false }) { Text("Κλείσε") } },
            title = { Text("Αναλυτικές Οδηγίες") },
            text = {
                Column {
                    Text("Στόχος:", fontWeight = FontWeight.Bold)
                    Text("Να βρείτε ποιος/ποιοι είναι ο impostor.")
                    Spacer(Modifier.height(SmallGap))
                    Text("Ροή παιχνιδιού:", fontWeight = FontWeight.Bold)
                    Text("1) Επιλέγετε αριθμό παικτών και εισάγετε ονόματα.")
                    Text("2) Η εφαρμογή επιλέγει έναν ή περισσότερους impostors σύμφωνα με τις ρυθμίσεις.")
                    Text("3) Κάθε παίκτης βλέπει κρυφά την ερώτησή του και απαντά κρυφά (στο κινητό ή σε τετράδιο).")
                    Text("4) Μετά το πέρας, αποκαλύπτεται η κανονική ερώτηση και ο καθένας αποκαλύπτει την απάντησή του.")
                    Text("5) Οι παίκτες αιτιολογούν προφορικά και στο τέλος ψηφίζουν.")
                    Spacer(Modifier.height(SmallGap))
                    Text("Σημείωση:", fontWeight = FontWeight.Bold)
                    Text("- Οι sliders στις ρυθμίσεις είναι πιθανότητες 0.0–10.0 (π.χ. 1.0 = 1%).")
                }
            }
        )
    }

    if (showSettings) {
        // local remembered copies for sliders
        var doubleVal by remember { mutableFloatStateOf(vm.doublePct) }
        var allVal by remember { mutableFloatStateOf(vm.allPct) }
        var noneVal by remember { mutableFloatStateOf(vm.nonePct) }

        AlertDialog(
            onDismissRequest = { showSettings = false },
            confirmButton = {
                TextButton(onClick = {
                    // apply back to viewmodel
                    vm.doublePct = doubleVal
                    vm.allPct = allVal
                    vm.nonePct = noneVal
                    showSettings = false
                }) { Text("Εφάρμοσε") }
            },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Άκυρο") } },
            title = { Text("Ρυθμίσεις Πιθανοτήτων") },
            text = {
                Column {
                    Text("Πιθανότητα διπλού impostor: ${"%.1f".format(Locale.getDefault(), doubleVal)}%")
                    Slider(
                        value = doubleVal,
                        onValueChange = { doubleVal = (round(it * 10f) / 10f) },
                        valueRange = 0f..10f,
                        steps = 99
                    )
                    Spacer(Modifier.height(MidGap))
                    Text("Πιθανότητα να είναι όλοι impostor: ${"%.1f".format(Locale.getDefault(), allVal)}%")
                    Slider(
                        value = allVal,
                        onValueChange = { allVal = (round(it * 10f) / 10f) },
                        valueRange = 0f..10f,
                        steps = 99
                    )
                    Spacer(Modifier.height(MidGap))
                    Text("Πιθανότητα να μην είναι κανείς impostor: ${"%.1f".format(Locale.getDefault(), noneVal)}%")
                    Slider(
                        value = noneVal,
                        onValueChange = { noneVal = (round(it * 10f) / 10f) },
                        valueRange = 0f..10f,
                        steps = 99
                    )
                    Spacer(Modifier.height(SmallGap))
                    Text("Οι πιθανότητες εφαρμόζονται όταν πατήσετε Start.", fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
fun NamesScreen(vm: GameViewModel) {
    val kb = LocalSoftwareKeyboardController.current
    var confirm by remember { mutableStateOf(false) }

    if (vm.names.size < vm.numPlayers) { vm.names.clear(); repeat(vm.numPlayers) { vm.names.add("") } }

    val scroll = rememberScrollState()

    Box(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp)
            .padding(top = TopSafePadding, bottom = BottomSafePadding)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(SmallGap))
            Text("Γράψτε τα ονόματα", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(MidGap))

            for (i in 0 until vm.numPlayers) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    TextField(
                        value = vm.names[i],
                        onValueChange = { vm.names[i] = it },
                        singleLine = true,
                        label = { Text("Παίκτης ${i + 1}") },
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done, keyboardType = KeyboardType.Text),
                        keyboardActions = KeyboardActions(onDone = { kb?.hide() })
                    )
                }
            }

            Spacer(Modifier.height(MidGap))

            Button(
                onClick = { vm.toQuestions() },
                enabled = vm.allNamesFilled(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(0.6f)
            ) {
                Text("Συνέχεια", color = MaterialTheme.colorScheme.onPrimary)
            }

            Spacer(Modifier.height(SmallGap))
        }

        TextButton(
            onClick = { confirm = true },
            modifier = Modifier.align(Alignment.TopEnd),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
        ) {
            Text("Αρχική", fontWeight = FontWeight.Bold)
        }

        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                confirmButton = { TextButton(onClick = { confirm = false; vm.screen = Screen.Start }) { Text("Ναι") } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Όχι") } },
                title = { Text("Επιβεβαίωση") },
                text = { Text("Θέλετε να επιστρέψετε στην αρχική οθόνη; Το παιχνίδι θα χαθεί.") }
            )
        }
    }
}

@Composable
fun QuestionScreen(vm: GameViewModel) {
    val isImp = vm.impostorIndices.contains(vm.index)
    val text = if (isImp) vm.currentQ?.impostor else vm.currentQ?.normal
    var confirmHome by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp)
            .padding(top = TopSafePadding, bottom = BottomSafePadding)
    ) {
        TextButton(
            onClick = { confirmHome = true },
            modifier = Modifier.align(Alignment.TopEnd),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
        ) {
            Text("Αρχική", fontWeight = FontWeight.Bold)
        }
        if (confirmHome) {
            AlertDialog(
                onDismissRequest = { confirmHome = false },
                confirmButton = { TextButton(onClick = { confirmHome = false; vm.screen = Screen.Start }) { Text("Ναι") } },
                dismissButton = { TextButton(onClick = { confirmHome = false }) { Text("Όχι") } },
                title = { Text("Επιβεβαίωση") },
                text = { Text("Θέλετε να επιστρέψετε στην αρχική οθόνη; Το παιχνίδι θα χαθεί.") }
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = 180.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(SmallGap))
            Text("Παίκτης: ${vm.names.getOrNull(vm.index).orEmpty()}", fontSize = 22.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(MidGap))
            Text(
                if (vm.showQuestion) text.orEmpty() else "Κρατήστε πατημένο το κουμπί για να δείτε την ερώτηση",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.weight(1f))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(140.dp)
                .align(Alignment.Center)
                .pointerInput(vm.index) {
                    detectTapGestures(onPress = {
                        vm.showQuestion = true
                        tryAwaitRelease()
                        vm.showQuestion = false
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Κρατήστε πατημένο για να δείτε την ερώτηση", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (vm.index > 0) {
                Button(onClick = { vm.prev() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                    Text("← Προηγ.", color = MaterialTheme.colorScheme.onPrimary)
                }
            } else Spacer(Modifier.width(120.dp))
            Button(onClick = { vm.nextOrReveal() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text(if (vm.index < vm.numPlayers - 1) "Επόμενος →" else "Αποκάλυψη", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
fun RevealScreen(vm: GameViewModel) {
    var confirm by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp)
            .padding(top = TopSafePadding, bottom = BottomSafePadding)
    ) {
        TextButton(onClick = { confirm = true }, modifier = Modifier.align(Alignment.TopEnd), colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) {
            Text("Αρχική", fontWeight = FontWeight.Bold)
        }
        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                confirmButton = { TextButton(onClick = { confirm = false; vm.screen = Screen.Start }) { Text("Ναι") } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Όχι") } },
                title = { Text("Επιβεβαίωση") },
                text = { Text("Θέλετε να επιστρέψετε στην αρχική οθόνη; Το παιχνίδι θα χαθεί.") }
            )
        }

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Η κανονική ερώτηση ήταν:", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(BigGap))
            Text(vm.currentQ?.normal.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(BigGap))
            Button(onClick = { vm.screen = Screen.Result }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text("Αποτελέσματα", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
fun ResultScreen(vm: GameViewModel) {
    var confirmHome by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp)
            .padding(top = TopSafePadding, bottom = BottomSafePadding)
    ) {
        // Αρχική με επιβεβαίωση
        TextButton(onClick = { confirmHome = true }, modifier = Modifier.align(Alignment.TopEnd), colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) {
            Text("Αρχική", fontWeight = FontWeight.Bold)
        }

        if (confirmHome) {
            AlertDialog(
                onDismissRequest = { confirmHome = false },
                confirmButton = { TextButton(onClick = { confirmHome = false; vm.screen = Screen.Start }) { Text("Ναι") } },
                dismissButton = { TextButton(onClick = { confirmHome = false }) { Text("Όχι") } },
                title = { Text("Επιβεβαίωση") },
                text = { Text("Θέλετε να επιστρέψετε στην αρχική οθόνη; Το παιχνίδι θα χαθεί.") }
            )
        }

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Εμφάνιση διαφορετικού μηνύματος αν δεν υπάρχει impostor
            val names = vm.impostorIndices.mapNotNull { vm.names.getOrNull(it) }
            if (names.isEmpty()) {
                Text("O Impostor ηταν:", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(BigGap))
                Text("κανενας", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            } else {
                Text("Ο Impostor ηταν:", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(BigGap))
                Text(names.joinToString(", "), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
            }

            Spacer(Modifier.height(BigGap))
            Button(onClick = { vm.resetRound() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text("Νέος γύρος", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}
