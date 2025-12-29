package screens


import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
private const val FIREBASE_GAME_TYPE = "Jodi"  // ← Firebase mein yeh save hoga

private val fullRedJodi = listOf("00","11","22","33","44","55","66","77","88","99")
private val halfRedJodi = listOf("05","16","27","38","49","50","61","72","83","94")

enum class RedJodiType { FULL, HALF }

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedJodiScreen(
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

    var selectedType by remember { mutableStateOf(RedJodiType.FULL) }
    val jodiAmounts = remember { mutableStateMapOf<String, String>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentJodiList = if (selectedType == RedJodiType.FULL) fullRedJodi else halfRedJodi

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

    val isGameClosed = viewModel.isGameClosed(closeTime)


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



    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$marketName - Red Jodi", color = Color.DarkGray,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.DarkGray)
                    }
                },
                actions = {
                    Text("₹${walletState.balance}", fontWeight = FontWeight.Bold, fontSize = 20.sp,
                        color = Color.DarkGray, modifier = Modifier.padding(end = 12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFEBECEF))
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFFDCDCDC)){
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 50.dp)  // ← Submit button ko upr khinchne ke liye
            ) {
                val validBids = jodiAmounts
                    .mapNotNull { (jodi, amtStr) -> amtStr.toIntOrNull()?.takeIf { it >= MIN_AMOUNT }?.let { jodi.toInt() to it } }
                val totalBidAmount = validBids.sumOf { it.second }

                errorMessage = when {
                    isOpenSessionClosed -> "Bidding closed for this session"
                    isGameClosed -> "Bidding closed for this session"
                    validBids.isEmpty() && jodiAmounts.isNotEmpty() -> "Minimum bid ₹$MIN_AMOUNT"
                    totalBidAmount > walletState.balance -> "Insufficient balance"
                    else -> null
                }

                errorMessage?.let {
                    Text(it, color = Color.Red, fontWeight = FontWeight.Bold, modifier = Modifier.padding(5.dp))
                }

                Button(
                    onClick = {
                        viewModel.submitBids(
                            context = context,
                            gameId = marketName,
                            gameType = FIREBASE_GAME_TYPE,
                            session = "Open",
                            bidMap = validBids.toMap(),
                            walletViewModel = walletViewModel
                        ) { success ->
                            if (success) jodiAmounts.clear()
                        }
                    },
                    enabled = validBids.isNotEmpty() && errorMessage == null,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFABE0F),           // enabled color (yellow)
                        disabledContainerColor = Color(0xFF8A8989),  // ← disabled में ये color आएगा (light gray)

                    )
                ) {
                    Text(
                        if (totalBidAmount > 0) "Submit Bid (₹$totalBidAmount)" else "Submit Bid",
                        color = Color.White, fontSize = 18.sp
                    )
                }
            }

        }}
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(Color.White)) {
            Text(
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()),
                modifier = Modifier.fillMaxWidth().height(30.dp).background(Color(0xFFFAF9F9)),
                color = Color(0xFFFABE0F), fontSize = 20.sp, textAlign = TextAlign.Center
            )

            // Radial Selector - Full Red / Half Red
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE0E0E0))
                    .padding(0.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedType == RedJodiType.FULL,
                            onClick = { selectedType = RedJodiType.FULL }
                        )
                        Text("Full Red Jodi", color = Color.DarkGray, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedType == RedJodiType.HALF,
                            onClick = { selectedType = RedJodiType.HALF }
                        )
                        Text("Half Red Jodi",color = Color.DarkGray, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // currentJodiList को 2-2 के pairs में divide करो
                val chunkedList = currentJodiList.chunked(2)

                items(chunkedList) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // हर pair में 1 या 2 items हो सकते हैं
                        pair.forEach { jodi ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFABE0F)),
                                elevation = CardDefaults.cardElevation(4.dp),
                                modifier = Modifier.weight(1f).padding(5.dp),  // दोनों cells बराबर width लेंगे
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                      //  .padding(0.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = jodi,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White, modifier = Modifier.weight(0.7f).padding(start = 5.dp)
                                    )

                                    OutlinedTextField(
                                        value = jodiAmounts[jodi] ?: "",
                                        onValueChange = {
                                            if (it.isEmpty() || it.all { c -> c.isDigit() })
                                                jodiAmounts[jodi] = it
                                        },
                                        placeholder = { Text("₹", color = Color.Gray) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                          //  .width(120.dp)
                                            .height(53.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.White,
                                            unfocusedBorderColor = Color.White,
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        // अगर pair में सिर्फ 1 item है (odd number), तो empty space भर दो
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // नीचे extra space
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }

            // Total Amount Display
            val totalAmt = jodiAmounts.values.sumOf { it.toIntOrNull() ?: 0 }
            if (totalAmt > 0) {
                Text(
                    text = "Total Bid Amount: ₹$totalAmt (${jodiAmounts.count { it.value.isNotEmpty() }} Jodi${if (jodiAmounts.count { it.value.isNotEmpty() } > 1) "s" else ""})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1B1B),
                    modifier = Modifier.padding(5.dp)
                )
            }
        }
    }
}