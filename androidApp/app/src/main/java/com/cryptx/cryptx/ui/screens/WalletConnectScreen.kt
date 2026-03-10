package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cryptx.cryptx.di.viewmodel.WCState
import com.cryptx.cryptx.di.viewmodel.WalletConnectViewModel
import com.cryptx.cryptx.domain.walletconnect.WCProposal
import com.cryptx.cryptx.domain.walletconnect.WCRequest
import com.cryptx.cryptx.domain.walletconnect.WCSession
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.theme.*

@Composable
fun WalletConnectScreen(
    viewModel: WalletConnectViewModel,
    onBackClick: () -> Unit,
    onScanClick: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "WalletConnect",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onScanClick) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan", tint = TextPrimary)
                }
            }
        )

        if (state.isConnecting) {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary, modifier = Modifier.size(24.dp))
            }
        }

        state.error?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Error.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(error, color = Error, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.dismissError() }) {
                        Text("Dismiss", color = Error, fontSize = 12.sp)
                    }
                }
            }
        }

        // Pending proposal
        state.pendingProposal?.let { proposal ->
            SessionProposalCard(
                proposal = proposal,
                onApprove = { viewModel.approveSession() },
                onReject = { viewModel.rejectSession() },
            )
        }

        // Pending request with PIN dialog
        state.pendingRequest?.let { request ->
            SignRequestCard(
                request = request,
                showPinDialog = state.showPinDialog,
                onApprove = { pin -> viewModel.approveRequest(pin) },
                onReject = { viewModel.rejectRequest() },
            )
        }

        // Active sessions
        if (state.sessions.isEmpty() && state.pendingProposal == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No active sessions", color = TextMuted, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Scan a WalletConnect QR code to connect", color = TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = onScanClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan QR Code")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.sessions.isNotEmpty()) {
                    item {
                        Text(
                            "Active Sessions",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    items(state.sessions, key = { it.topic }) { session ->
                        SessionCard(
                            session = session,
                            onDisconnect = { viewModel.disconnectSession(session.topic) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: WCSession, onDisconnect: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // dApp icon
            if (session.peerIconUrl != null) {
                AsyncImage(
                    model = session.peerIconUrl,
                    contentDescription = session.peerName,
                    modifier = Modifier.size(42.dp).clip(CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        session.peerName.take(1).uppercase(),
                        color = Primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(session.peerName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    session.peerUrl,
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${session.chains.size} chain(s)",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }

            IconButton(onClick = onDisconnect) {
                Icon(Icons.Default.Delete, contentDescription = "Disconnect", tint = Error, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SessionProposalCard(
    proposal: WCProposal,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (proposal.iconUrl != null) {
                    AsyncImage(
                        model = proposal.iconUrl,
                        contentDescription = proposal.name,
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Text("Session Request", color = Primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(proposal.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(proposal.description, color = TextSecondary, fontSize = 13.sp, maxLines = 3)

            Spacer(Modifier.height(8.dp))
            Text("URL: ${proposal.url}", color = TextMuted, fontSize = 12.sp)

            if (proposal.requiredChains.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Chains: ${proposal.requiredChains.joinToString(", ")}", color = TextSecondary, fontSize = 12.sp)
            }
            if (proposal.requiredMethods.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Methods: ${proposal.requiredMethods.joinToString(", ")}", color = TextSecondary, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Error),
                ) { Text("Reject") }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                ) { Text("Approve") }
            }
        }
    }
}

@Composable
private fun SignRequestCard(
    request: WCRequest,
    showPinDialog: Boolean,
    onApprove: (String) -> Unit,
    onReject: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Sign Request", color = Primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))

            when (request) {
                is WCRequest.PersonalSign -> {
                    Text("personal_sign", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("From: ${request.address.take(10)}...${request.address.takeLast(6)}", color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Surface),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            request.message.take(300),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                is WCRequest.EthSignTypedData -> {
                    Text("eth_signTypedData", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("From: ${request.address.take(10)}...${request.address.takeLast(6)}", color = TextSecondary, fontSize = 12.sp)
                }
                is WCRequest.EthSendTransaction -> {
                    Text("eth_sendTransaction", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("To: ${request.to.take(10)}...${request.to.takeLast(6)}", color = TextSecondary, fontSize = 12.sp)
                    if (request.value.isNotEmpty() && request.value != "0x0") {
                        Text("Value: ${request.value}", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                is WCRequest.Unknown -> {
                    Text("Unknown method: ${request.method}", color = Warning, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(16.dp))

            if (showPinDialog) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it },
                    label = { Text("Enter PIN to sign") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = OnSurface.copy(alpha = 0.2f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Error),
                ) { Text("Reject") }

                Button(
                    onClick = { onApprove(pin) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    enabled = pin.length >= 4,
                ) { Text("Sign") }
            }
        }
    }
}
