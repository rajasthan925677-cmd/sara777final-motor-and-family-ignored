package screens

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalfSangamScreen(
    navController: NavController,
    marketName: String,
    gameType: String = "Half Sangam",
    openTime: String,
    closeTime: String,
    bidViewModel: BidViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    walletViewModel: WalletViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val userId = SharedPrefHelper.getMobile(context) ?: ""
    val walletState by walletViewModel.walletState.collectAsState()
    val bidState by bidViewModel.bidState.collectAsState()

    // Load user data and bids
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            walletViewModel.loadUserData(context)
            bidViewModel.loadUserBidsRealtime(context, gameType, marketName)
        }
    }

    // Cleanup listener
    DisposableEffect(Unit) {
        onDispose { walletViewModel.stopBalanceListener() }
    }

    // Check if game is closed
    val isGameClosed = bidViewModel.isGameClosed(closeTime)

    var digitInput by remember { mutableStateOf("") }
    var pannaInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("OpenPanna+CloseDigit") }
    var errorMessage by remember { mutableStateOf<String?>(null) }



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




    // Toast for bid submission messages
    LaunchedEffect(bidState.message) {
        bidState.message?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            bidViewModel.resetMessage()
        }
    }

    // Filter bids for current date
    val currentDate = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
    val filteredBids = bidState.bids.filter { bid -> bid.date == currentDate }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "$marketName - $gameType",
                        color = Color.DarkGray,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back" , tint = Color.DarkGray)
                    }
                },
                actions = {
                    Text(
                        text = "₹${walletState.balance}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.DarkGray,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFEBECEF),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },


//        bottomBar = {
//            Column(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .background(Color(0xFFF6F8FC))
//                    .padding(vertical = 8.dp)
//            ) {
//
//                val amount = amountInput.toIntOrNull() ?: 0
//
//                val errorMessage: String? = when {
//                    isOpenSessionClosed -> "Bidding closed for this session"  // ← Open time बीतने पर दोनों types के लिए बंद
//                    userId.isEmpty() -> "Please log in to place bids"
//                    digitInput.isEmpty() || pannaInput.isEmpty() || amountInput.isEmpty() -> "Fill all fields"
//                    digitInput.toIntOrNull() !in 0..9 -> "Invalid Digit (0-9)"
//                    pannaInput.toIntOrNull() !in 100..999 -> "Invalid Panna (100-999)"
//                    amount < 10 -> "Minimum bid ₹10"
//                    amount > walletState.balance -> "Insufficient Balance"
//                    else -> null
//                }
//
//                // Error message UI
//                errorMessage?.let {
//                    Text(
//                        text = it,
//                        color = Color.Red,
//                        fontWeight = FontWeight.Bold,
//                        modifier = Modifier
//                            .padding(horizontal = 16.dp, vertical = 8.dp)
//                            .fillMaxWidth(),
//                        textAlign = TextAlign.Center,
//                        fontSize = 16.sp
//                    )
//                }
//
//                // Submit Button
//                Button(
//                    onClick = {
//                        val digit = digitInput.toInt()
//                        val panna = pannaInput.toInt()
//                        val amt = amountInput.toInt()
//
//                        bidViewModel.submitSangamBids(
//                            context = context,
//                            gameId = marketName,
//                            gameType = gameType,
//                            session = selectedType,
//                            bidMap = mapOf(Pair(digit, panna) to amt),
//                            walletViewModel = walletViewModel
//                        ) { success ->
//                            if (success) {
//                                digitInput = ""
//                                pannaInput = ""
//                                amountInput = ""
//                            }
//                        }
//                    },
//                    enabled = errorMessage == null,
//                    modifier = Modifier.fillMaxWidth().padding(16.dp),
//                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFABE0F))
//                ) {
//                    Text(
//                        text = if (amount > 0) "Submit Bid (₹$amount)" else "Submit Bid",
//                        color = Color.DarkGray,
//                        fontSize = 18.sp
//                    )
//                }
//
//                // Submitted Bids History
//                Text(
//                    "Submitted Bids (Today): ${filteredBids.size}",
//                    fontWeight = FontWeight.Bold,
//                    color = Color.DarkGray,
//                    modifier = Modifier.padding(start = 16.dp, top = 12.dp)
//                )
//                if (filteredBids.isNotEmpty()) {
//                    LazyColumn(
//                        modifier = Modifier.height(150.dp).padding(horizontal = 16.dp),
//                        verticalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        items(filteredBids) { bid ->
//                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))) {
//                                Column(modifier = Modifier.padding(12.dp)) {
//                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
//                                        Text("Type: ${bid.session}")
//                                        Text("₹${bid.bidAmount}", color = Color(0xFFFABE0F), fontWeight = FontWeight.Bold)
//                                    }
//                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
//                                        if (bid.singleDigit != null) Text("Digit: ${bid.singleDigit}")
//                                        if (bid.panaDigit != null) Text("Panna: ${bid.panaDigit}")
//                                        Text(bid.status, color = Color.Gray)
//                                        Text("+₹ ${bid.payoutAmount}", fontWeight = FontWeight.Bold)
//                                    }
//                                }
//                            }
//                        }
//                    }
//                } else {
//                    Text("No bids for today", modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center)
//                }
//            }
        // }



    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding).background(Color.White)
            //  .padding(12.dp)
        ) {

            Text(
                text = currentDate,
                style = MaterialTheme.typography.titleMedium, color = Color(0xFFFABE0F),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    //.padding(bottom = 12.dp)
                    .background(Color(0xFFAFAFAF)),
                textAlign = TextAlign.Center
            )


            // Type Selection
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 5.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F7F8))
            ) {
                Column(modifier = Modifier.padding(1.dp)) {
                    Text("Select Type",color = Color.DarkGray,modifier = Modifier.padding(start = 20.dp),
                        style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedType == "OpenPanna+CloseDigit",
                            onClick = { selectedType = "OpenPanna+CloseDigit" }
                        )
                        Text("Close Digit + Open Pana (A)",color = Color.DarkGray)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedType == "ClosePanna+OpenDigit",
                            onClick = { selectedType = "ClosePanna+OpenDigit" }
                        )
                        Text("Open Digit + Close Pana (B)", color = Color.DarkGray)
                    }
                }
            }

            // Input Section
            ElevatedCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding( start = 8.dp, end = 8.dp, top = 5.dp , bottom = 10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F7F8))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // ⭐ Real-time validation (पहले से है — रखो) ⭐
                    LaunchedEffect(
                        digitInput,
                        pannaInput,
                        amountInput,
                        walletState.balance,
                        isOpenSessionClosed
                    ) {
                        val digit = digitInput.toIntOrNull()
                        val panna = pannaInput.toIntOrNull()
                        val amount = amountInput.toIntOrNull()

                        errorMessage = when {
                            isOpenSessionClosed -> "Bidding closed for this session"
                            userId.isEmpty() -> "Please log in to place bids"
                            digit == null || digit !in 0..9 -> "Enter valid Digit (0-9)"
                            panna == null || panna !in 100..999 -> "Enter valid Pana (100-999)"
                            amount == null || amount < 10 -> "Minimum bid ₹10"
                            amount != null && amount > walletState.balance -> "Insufficient Balance"
                            else -> null
                        }
                    }

                    // ⭐ पहली Row: Digit + Pana (side-by-side) ⭐
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = digitInput,
                            onValueChange = {
                                if (it.all { ch -> ch.isDigit() } && it.length <= 1) digitInput = it
                            },
                            label = { Text("Digit (0-9)") },
                            placeholder = { Text("0-9") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = pannaInput,
                            onValueChange = {
                                if (it.all { ch -> ch.isDigit() } && it.length <= 3) pannaInput = it
                            },
                            label = { Text("Pana") },
                            placeholder = { Text("100-999") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )
                    }

                    // ⭐ दूसरी Row: Amount + Submit Button (side-by-side) ⭐
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) amountInput = it },
                            label = { Text("Amount") },
                            placeholder = { Text("Min ₹10") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp),
                            singleLine = true
                        )

                        Button(
                            onClick = {
                                val digit = digitInput.toIntOrNull()
                                val panna = pannaInput.toIntOrNull()
                                val amount = amountInput.toIntOrNull()



                                bidViewModel.submitSangamBids(
                                    context = context,
                                    gameId = marketName,
                                    gameType = gameType,
                                    session = selectedType,
                                    bidMap = mapOf(Pair(digit!!, panna!!) to amount!!),
                                    walletViewModel = walletViewModel
                                ) { success ->
                                    if (success) {
                                        digitInput = ""
                                        pannaInput = ""
                                        amountInput = ""
                                    }
                                }

                            },
                            enabled = errorMessage == null,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),  // TextField की height से match
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFABE0F),           // enabled color (yellow)
                                disabledContainerColor = Color(0xFF8A8989),
                            )
                        ) {
                            val amountVal = amountInput.toIntOrNull() ?: 0
                            Text(
                                text = when {
                                    isOpenSessionClosed -> "Closed"
                                    amountVal > 0 -> "SUBMIT (₹$amountVal)"
                                    else -> "SUBMIT"
                                },
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Error message
                    errorMessage?.let {
                        Text(
                            text = it,
                            color = Color.Red,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
                // Submitted Bids
            Text(
                text = "Submitted Bids (Today): ${filteredBids.size}",
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 0.dp).background(Color(0xFFAFAFAF)).fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(1.dp))

            if (filteredBids.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth().background(Color(0xFFAFAFAF))
                ) {
                    items(filteredBids, key = { bid -> bid.id }) { bid ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp, horizontal = 5.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Type: ${bid.session}")
                                    Text("₹${bid.bidAmount}", fontWeight = FontWeight.Bold , color = Color(0xFFFABE0F))

                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (bid.singleDigit != null) Text("Digit: ${bid.singleDigit}")
                                    if (bid.panaDigit != null) Text("Pana: ${bid.panaDigit}")
                                    Text(bid.status, color = Color.Gray)
                                    Text("+₹ ${bid.payoutAmount}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "No bids for today",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp), textAlign = TextAlign.Center
                )
            }
        }
    }
}