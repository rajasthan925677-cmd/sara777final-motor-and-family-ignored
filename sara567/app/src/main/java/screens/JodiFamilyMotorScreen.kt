
// JodiFamilyMotorScreen.kt
package screens

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val MIN_AMOUNT = 10
private const val GAME_TYPE = "Jodi Family Motor"
private const val FIREBASE_GAME_TYPE = "Jodi"  // ← Firebase mein yeh save hoga

private fun generateJodiFamily(input: String): List<String> {
    if (input.length != 2 || !input.all { it.isDigit() }) return emptyList()

    val a = input[0].digitToInt()
    val b = input[1].digitToInt()

    fun plusFive(d: Int): Int = if (d + 5 > 9) d + 5 - 9 else d + 5

    val newA = plusFive(a)
    val newB = plusFive(b)

    val list = mutableListOf<String>()

//    // Forward
//    list.add(String.format("%d%d", a, b))
//    list.add(String.format("%d%d", a, newB))
//    list.add(String.format("%d%d", newA, b))
//    list.add(String.format("%d%d", newA, newB))
//
//    // Reverse
//    list.add(String.format("%d%d", b, a))
//    list.add(String.format("%d%d", newB, a))
//    list.add(String.format("%d%d", b, newA))
//    list.add(String.format("%d%d", newB, newA))
//
//    // Special cases - Full Red (00,11,...,99)
//    if (a == b) {
//        return (0..9).map { String.format("%d%d", it, it) }
//    }

    // Forward
    list.add(String.format(Locale.US, "%d%d", a, b))
    list.add(String.format(Locale.US, "%d%d", a, newB))
    list.add(String.format(Locale.US, "%d%d", newA, b))
    list.add(String.format(Locale.US, "%d%d", newA, newB))

// Reverse
    list.add(String.format(Locale.US, "%d%d", b, a))
    list.add(String.format(Locale.US, "%d%d", newB, a))
    list.add(String.format(Locale.US, "%d%d", b, newA))
    list.add(String.format(Locale.US, "%d%d", newB, newA))

// Full Red case
    if (a == b) {
        return (0..9).map { String.format(Locale.US, "%d%d", it, it) }
    }





    // Special cases - Half Red
    if ((a == 0 && b == 5) || (a == 1 && b == 6) || (a == 2 && b == 7) || (a == 3 && b == 8) || (a == 4 && b == 9) ||
        (a == 5 && b == 0) || (a == 6 && b == 1) || (a == 7 && b == 2) || (a == 8 && b == 3) || (a == 9 && b == 4)) {
        return listOf("05","16","27","38","49","50","61","72","83","94")
    }

    return list.distinct().sortedBy { it.toInt() }
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JodiFamilyMotorScreen(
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

    var baseJodi by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var generatedJodis by remember { mutableStateOf<List<String>>(emptyList()) }

    var expanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(if (viewModel.isGameClosed(openTime)) "Close" else "Open") }

    val isGameClosed = viewModel.isGameClosed(closeTime)

    val baseError = when {
        baseJodi.length != 2 -> "Enter 2 digits"
        !baseJodi.all { it.isDigit() } -> "Only digits allowed"
        else -> null
    }

    val amountError = when {
        amount.isEmpty() -> null
        (amount.toIntOrNull() ?: 0) < MIN_AMOUNT -> "Min amount ₹$MIN_AMOUNT"
        else -> null
    }

    val canGenerate = baseError == null && amountError == null && amount.isNotEmpty()



    // ⭐ Real-time clock — Open time check के लिए ⭐
    var now by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            kotlinx.coroutines.delay(1000L)
        }
    }

