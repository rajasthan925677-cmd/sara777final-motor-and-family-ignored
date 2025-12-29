// SPMotorScreen.kt (ULTIMATE FINAL VERSION)

package screens

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
private const val GAME_TYPE = "SP Motor"

// Yeh function file ke top pe rakh do (private allowed hai yahan)
private fun generateSPMotor(base: String): List<String> {
    if (base.length < 4 || base.toSet().size != base.length) return emptyList()

    val digits = base.map { it.toString().toInt() }
    val result = mutableSetOf<String>()

    for (i in digits.indices) {
        for (j in digits.indices) {
            for (k in digits.indices) {
                if (i != j && j != k && i != k) {
                    val combo = listOf(digits[i], digits[j], digits[k]).sorted()
                    val pana = if (combo.contains(0)) {
                        (combo.filter { it != 0 } + 0).joinToString("")
                    } else {
                        combo.joinToString("")
                    }
                    result.add(pana)
                }
            }
        }
    }
    return result.sorted()
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SPMotorScreen(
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

    var baseNumber by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var generatedPanas by remember { mutableStateOf<List<String>>(emptyList()) }

    // Session Dropdown (Same as Single Pana)
//    var expanded by remember { mutableStateOf(false) }
//    var selectedType by remember { mutableStateOf(if (viewModel.isGameClosed(openTime)) "Close" else "Open") }

    var expanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Open") }  // शुरू में Open रखो, auto change होगा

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
            selectedType = "Close"
        }
    }



    val isGameClosed = viewModel.isGameClosed(closeTime)

    // Real-time Errors
    val baseError = when {
        baseNumber.length < 4 -> "Enter 4 digits"
        baseNumber.toSet().size != baseNumber.length -> "No repeated digits allowed"
        else -> null
    }

    val amountError = when {
        amount.isEmpty() -> null
        (amount.toIntOrNull() ?: 0) < MIN_AMOUNT -> "Min amount is ₹$MIN_AMOUNT"
        else -> null
    }

    val canGenerate = baseError == null && amountError == null && amount.isNotEmpty()

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            walletViewModel.loadUserData(context)
            viewModel.loadUserBidsRealtime(context, "Single Pana", marketName)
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
                title = { Text("$marketName - SP Motor", color = Color.DarkGray, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back",tint = Color.DarkGray,)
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
            Column (
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)  // ← Submit button ko upr khinchne ke liye
            ){
                val amt = amount.toIntOrNull() ?: 0
                //val totalBid = if (amt >= MIN_AMOUNT && generatedPanas.isNotEmpty()) amt * generatedPanas.size else 0
                val totalBid = if (amt >= MIN_AMOUNT && generatedPanas.isNotEmpty()) amt * generatedPanas.size else 0
                val submitError = when {
                    isGameClosed -> "Bidding closed for this session"
                    userId.isEmpty() -> "Please login"
                    generatedPanas.isEmpty() -> "Note:submitted bids will be shown in single pana"
                    amt < MIN_AMOUNT -> "Minimum amount ₹$MIN_AMOUNT"
                    totalBid > walletState.balance -> "Insufficient balance"
                    else -> null
                }

                submitError?.let {
                    Text(it, color = Color.Red, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                }

                Button(
                    onClick = {
                        val bidMap = generatedPanas.associate { it.toInt() to amt }
                        viewModel.submitBids(context, marketName, "Single Pana", selectedType, bidMap, walletViewModel) { success ->
                            if (success) {
                                amount = ""
                                baseNumber = ""
                                generatedPanas = emptyList()
                            }
                        }
                    },
                    enabled = submitError == null && generatedPanas.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFABE0F),
                        disabledContainerColor = Color(0xFF8A8989),)

                ) {
                    Text(
                        if (totalBid > 0) "Submit Bid (₹$totalBid)" else "Submit Bid",
                        color = Color.White, fontSize = 18.sp
                    )
                }
            }}
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(Color.White)) {
            Text(
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                modifier = Modifier.fillMaxWidth().height(25.dp).background(Color(0xFFFAF9F9)),
                color = Color(0xFFFABE0F), fontSize = 20.sp, textAlign = TextAlign.Center
            )

            // Session Dropdown
            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFE0E0E0)).padding(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { expanded = true }
                ) {
                    Text(selectedType, fontSize = 16.sp, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.ArrowDropDown,tint = Color.DarkGray, contentDescription = null)
                }

