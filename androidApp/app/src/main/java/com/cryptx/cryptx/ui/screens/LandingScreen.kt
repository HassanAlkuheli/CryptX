package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.R
import com.cryptx.cryptx.ui.components.PrimaryButton
import com.cryptx.cryptx.ui.components.SecondaryButton
import com.cryptx.cryptx.ui.theme.*

@Composable
fun LandingScreen(
    onGetStarted: () -> Unit,
    onCreateWallet: () -> Unit = onGetStarted,
    onImportWallet: () -> Unit = onGetStarted
) {
    Box(
        modifier = Modifier.fillMaxSize()
            // Background is handled by parent PatternBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(80.dp))

            // Logo - CryptX with X in Primary color
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Crypt",
                    style = MaterialTheme.typography.displayMedium,
                    color = OnBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp
                )
                Text(
                    text = "X",
                    style = MaterialTheme.typography.displayMedium,
                    color = Primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Landing Image - positioned center-right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.4f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Image(
                    painter = painterResource(id = R.drawable.landingpage_image),
                    contentDescription = "Crypto illustration",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxHeight()
                        .scale(2f)
                        .offset(x = -60.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Text - Left aligned
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.padding(horizontal = 0.dp)
            ) {
                Text(
                    text = "Jump start your",
                    style = MaterialTheme.typography.headlineLarge,
                    color = OnBackground,
                    textAlign = TextAlign.Start
                )
                Text(
                    text = "crypto portfolio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Primary,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Take your investment portfolio to the next level",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Start
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // CTA Buttons
            PrimaryButton(
                text = "Create Wallet",
                onClick = onCreateWallet,
                modifier = Modifier.padding(horizontal = 0.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryButton(
                text = "Import Wallet",
                onClick = onImportWallet,
                modifier = Modifier.padding(horizontal = 0.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}
