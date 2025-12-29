package screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import firebase.FirebaseAuthHelper
import firebase.SharedPrefHelper
import kotlinx.coroutines.launch
import navigation.Screen
import viewmodal.AuthViewModel

@Composable
fun LoginPage(navController: NavController, viewModel: AuthViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val mobno = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }
    val isError = remember { mutableStateOf(false) }

    val signInState by viewModel.signInState.collectAsState()

    BackHandler {
        (context as? Activity)?.finish()
    }

    LaunchedEffect(signInState.message) {
        signInState.message?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSignInMessage()

            if (signInState.success) {
                coroutineScope.launch {
                    FirebaseAuthHelper().getCurrentUserData { name, mobile ->
                        if (mobile != null && name != null) {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                            SharedPrefHelper.setLoggedIn(context, mobile, uid, name)


                          //  SharedPrefHelper.setLoggedIn(context, mobile, uid, name)
                            FirebaseAuth.getInstance().currentUser?.getIdToken(true) // Force token refresh (optional but good)

                            navController.navigate(Screen.HomePage.route) {
                                popUpTo(Screen.SignInPage.route) { inclusive = true }
                            }
                        } else {
                            Toast.makeText(context, "Error fetching user data", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize().padding(top = 40.dp , bottom = 20.dp)
            .background(Color(0xFFFDFEFF))
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.elevatedCardElevation(7.dp)
            ) {





                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        //.height(150.dp)
                        .wrapContentHeight()
                        .padding(top = 30.dp, bottom = 30.dp, start = 30.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                       // Spacer(modifier = Modifier.width(0.dp))

                        // Yellow Circle (बिल्कुल वैसा ही)
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .background(color = Color(0xFFF7B500), shape = CircleShape)
                        )

                        // Text: Sara777 (तुम्हारी दी हुई exact style में)
                        Row(
                            modifier = Modifier
                                .offset(x = (-55).dp )  // ओवरलैप कराने के लिए
                                .padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            // S बड़ा और ऊपर
                            Text(
                                text = "S",
                                fontSize = 45.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )

                            // ara + उसके ऊपर yellow line
                            Box {
                                Text(
                                    text = "ara",
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )

                                // यही वो yellow line है जो तुम चाहते थे
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(y = 10.dp)
                                        .width(55.dp)
                                        .height(4.dp)
                                        .background(
                                            color = Color(0xFF070707),  // yellow line
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                )
                            }

                            // 777 थोड़ा नीचे और पास में
                            Text(
                                text = "777",
                                fontSize = 45.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.Black,
                                letterSpacing = (-2.5).sp,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .offset(y = 5.dp)  // थोड़ा नीचे
                            )
                        }
                    }
                }
            }








            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.elevatedCardElevation(7.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome To Sara777",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFABE0F)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = mobno.value,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 10) {
                                mobno.value = input
                            }
                            isError.value = mobno.value.length != 10
                        },
                        label = { Text("Mobile Number") },
                        isError = isError.value,
                        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = password.value,
                        onValueChange = { password.value = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (mobno.value.length == 10 && password.value.isNotBlank()) {
                                viewModel.signIn(mobno.value, password.value)
                            } else {
                                Toast.makeText(context, "Enter valid details", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                           // .height(25.dp),
                        .wrapContentHeight(),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFABE0F))
                    ) {
                        Text(
                            text = "Log In",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "OR",
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        fontSize = 19.sp,
                        color = Color.DarkGray,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { navController.navigate("signup") },
                        modifier = Modifier
                            .fillMaxWidth()
                           // .height(25.dp)
                            .wrapContentHeight(),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFABE0F))
                    ) {
                        Text(
                            text = "New User",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    TextButton(onClick = { navController.navigate("forget_password") }) {
                        Text(
                            text = "Forgot Password?",
                            fontSize = 14.sp,
                            color = Color(0xFF5D75E7),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}