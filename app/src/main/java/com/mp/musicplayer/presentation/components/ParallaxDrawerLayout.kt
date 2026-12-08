package com.mp.musicplayer.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Stacks a dark-themed Drawer Menu on the bottom and Main Content on top.
 * Supports interactive horizontal swiping, scaling (to ~85%), rounded corners,
 * and a scrim overlay following finger drag coordinates.
 */
@Composable
fun ParallaxDrawerLayout(
    modifier: Modifier = Modifier,
    drawerContent: @Composable () -> Unit = { DrawerMenu() },
    content: @Composable (onOpenDrawer: () -> Unit) -> Unit = { onOpen -> MainContent(onOpenDrawer = onOpen) }
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

    // Max drawer expansion offset (~75% of screen width)
    val maxOffset = screenWidthPx * 0.75f
    val offsetX = remember { Animatable(0f) }

    val progress = (offsetX.value / maxOffset).coerceIn(0f, 1f)
    val mainContentScale = 1.0f - (progress * 0.15f)
    val mainContentCornerRadiusDp = 28.dp * progress
    val scrimAlpha = 0.45f * progress

    fun openDrawer() {
        coroutineScope.launch {
            offsetX.animateTo(
                targetValue = maxOffset,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioLowBouncy
                )
            )
        }
    }

    fun closeDrawer() {
        coroutineScope.launch {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioLowBouncy
                )
            )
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

        // 2. Top Layer: Main Content Container
        val cardShape = RoundedCornerShape(topStart = mainContentCornerRadiusDp, bottomStart = mainContentCornerRadiusDp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offsetX.value
                    scaleX = mainContentScale
                    scaleY = mainContentScale
                    clip = mainContentCornerRadiusDp.value > 0f
                    shape = cardShape
                    shadowElevation = if (progress > 0.01f) 32.dp.toPx() else 0f
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX.value > maxOffset * 0.40f) {
                                openDrawer()
                            } else {
                                closeDrawer()
                            }
                        },
                        onDragCancel = {
                            closeDrawer()
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            coroutineScope.launch {
                                val newOffset = (offsetX.value + dragAmount).coerceIn(0f, maxOffset)
                                offsetX.snapTo(newOffset)
                            }
                        }
                    )
                }
        ) {
            // Main Content Screen
            content(::openDrawer)

            // Dark Scrim Overlay when drawer is open
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = scrimAlpha))
                        .clickable(enabled = progress > 0.1f) {
                            closeDrawer()
                        }
                )
            }
        }
    }
}

/**
 * Drawer Menu Composable displaying user profile and dummy dark-themed menu items (chat/navigation history).
 */
@Composable
fun DrawerMenu(
    modifier: Modifier = Modifier,
    onMenuItemClick: (String) -> Unit = {}
) {
    val menuItems = remember {
        listOf(
            DrawerMenuItem("Library & Songs", Icons.Rounded.MusicNote),
            DrawerMenuItem("Chat & Discussions", Icons.Rounded.ChatBubbleOutline),
            DrawerMenuItem("User Profile", Icons.Rounded.Person),
            DrawerMenuItem("Settings & Preferences", Icons.Rounded.Settings)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundBlack)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        // User Profile Header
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
                    imageVector = Icons.Rounded.Person,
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
            items(menuItems, key = { it.title }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onMenuItemClick(item.title) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = item.icon,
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
        }
    }
}

private data class DrawerMenuItem(
    val title: String,
    val icon: ImageVector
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
                        imageVector = Icons.Rounded.Menu,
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
                    imageVector = Icons.Rounded.MusicNote,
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