//                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
//                    val options = if (viewModel.isGameClosed(openTime)) listOf("Close") else listOf("Open", "Close")
//                    options.forEach { option ->
//                        DropdownMenuItem(
//                            text = { Text(option) },
//                            onClick = { selectedType = option; expanded = false }
//                        )
//                    }
//                }


                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    if (!isOpenSessionClosed) {  // अगर Open session अभी चल रहा है तो Open option दिखाओ
                        DropdownMenuItem(
                            text = { Text("Open") },
                            onClick = { selectedType = "Open"; expanded = false }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Close") },
                        onClick = { selectedType = "Close"; expanded = false }
                    )
                }
            }

            Column(modifier = Modifier.padding(1.dp)) {
                // Base Number Field
                // Base Number Field (CORRECTED)
                // ⭐ दोनों TextField को Row में side-by-side रखो ⭐
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)  // दोनों के बीच gap
                ) {
                    // Base Number Field
                    OutlinedTextField(
                        value = baseNumber,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 10) {
                                if (input.length > 1 && input.dropLast(1).contains(input.last())) {
                                    return@OutlinedTextField
                                }
                                baseNumber = input
                            }
                        },
                        label = { Text("Enter Number", color = Color.Gray) },
                        isError = baseError != null,
                        supportingText = { baseError?.let { Text(it, color = Color(0xFFFA0F3E)) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),  // बराबर space लेगा
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFABE0F),
                            unfocusedBorderColor = if (baseError != null) Color.Gray else Color.Gray,
                            errorBorderColor = Color.Gray
                        )
                    )

                    // Amount Field
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { newValue ->
                            if (newValue.isEmpty() || (newValue.all { it.isDigit() } && newValue.length <= 6)) {
                                amount = newValue
                            }
                        },
                        label = { Text("Amount") },
                        placeholder = { Text("Min ₹$MIN_AMOUNT") },
                        isError = amountError != null,
                        supportingText = { amountError?.let { Text(it, color = Color.Red) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),  // बराबर space
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFABE0F),
                            unfocusedBorderColor = if (amountError != null) Color.Gray else Color.Gray,
                            errorBorderColor = Color.Gray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))  // Row और Button के बीच gap

// Generate Button — full width
                Button(
                    onClick = {
                        generatedPanas = generateSPMotor(baseNumber)
                    },
                    enabled = canGenerate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),
                        disabledContainerColor = Color(0xFF8A8989),
                    )
                ) {
                    Text("Generate Pana", color = Color.White, fontSize = 18.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (generatedPanas.isNotEmpty()) {
                    val amt = amount.toIntOrNull() ?: 0

                    // Header
//                    Text(
//                        "Your Selected Bids",
//                        fontSize = 18.sp,
//                        fontWeight = FontWeight.Bold,
//                        color = Color(0xFFFABE0F),
//                        modifier = Modifier.padding(vertical = 8.dp)
//                    )

                    // Table Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFABE0F))
                            .padding(vertical = 1.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SP", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Amount", color = Color.White, fontWeight = FontWeight.Bold,  modifier = Modifier.weight(1f))
                        Text("Session", color = Color.White, fontWeight = FontWeight.Bold,  modifier = Modifier.weight(1f))
                        Text("Delete", color = Color.White, fontWeight = FontWeight.Bold,  modifier = Modifier.weight(1f))
                    }

                    // YE LINE SABSE ZAROORI HAI → KEY ADD KIYA
                    val mutablePanas = remember(generatedPanas.hashCode()) {
                        mutableStateListOf<String>().apply {
                            addAll(generatedPanas)
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        items(mutablePanas, key = { it }) { pana ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE3F2FD))
                                    .padding(vertical = 1.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pana, fontSize = 14.sp,color = Color.Black, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f))

                                Text("  ₹$amt", fontSize = 14.sp, color = Color(0xFFFABE0F),
                                    fontWeight = FontWeight.SemiBold,  modifier = Modifier.weight(1f))

                                Text(selectedType, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                    color = Color.Black,  modifier = Modifier.weight(1f))

                                IconButton(onClick = {
                                    mutablePanas.remove(pana)
                                    generatedPanas = mutablePanas.toList()  // Sync with main list
                                }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.DeleteForever, modifier = Modifier.size(25.dp), contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }

                    // Real-time Total
                    val currentTotal = amt * mutablePanas.size
                    Text(
                        "Total Bid Amount: ₹$currentTotal (${mutablePanas.size} Pana${if (mutablePanas.size != 1) "" else ""})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0A0A),
                        modifier = Modifier.padding(top = 0.dp, bottom = 0.dp)
                    )

                    // Agar sab delete ho gaye
                    if (mutablePanas.isEmpty()) {
                        generatedPanas = emptyList()
                    }
                }
            }
        }
    }
}