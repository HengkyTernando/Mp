package com.mp.musicplayer.presentation.nowplaying.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mp.musicplayer.R
import com.mp.musicplayer.domain.model.PlaybackProgress
import com.mp.musicplayer.domain.model.RepeatMode
import com.mp.musicplayer.presentation.components.formatTrackDuration
import com.mp.musicplayer.presentation.theme.ActiveCyan
import com.mp.musicplayer.presentation.theme.GlassBorder
import com.mp.musicplayer.presentation.theme.GlassFillElevated
import com.mp.musicplayer.presentation.theme.TextPrimary
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackProgressSection(
    progressFlow: StateFlow<PlaybackProgress>,
    audioSpec: String?,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val playbackProgress by progressFlow.collectAsStateWithLifecycle()
    val currentPositionMs = playbackProgress.currentPositionMs
    val durationMs = playbackProgress.durationMs
    val progress = playbackProgress.progress

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }

    val displayedProgress = if (isDragging) dragProgress else progress
    val displayedPositionMs = if (isDragging && durationMs > 0L) {
        (dragProgress * durationMs).toLong()
    } else {
        currentPositionMs
    }
    val remainingMs = (durationMs - displayedPositionMs).coerceAtLeast(0L)

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = displayedProgress.coerceIn(0f, 1f),
            onValueChange = { fraction ->
                isDragging = true
                dragProgress = fraction
            },
            onValueChangeFinished = {
                if (durationMs > 0L) {
                    onSeekTo((dragProgress * durationMs).toLong())
                }
                isDragging = false
            },
            thumb = { },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(4.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = TextPrimary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTrackDuration(displayedPositionMs),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White.copy(alpha = 0.75f)
            )

            Text(
                text = audioSpec.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Color.White.copy(alpha = 0.50f)
            )

            Text(
                text = "-${formatTrackDuration(remainingMs)}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
fun PlaybackControlsRow(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onToggleShuffle) {
            Icon(
                painter = painterResource(R.drawable.ic_shuffle),
                contentDescription = "Shuffle",
                tint = if (shuffleEnabled) ActiveCyan else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(onClick = onPrevious) {
            Icon(
                painter = painterResource(R.drawable.ic_skip_previous),
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        IconButton(onClick = onTogglePlayPause) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow
                ),
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        IconButton(onClick = onNext) {
            Icon(
                painter = painterResource(R.drawable.ic_skip_next),
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        IconButton(onClick = onCycleRepeat) {
            Icon(
                painter = painterResource(
                    if (repeatMode == RepeatMode.ONE) {
                        R.drawable.ic_repeat_one
                    } else {
                        R.drawable.ic_repeat
                    }
                ),
                contentDescription = "Repeat",
                tint = if (repeatMode != RepeatMode.OFF) ActiveCyan else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeControlRow(
    audioManager: AudioManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volume by remember(audioManager) {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }

    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                volume = (current.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_volume_down),
            contentDescription = "Volume Down",
            tint = Color.White.copy(alpha = 0.60f),
            modifier = Modifier.size(18.dp)
        )

        Slider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = { fraction ->
                volume = fraction
                val targetIndex = (fraction * maxVolume).roundToInt().coerceIn(0, maxVolume)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
            },
            thumb = { },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(3.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                    )
                )
            },
            modifier = Modifier.weight(1f)
        )

        Icon(
            painter = painterResource(R.drawable.ic_volume_up),
            contentDescription = "Volume Up",
            tint = Color.White.copy(alpha = 0.60f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun BottomGlassPanel(
    showLyricsSheet: Boolean,
    deviceName: String,
    onAudioOutputClick: () -> Unit,
    onLyricsToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = remember { RoundedCornerShape(24.dp) }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(180.dp)
                .height(48.dp)
                .clip(pillShape)
                .background(GlassFillElevated)
                .border(width = 1.dp, color = GlassBorder, shape = pillShape)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onAudioOutputClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_headphones),
                        contentDescription = "Audio Output",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onLyricsToggle) {
                    Icon(
                        painter = painterResource(R.drawable.ic_format_quote),
                        contentDescription = "Lyrics",
                        tint = if (showLyricsSheet) ActiveCyan else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Text(
            text = deviceName,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White.copy(alpha = 0.60f)
        )
    }
}

fun resolveOutputDevices(audioManager: AudioManager): List<String> {
    val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val prioritized = mutableListOf<String>()

    fun deviceLabel(device: AudioDeviceInfo): String? {
        val product = device.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        return when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> product ?: "Bluetooth Audio"
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST -> product ?: "Bluetooth LE Audio"
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> product ?: "Wired Headset"
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> product ?: "USB Audio"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
            else -> null
        }
    }

    val external = outputs.filter {
        it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER &&
            it.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
    }.mapNotNull(::deviceLabel)
    prioritized.addAll(external)

    val speaker = outputs.filter { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        .mapNotNull(::deviceLabel)
    prioritized.addAll(speaker)

    return prioritized.distinct().ifEmpty { listOf("Phone Speaker") }
}
