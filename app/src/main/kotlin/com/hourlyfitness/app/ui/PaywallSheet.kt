package com.hourlyfitness.app.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hourlyfitness.app.billing.BillingUiState
import com.hourlyfitness.app.ui.theme.BrandBackground
import com.hourlyfitness.app.ui.theme.BrandBlue
import com.hourlyfitness.app.ui.theme.BrandSurface
import com.hourlyfitness.app.ui.theme.BrandTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallSheet(
    billingState: BillingUiState,
    onBuyLifetime: (Activity) -> Unit,
    onBuyAnnual: (Activity) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BrandBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
                Text("Upgrade", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.size(48.dp))
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BrandBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("HourlyFitness Pro", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Unlock full customization, workday schedules, and Health Connect sync — 100% private on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = BrandTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BrandSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PaywallFeatureRow(
                        Icons.Rounded.AddBox,
                        "Unlimited Custom Exercises",
                        "Add Pull-ups, Planks (sec), Kettlebell Swings, or any movement."
                    )
                    PaywallFeatureRow(
                        Icons.Rounded.Favorite,
                        "Health Connect Sync",
                        "Sync a clean daily workout with active calories and exercise minutes."
                    )
                    PaywallFeatureRow(
                        Icons.Rounded.CalendarMonth,
                        "Workday & Custom Day Schedules",
                        "Run prompts Monday–Friday only or pick exact active days."
                    )
                    PaywallFeatureRow(
                        Icons.Rounded.FileUpload,
                        "CSV History Export",
                        "Export your complete set log anytime for personal analytics."
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Lifetime Card (BEST VALUE)
            Surface(
                onClick = { activity?.let(onBuyLifetime) },
                shape = RoundedCornerShape(16.dp),
                color = BrandBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Lifetime Pro", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "BEST VALUE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Pay once, own forever · No subscription",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(billingState.lifetimePrice, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("one-time", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Annual Card
            Surface(
                onClick = { activity?.let(onBuyAnnual) },
                shape = RoundedCornerShape(16.dp),
                color = BrandSurface,
                border = BorderStroke(1.5.dp, BrandBlue.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Annual Pro", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                        Text(
                            text = "Billed yearly · Cancel anytime",
                            fontSize = 12.sp,
                            color = BrandTextSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(billingState.annualPrice, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("per year", fontSize = 11.sp, color = BrandTextSecondary)
                    }
                }
            }

            if (billingState.statusMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = billingState.statusMessage,
                    fontSize = 12.sp,
                    color = BrandTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onRestore) {
                Text("Restore Purchases", color = BrandBlue, fontWeight = FontWeight.SemiBold)
            }

            Text(
                text = "Annual subscription renews automatically unless canceled in Google Play Subscriptions before the end of the current period. Lifetime is a single one-time purchase.",
                fontSize = 11.sp,
                color = BrandTextSecondary.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/vicks1981/HourlyFitness-Android/blob/main/docs/privacy-policy.md")
                            )
                        )
                    }
                }
            ) {
                Text("Privacy Policy (100% On-Device)", fontSize = 12.sp, color = BrandTextSecondary)
            }
        }
    }
}

@Composable
private fun PaywallFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
            Text(subtitle, fontSize = 12.sp, color = BrandTextSecondary)
        }
    }
}
