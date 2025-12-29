// SumMotorScreen.kt
package screens

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import firebase.SharedPrefHelper
import viewmodal.WalletViewModel
import viewmodel.BidViewModel
import java.text.SimpleDateFormat
import java.util.*

private const val MIN_AMOUNT = 10
private const val GAME_TYPE = "Sum Motor"

enum class PanaType { SP, DP, TP }

private fun generatePanasBySum(type: PanaType, lastDigit: Int): List<String> {
    val result = mutableSetOf<String>()

    when (type) {
        PanaType.SP -> { // No repeat digits
            for (i in 0..9) for (j in 0..9) for (k in 0..9) {
                if (i != j && j != k && i != k) {
                    val sorted = listOf(i, j, k).sorted()
                    val pana = if (sorted.contains(0)) {
                        (sorted.filter { it != 0 } + 0).joinToString("")
                    } else sorted.joinToString("")
                    if ((i + j + k) % 10 == lastDigit) result.add(pana)
                }
            }
        }
        PanaType.DP -> { // Exactly 2 same digits
            for (i in 0..9) for (j in 0..9) for (k in 0..9) {
                val list = listOf(i, j, k)
                if (list.distinct().size == 2) {
                    val sorted = list.sortedBy { if (it == 0) 10 else it }
                    if ((i + j + k) % 10 == lastDigit) result.add(sorted.joinToString(""))
                }
            }
        }
        PanaType.TP -> { // All 3 same
            for (d in 0..9) {
                if ((d + d + d) % 10 == lastDigit) {
                    result.add("$d$d$d")
                }
            }
        }
    }
    return result.sorted()
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SumMotorScreen(
    navController: NavController,
    marketName: String,
    openTime: String,
    closeTime: String,
    viewModel: BidViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    walletViewModel: WalletViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val userId = SharedPrefHelper.getMobile(context) ?: ""
    val walletState by walletViewModel.walletState.collectAsState()
    val bidState by viewModel.bidState.collectAsState()

    var selectedPanaType by remember { mutableStateOf(PanaType.SP) }
    var sumDigit by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var generatedPanas by remember { mutableStateOf<List<String>>(emptyList()) }

//    var expanded by remember { mutableStateOf(false) }
//    var selectedSession by remember { mutableStateOf(if (viewModel.isGameClosed(openTime)) "Close" else "Open") }


    var expanded by remember { mutableStateOf(false) }
    var selectedSession by remember { mutableStateOf("Open") }  // शुरू में Open रखो, auto switch होगा

// ⭐ नया: Real-time clock जोड़ो ⭐
    var now by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            kotlinx.coroutines.delay(1000L)  // हर सेकंड time update
        }
    }



    // ⭐ Open time check करने का logic ⭐
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val today = Calendar.getInstance()

    val openCal = Calendar.getInstance().apply {
        time = sdf.parse(openTime) ?: Date()
        set(Calendar.YEAR, today.get(Calendar.YEAR))
        set(Calendar.MONTH, today.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, today.get(Calendar.DAY_OF_MONTH))
    }

    val isOpenSessionClosed = now.after(openCal)

// ⭐ Auto switch: Open time बीतते ही Close कर दो ⭐
    LaunchedEffect(isOpenSessionClosed) {
        if (isOpenSessionClosed) {
            selectedSession = "Close"
        }
    }

    val isGameClosed = viewModel.isGameClosed(closeTime)

    // Errors
    val sumDigitError = sumDigit.isNotEmpty() && (sumDigit.toIntOrNull() == null || sumDigit.toInt() !in 0..9)
    val amountError = amount.isNotEmpty() && (amount.toIntOrNull() ?: 0) < MIN_AMOUNT
    val canGenerate = !sumDigitError && sumDigit.isNotEmpty() && !amountError && amount.isNotEmpty()

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            walletViewModel.loadUserData(context)
            viewModel.loadUserBidsRealtime(context, GAME_TYPE, marketName)
        }
    }

    DisposableEffect(Unit) { onDispose { walletViewModel.stopBalanceListener() } }

    LaunchedEffect(bidState.message) {
        bidState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.resetMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$marketName - Sum Motor", color = Color.DarkGray, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.DarkGray) } },
                actions = { Text("₹${walletState.balance}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.DarkGray, modifier = Modifier.padding(end = 12.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFEBECEF))
            )
        },
        bottomBar = {

            NavigationBar(containerColor = Color(0xFFDCDCDC)){
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)  // ← Submit button ko upr khinchne ke liye
            ) {
                val amt = amount.toIntOrNull() ?: 0
                val totalBid = if (amt >= MIN_AMOUNT && generatedPanas.isNotEmpty()) amt * generatedPanas.size else 0

                val submitError = when {
                    isGameClosed -> "Bidding closed"
                    userId.isEmpty() -> "Please login"
                    generatedPanas.isEmpty() -> "Please Generate pana"
                    amt < MIN_AMOUNT -> "Min ₹$MIN_AMOUNT"
                    totalBid > walletState.balance -> "Insufficient balance"
                    else -> null
                }

                submitError?.let { Text(it, color = Color.Red, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp)) }

//                Button(
//                    onClick = {
//                        val bidMap = generatedPanas.associate { it.toInt() to amt }
//                        viewModel.submitBids(context, marketName, GAME_TYPE, selectedSession, bidMap, walletViewModel) { success ->
//                            if (success) { amount = ""; sumDigit = ""; generatedPanas = emptyList() }
//                        }
//                    },
//                    enabled = submitError == null && generatedPanas.isNotEmpty(),
//                    modifier = Modifier.fillMaxWidth().padding(16.dp),
//                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFABE0F))
//                ) {
//                    Text(if (totalBid > 0) "Submit Bid (₹$totalBid)" else "Submit Bid", color = Color.White, fontSize = 18.sp)
//                }

                Button(
                    onClick = {
                        // Dynamically gameType set karo based on selectedPanaType
                        val dynamicGameType = when (selectedPanaType) {
                            PanaType.SP -> "Single Pana"
                            PanaType.DP -> "Double Pana"
                            PanaType.TP -> "Triple Pana"
                        }

                        val bidMap = generatedPanas.associate { it.toInt() to amt }
                        viewModel.submitBids(
                            context, marketName, dynamicGameType, selectedSession, bidMap, walletViewModel
                        ) { success ->
                            if (success) {
                                amount = ""
                                sumDigit = ""
                                generatedPanas = emptyList()
                            }
                        }
                    },
                    enabled = submitError == null && generatedPanas.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),           // enabled color (yellow)
                        disabledContainerColor = Color(0xFF8A8989),  // ← disabled में ये color आएगा (light gray)
                    )
                ) {
                    Text(if (totalBid > 0) "Submit Bid (₹$totalBid)" else "Submit Bid", color = Color.White, fontSize = 18.sp)
                }
            }
        }}
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(Color.White)) {
            Text(
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                modifier = Modifier.fillMaxWidth().height(25.dp).background(Color(0xFFFAF9F9)),
                color = Color(0xFFFABE0F), fontSize = 20.sp, textAlign = TextAlign.Center
            )

            // Session Dropdown
            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFE0E0E0)).padding(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { expanded = true }) {
                    Text(selectedSession, fontSize = 16.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.ArrowDropDown, null, tint = Color.DarkGray)
                }
