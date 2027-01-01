package com.example.whatsapp.presentation.callscreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import kotlinx.coroutines.delay

@Composable
fun ActiveCallScreen(
    contactName: String,
    isVideo: Boolean,
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val serverOnline by platformViewModel.serverOnline.collectAsState()
    val latestCallSignal by platformViewModel.latestCallSignal.collectAsState()
    var elapsedSec by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(isVideo) }
    var cameraOn by remember { mutableStateOf(isVideo) }

    LaunchedEffect(contactName, isVideo) {
        platformViewModel.sendLiveCallSignal(
            toUserId = contactName,
            kind = "offer",
            data = if (isVideo) "video_offer" else "voice_offer"
        )
        while (true) {
            delay(1000L)
            elapsedSec += 1
        }
    }

    LaunchedEffect(latestCallSignal) {
        val sig = latestCallSignal
        if (sig != null && sig.kind == "end") {
            platformViewModel.clearCallSignal()
            navHostController.popBackStack()
        }
    }

    DisposableEffect(contactName) {
        onDispose {
            platformViewModel.sendLiveCallSignal(
                toUserId = contactName,
                kind = "end",
                data = "hangup"
            )
            platformViewModel.clearCallSignal()
        }
    }

    val timerText = remember(elapsedSec) {
        val m = elapsedSec / 60
        val s = elapsedSec % 60
        "%02d:%02d".format(m, s)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A3229), Color(0xFF0E1B18), Color(0xFF090F0E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Honest WebRTC signaling notice
        Surface(
            color = Color.White.copy(alpha = 0.12f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .align(Alignment.TopCenter)
        ) {
            Text(
                text = if (serverOnline) {
                    if (strings.isRtl) "إشارات المكالمة متصلة عبر خادم ngrok" else "Live call signaling connected via ngrok server"
                } else {
                    strings.webrtcNotice
                },
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        // Caller info
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF147D64)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contactName.take(1).uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = contactName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = if (isVideo) "${strings.videoCall} • $timerText" else "${strings.voiceCall} • $timerText",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }

        // Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CallControlButton(
                icon = if (muted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                label = strings.mute,
                active = muted,
                tag = "call_mute_button",
                onClick = { muted = !muted }
            )
            CallControlButton(
                icon = if (speakerOn) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                label = strings.speaker,
                active = speakerOn,
                tag = "call_speaker_button",
                onClick = { speakerOn = !speakerOn }
            )
            CallControlButton(
                icon = if (cameraOn) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                label = strings.camera,
                active = cameraOn,
                tag = "call_camera_button",
                onClick = { cameraOn = !cameraOn }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        platformViewModel.sendLiveCallSignal(
                            toUserId = contactName,
                            kind = "end",
                            data = "hangup"
                        )
                        platformViewModel.logCall(
                            contactName = contactName,
                            isVideo = isVideo,
                            durationSec = elapsedSec
                        )
                        navHostController.popBackStack()
                    },
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .testTag("call_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CallEnd,
                        contentDescription = strings.endCall,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.endCall,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.16f))
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF0A3229) else Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
