package com.mp.musicplayer.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mp.musicplayer.R
import com.mp.musicplayer.presentation.theme.ActiveCyan
import com.mp.musicplayer.presentation.theme.BackgroundBlack
import com.mp.musicplayer.presentation.theme.DividerSubtle
import com.mp.musicplayer.presentation.theme.SurfaceDark
import com.mp.musicplayer.presentation.theme.TextPrimary
import com.mp.musicplayer.presentation.theme.TextSecondary
import com.mp.musicplayer.presentation.theme.TextTertiary
import kotlinx.coroutines.launch

/**
 * Reusable Parallax Navigation Drawer Layout in Jetpack Compose.
 *
 * All per-frame translation/scale/corner/scrim transforms are deferred into
 * [graphicsLayer] so horizontal drags and spring animations incur zero recomposition.
 */
@Composable
fun ParallaxDrawerLayout(
    modifier: Modifier = Modifier,
    onOpen: () -> Unit = {},
    onClose: () -> Unit = {},
    drawerContent: @Composable () -> Unit = { DrawerMenu() },
    content: @Composable (onOpenDrawer: () -> Unit) -> Unit = { onOpenDrawer -> MainContent(onOpenDrawer = onOpenDrawer) }
) {
    val coroutineScope = rememberCoroutineScope()
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnClose by rememberUpdatedState(onClose)

    val density = LocalDensity.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val maxOffset = remember(density, screenWidthDp) {
        with(density) { screenWidthDp.dp.toPx() * 0.75f }.coerceAtLeast(1f)
    }
    val offsetX = remember { Animatable(0f) }
    val velocityTracker = remember { VelocityTracker() }
    val drawerCardShape = remember { RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp) }
    val isScrimVisible by remember { derivedStateOf { offsetX.value > 0.5f } }

    val openDrawer = remember(coroutineScope, offsetX, maxOffset) {
        {
            coroutineScope.launch {
                offsetX.animateTo(
                    targetValue = maxOffset,
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioLowBouncy
                    )
                )
                currentOnOpen()
            }
            Unit
        }
    }

    val closeDrawer = remember(coroutineScope, offsetX) {
        {
            coroutineScope.launch {
                offsetX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioLowBouncy
                    )
                )
                currentOnClose()
            }
            Unit
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
    ) {
        // 1. Bottom Layer: Drawer Menu
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 80.dp)
        ) {
            drawerContent()
        }

        // 2. Top Layer: Main Content Container (draw-phase transforms only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val currentOffset = offsetX.value
                    val progress = (currentOffset / maxOffset).coerceIn(0f, 1f)
                    val scale = 1.0f - (progress * 0.15f)
                    translationX = currentOffset
                    scaleX = scale
                    scaleY = scale
                    clip = progress > 0.001f
                    shape = drawerCardShape
                    shadowElevation = if (progress > 0.01f) 32.dp.toPx() else 0f
                }
                .pointerInput(maxOffset) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val completed = horizontalDrag(down.id) { change ->
                            val dragDelta = change.positionChange().x
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val target = (offsetX.value + dragDelta).coerceIn(0f, maxOffset)
                            coroutineScope.launch {
                                offsetX.snapTo(target)
                            }
                        }

                        val velocityX = velocityTracker.calculateVelocity().x
                        if (!completed) {
                            closeDrawer()
                        } else if (velocityX > 450f || (velocityX >= -450f && offsetX.value > maxOffset * 0.40f)) {
                            openDrawer()
                        } else {
                            closeDrawer()
                        }
                    }
                }
        ) {
            content(openDrawer)

            if (isScrimVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val progress = (offsetX.value / maxOffset).coerceIn(0f, 1f)
                            alpha = 0.45f * progress
                        }
                        .background(Color.Black)
                        .clickable { closeDrawer() }
                )
            }
        }
    }
}

/**
 * Drawer Menu Composable displaying user profile and dark-themed menu items.
 */
@Composable
fun DrawerMenu(
    modifier: Modifier = Modifier,
    onMenuItemClick: (String) -> Unit = {}
) {
    val menuItems = remember {
        listOf(
            DrawerMenuItem("Library & Songs", R.drawable.ic_music_note),
            DrawerMenuItem("Chat & Discussions", R.drawable.ic_chat_bubble_outline),
            DrawerMenuItem("User Profile", R.drawable.ic_person),
            DrawerMenuItem("Settings & Preferences", R.drawable.ic_settings)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ActiveCyan.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_person),
                    contentDescription = null,
                    tint = ActiveCyan,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "Offline Music User",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = "user@musicplayer.local",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = DividerSubtle)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "NAVIGATION MENU",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = TextTertiary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(
                items = menuItems,
                key = { it.title },
                contentType = { "drawer_menu_item" }
            ) { item ->
                DrawerMenuRow(
                    item = item,
                    onClick = { onMenuItemClick(item.title) }
                )
            }
        }
    }
}

@Composable
private fun DrawerMenuRow(
    item: DrawerMenuItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(item.iconRes),
            contentDescription = item.title,
            tint = ActiveCyan,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
    }
}

private data class DrawerMenuItem(
    val title: String,
    @DrawableRes val iconRes: Int
)

/**
 * Main Content Composable featuring a TopAppBar with hamburger menu button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .statusBarsPadding()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Main Screen",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = "Open Navigation Drawer",
                        tint = ActiveCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = SurfaceDark
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(R.drawable.ic_music_note),
                    contentDescription = null,
                    tint = ActiveCyan,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Parallax Drawer Demo",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Swipe right from the edge or click the hamburger menu icon at the top left to reveal the parallax navigation drawer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
