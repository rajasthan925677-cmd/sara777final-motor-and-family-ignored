
package screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.sara567.R
import com.google.firebase.auth.FirebaseAuth
import viewmodal.WalletViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundScreen(
    navController: NavController,
    walletViewModel: WalletViewModel
) {
    val context = LocalContext.current
    val walletState by walletViewModel.walletState.collectAsState()

    LaunchedEffect(Unit) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            // Load cached balance first
            walletViewModel.loadUserData(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Funds", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Wallet Balance Card — fixed रहेगा (scroll नहीं होगा)
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Wallet Balance",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "₹ ${walletState.balance}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFABE0F)
                        )
                    )
                }
            }

            // 2. Scrollable area — सिर्फ बाकी options scroll होंगे
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),  // बची हुई जगह ले लेगा
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }  // थोड़ा gap

                items(listOf(
                    "Add Fund",
                    "Withdraw Fund",
                    "Bank Details",
                    "Add Fund History",
                    "Withdraw Fund History",
                    "QR Pay History"
                )) { option ->
                    FundOptionRow(navController, getIconForOption(option), null, option) {
                        when (option) {
                            "Add Fund" -> navController.navigate("add_fund")
                            "Withdraw Fund" -> navController.navigate("withdraw_fund")
                            "Bank Details" -> navController.navigate("bank_detail")
                            "Add Fund History" -> navController.navigate("add_history")
                            "Withdraw Fund History" -> navController.navigate("withdraw_history")
                            "QR Pay History" -> navController.navigate("qr_pay_history")
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }  // नीचे extra space
            }
        }
    }
}

@Composable
fun FundOptionRow(
    navController: NavController,
    imageVector: ImageVector? = null,
    painter: Painter? = null,
    text: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.elevatedCardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (imageVector != null) {
                Icon(imageVector, text, tint = Color(0xFFFABE0F), modifier = Modifier.size(32.dp))
            } else if (painter != null) {
                Icon(painter, text, tint = Color(0xFFFABE0F), modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.width(20.dp))
            Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}


@Composable
private fun getIconForOption(option: String): ImageVector? {
    return when (option) {
        "Add Fund" -> Icons.Default.AddCircle
        "Withdraw Fund" -> Icons.Default.CurrencyRupee  // painter यूज़ कर रहे हो
        "Bank Details" -> Icons.Default.AccountBalance
        "Add Fund History" -> Icons.Default.History
        "Withdraw Fund History" -> Icons.Default.DateRange
        "QR Pay History" -> Icons.Default.SystemUpdate
        else -> Icons.Default.AddCard
    }
}