//                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
//                    val opts = if (viewModel.isGameClosed(openTime)) listOf("Close") else listOf("Open", "Close")
//                    opts.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { selectedSession = it; expanded = false }) }
//                }


                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    if (!isOpenSessionClosed) {  // अगर Open session अभी चल रहा है तो Open option दिखाओ
                        DropdownMenuItem(
                            text = { Text("Open") },
                            onClick = { selectedSession = "Open"; expanded = false }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Close") },
                        onClick = { selectedSession = "Close"; expanded = false }
                    )
                }


            }

            Column(modifier = Modifier.padding(0.dp)) {
                // SP / DP / TP Radio Buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(PanaType.SP to "SP", PanaType.DP to "DP", PanaType.TP to "TP").forEach { (type, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            RadioButton(selected = selectedPanaType == type, onClick = { selectedPanaType = type },)
                            Text(label, color = Color.DarkGray, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(0.dp))

                // ⭐ दोनों TextField को Row में side-by-side रखो ⭐
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Last Sum Digit Field
                    OutlinedTextField(
                        value = sumDigit,
                        onValueChange = { if (it.isEmpty() || (it.length == 1 && it.all { c -> c.isDigit() })) sumDigit = it },
                        label = { Text("Digit (0-9)") },
                        isError = sumDigitError,
                        supportingText = { if (sumDigitError) Text("Enter digit 0-9", color = Color.Red) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFABE0F),
                            unfocusedBorderColor = Color.Gray,
                            errorBorderColor = Color.Red
                        )
                    )

                    // Amount Field
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { if (it.isEmpty() || (it.all { c -> c.isDigit() } && it.length <= 6)) amount = it },
                        label = { Text("Amount") },
                        placeholder = { Text("Min ₹$MIN_AMOUNT") },
                        isError = amountError,
                        supportingText = { if (amountError) Text("Minimum ₹$MIN_AMOUNT", color = Color.Red) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFABE0F),
                            unfocusedBorderColor = Color.Gray,
                            errorBorderColor = Color.Red
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

// Generate Pana Button — full width
                Button(
                    onClick = { generatedPanas = generatePanasBySum(selectedPanaType, sumDigit.toInt()) },
                    enabled = canGenerate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),
                        disabledContainerColor = Color(0xFF8A8989)
                    )
                ) {
                    Text("Generate Pana", color = Color.White, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (generatedPanas.isNotEmpty()) {
                    val amt = amount.toIntOrNull() ?: 0

                    Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFFABE0F)).padding(vertical = 1.dp, horizontal = 8.dp)) {
                        Text("${if (selectedPanaType == PanaType.SP) "SP" else if (selectedPanaType == PanaType.DP) "DP" else "TP"}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Amount", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Session", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Delete", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }

                    val mutablePanas = remember(generatedPanas.hashCode()) { mutableStateListOf<String>().apply { addAll(generatedPanas) } }

                    LazyColumn(modifier = Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        items(mutablePanas, key = { it }) { pana ->
                            Row(modifier = Modifier.fillMaxWidth()
                                .background(Color(0xFFE3F2FD))
                                .padding(vertical = 0.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically

                            )
                            {
                                Text(pana, fontSize = 14.sp, color = Color.Black, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text("  ₹$amt", fontSize = 14.sp, color = Color(0xFFFABE0F), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(selectedSession, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.Black, modifier = Modifier.weight(1f))
                                IconButton(onClick = { mutablePanas.remove(pana); generatedPanas = mutablePanas.toList() }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.DeleteForever, "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }

                    val total = amt * mutablePanas.size
                    Text(
                        "Total Bid Amount: ₹$total (${mutablePanas.size} Pana${if (mutablePanas.size != 1) "s" else ""})",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A0A0A),
                        modifier = Modifier.padding(top = 1.dp, bottom = 1.dp)
                    )

                    if (mutablePanas.isEmpty()) generatedPanas = emptyList()
                }
            }
        }
    }
}