// Open time parse
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val today = Calendar.getInstance()

    val openCal = Calendar.getInstance().apply {
        time = sdf.parse(openTime) ?: Date()
        set(Calendar.YEAR, today.get(Calendar.YEAR))
        set(Calendar.MONTH, today.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, today.get(Calendar.DAY_OF_MONTH))
    }

    val isOpenSessionClosed = now.after(openCal)



    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            walletViewModel.loadUserData(context)
            viewModel.loadUserBidsRealtime(context, FIREBASE_GAME_TYPE, marketName)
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
                title = { Text("$marketName - Jodi Family", color = Color.DarkGray, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back", tint = Color.DarkGray)
                    }
                },
                actions = {
                    Text("₹${walletState.balance}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.DarkGray, modifier = Modifier.padding(end = 12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFEBECEF))
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFFDCDCDC)){
            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                val amt = amount.toIntOrNull() ?: 0
                val totalBid = if (amt >= MIN_AMOUNT && generatedJodis.isNotEmpty()) amt * generatedJodis.size else 0

                val submitError = when {
                    isOpenSessionClosed -> "Bidding closed for this session"
                    isGameClosed -> "Bidding closed for this session"
                    userId.isEmpty() -> "Please login"
                    generatedJodis.isEmpty() -> "Note:submitted bids will be shown in Jodi page"
                    amt < MIN_AMOUNT -> "Minimum amount ₹$MIN_AMOUNT"
                    totalBid > walletState.balance -> "Insufficient balance"
                    else -> null
                }

                submitError?.let {
                    Text(it, color = Color.Red, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                }

                Button(
                    onClick = {
                        val bidMap = generatedJodis.associate { it.toInt() to amt }
                        viewModel.submitBids(context, marketName, FIREBASE_GAME_TYPE, session = "Open", bidMap, walletViewModel) { success ->
                            if (success) {
                                amount = ""
                                baseJodi = ""
                                generatedJodis = emptyList()
                            }
                        }
                    },
                    enabled = submitError == null && generatedJodis.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),           // enabled color (yellow)
                        disabledContainerColor = Color(0xFF8A8989),  // ← disabled में ये color आएगा (light gray)
                    )
                ) {
                    Text(
                        if (totalBid > 0) "Submit Bid (₹$totalBid)" else "Submit Bid",
                        color = Color.DarkGray, fontSize = 18.sp
                    )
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

//            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFE0E0E0)).padding(10.dp)) {
//                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { expanded = true }) {
//                    Text(selectedType, fontSize = 16.sp, fontWeight = FontWeight.Bold)
//                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
//                }
//
//                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
//                    val options = if (viewModel.isGameClosed(openTime)) listOf("Close") else listOf("Open", "Close")
//                    options.forEach { option ->
//                        DropdownMenuItem(
//                            text = { Text(option) },
//                            onClick = { selectedType = option; expanded = false }
//                        )
//                    }
//                }
//            }

            // Yeh pura Box hata de (dropdown wala)

// Iske jagah yeh laga de:
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE0E0E0))
                    .padding(2.dp)
            ) {
                Text(
                    text = "Session: Open",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(modifier = Modifier.padding(0.dp).background(Color.White)) {
                // ⭐ दोनों TextField को Row में side-by-side रखो ⭐
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Enter Jodi Field
                    OutlinedTextField(
                        value = baseJodi,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) baseJodi = it },
                        label = { Text("Enter Jodi", color = Color.DarkGray) },
                        isError = baseError != null,
                        supportingText = { baseError?.let { Text(it, color = Color.Red) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFABE0F),
                            unfocusedBorderColor = Color.Gray,
                            errorBorderColor = Color.Gray
                        )
                    )

                    // Amount Field
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { if (it.isEmpty() || (it.all { c -> c.isDigit() } && it.length <= 6)) amount = it },
                        label = { Text("Amount") },
                        placeholder = { Text("Min ₹$MIN_AMOUNT") },
                        isError = amountError != null,
                        supportingText = { amountError?.let { Text(it, color = Color.Red) } },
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

// Generate Jodi Button — full width
                Button(
                    onClick = { generatedJodis = generateJodiFamily(baseJodi) },
                    enabled = canGenerate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),
                        disabledContainerColor = Color(0xFF8A8989)
                    )
                ) {
                    Text("Generate Jodi", color = Color.DarkGray, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (generatedJodis.isNotEmpty()) {
                    val amt = amount.toIntOrNull() ?: 0

                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFFABE0F)).padding(vertical = 1.dp, horizontal = 0.dp)
                    ) {
                        Text("Jodi", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Amount", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Session", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Delete", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }

                    val mutableJodis = remember(generatedJodis.hashCode()) {
                        mutableStateListOf<String>().apply { addAll(generatedJodis) }
                    }

                    LazyColumn(modifier = Modifier.weight(1f).background(Color.White),verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        items(mutableJodis, key = { it }) { jodi ->
                            Row(
                                modifier = Modifier.fillMaxWidth().background(Color(0xFFE3F2FD))
                                    .padding(vertical = 0.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(jodi, fontSize = 14.sp, color = Color.Black, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text("  ₹$amt", fontSize = 14.sp, color = Color(0xFFFABE0F), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("Open", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.Black, modifier = Modifier.weight(1f))

                                IconButton(onClick = {
                                    mutableJodis.remove(jodi)
                                    generatedJodis = mutableJodis.toList()
                                }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }

                    val currentTotal = amt * mutableJodis.size
                    Text(
                        "Total Bid Amount: ₹$currentTotal (${mutableJodis.size} Jodi${if (mutableJodis.size != 1) "" else ""})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0A0A),
                        modifier = Modifier.padding(top = 1.dp, bottom = 1.dp)
                    )

                    if (mutableJodis.isEmpty()) generatedJodis = emptyList()
                }
            }
        }
    }
}