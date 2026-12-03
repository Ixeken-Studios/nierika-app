package com.ixeken.nierika.feature.viewer.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaOdometerCount
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.domain.model.PlayerSliderStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Capa de superposición para controles inmersivos del visor de fotos y videos.
 * Agrupa la barra de navegación superior con menú vertical M3 morphing y la barra inferior
 * contextual con carrusel de miniaturas heroico. Emplea transiciones espaciales simétricas
 * sin recurrir a desvanecimientos opacos prohibidos.
 */
@Composable
fun MediaViewerControlsOverlay(
    currentItem: MediaItem,
    activeItems: List<MediaItem>,
    pagerState: PagerState,
    operations: MediaViewerOperations,
    areControlsVisible: Boolean,
    isDraggingToDismiss: Boolean,
    isLandscape: Boolean,
    isCompactLandscape: Boolean,
    isLandscapeMode: Boolean,
    isInfoSheetVisible: Boolean,
    isThumbnailCarouselEnabled: Boolean,
    isItemInTrash: Boolean,
    isInVault: Boolean,
    isFavorite: Boolean,
    customAlbums: List<Album>,
    screenWidthDp: Int,
    adaptiveHorizontalPadding: Dp,
    dateLine1: String,
    timeLine2: String,
    compactDateTimeLine: String,
    currentVideoPositionMs: Long,
    onBackClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onRotateClick: () -> Unit,
    onCreateAlbumClick: () -> Unit,
    onAddToAlbumClick: (Album) -> Unit,
    onDeleteClick: () -> Unit,
    onPickMedia: (() -> Unit)?,
    onRestoreFromVaultClick: (() -> Unit)?,
    onInfoClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemoveFromAlbumClick: (() -> Unit)?,
    videoPlaybackState: VideoPlaybackState? = null,
    isVideoMuted: Boolean = false,
    onToggleMute: (Boolean) -> Unit = {},
    onSaveFrameClick: (() -> Unit)? = null,
    onPipClick: (() -> Unit)? = null,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.SQUIGGLY,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onMenuExpandedChanged: (Boolean) -> Unit = {},
    uiMorphProgressProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val coroutineScope = rememberCoroutineScope()
    var isTopMenuExpanded by remember { mutableStateOf(false) }
    var isSubmenuVisible by remember { mutableStateOf(false) }

    // Indicador acumulativo transitorio de saltos ±5s con odometro compartido
    var seekAccumulatedSeconds by remember { mutableIntStateOf(0) }
    var seekIsForward by remember { mutableStateOf(true) }
    var seekPulseTrigger by remember { mutableIntStateOf(0) }
    var displayedSeekSeconds by remember { mutableIntStateOf(5) }
    var displayedSeekForward by remember { mutableStateOf(true) }
    if (seekAccumulatedSeconds > 0) {
        displayedSeekSeconds = seekAccumulatedSeconds
        displayedSeekForward = seekIsForward
    }

    LaunchedEffect(seekPulseTrigger) {
        if (seekPulseTrigger > 0) {
            delay(950L)
            seekAccumulatedSeconds = 0
        }
    }

    LaunchedEffect(currentItem.id) {
        seekAccumulatedSeconds = 0
    }

    LaunchedEffect(isTopMenuExpanded) {
        onMenuExpandedChanged(isTopMenuExpanded)
    }

    Box(modifier = modifier.fillMaxSize()) {
        MediaViewerTopBar(
            isVisible = areControlsVisible,
            isDraggingToDismiss = isDraggingToDismiss,
            isLandscape = isLandscape,
            isCompactLandscape = isCompactLandscape,
            isInfoSheetVisible = isInfoSheetVisible,
            screenWidthDp = screenWidthDp,
            adaptiveHorizontalPadding = adaptiveHorizontalPadding,
            dateLine1 = dateLine1,
            timeLine2 = timeLine2,
            compactDateTimeLine = compactDateTimeLine,
            onBackClick = onBackClick,
            onDateClick = onInfoClick,
            onTimeClick = onInfoClick,
            actionsContent = if (isCompactLandscape) {
                {
                    MediaViewerShareDeleteGroup(
                        onShareClick = { operations.shareMedia(currentItem) },
                        onDeleteClick = onDeleteClick,
                        isItemInTrash = isItemInTrash,
                        isInVault = isInVault,
                        isLandscape = isLandscape
                    )
                    MediaViewerActionsPill(
                        isCompact = false,
                        isLandscape = isLandscape,
                        isItemInTrash = isItemInTrash,
                        isInVault = isInVault,
                        isFavorite = isFavorite,
                        onPickMedia = onPickMedia,
                        onRestoreClick = onRestoreClick,
                        onRestoreFromVaultClick = onRestoreFromVaultClick,
                        onInfoClick = onInfoClick,
                        onEditClick = {
                            onEditClick()
                            operations.launchEditor(currentItem)
                        },
                        onToggleFavorite = onToggleFavorite,
                        onRemoveFromAlbumClick = onRemoveFromAlbumClick
                    )
                }
            } else null,
            menuContent = {
                Box {
                    NierikaPlainTooltipBox(
                        tooltipText = stringResource(R.string.tooltip_more_options)
                    ) {
                        IconButtonWithAnimatedShape(
                            onClick = {
                                if (isTopMenuExpanded) {
                                    isTopMenuExpanded = false
                                } else {
                                    isSubmenuVisible = false
                                    isTopMenuExpanded = true
                                }
                            },
                            buttonSize = if (isLandscape) 40.dp else 48.dp,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = tokens.colors.onSurface,
                            shadowElevation = 4.dp
                        ) {
                            AnimatedContent(
                                targetState = isTopMenuExpanded,
                                transitionSpec = {
                                    scaleIn(animationSpec = motionScheme.fastSpatialSpec()).togetherWith(
                                        scaleOut(animationSpec = motionScheme.fastSpatialSpec())
                                    )
                                },
                                label = "menuIconMorph"
                            ) { expanded ->
                                Icon(
                                    painter = painterResource(if (expanded) NierikaIcons.Close else NierikaIcons.MoreVert),
                                    contentDescription = stringResource(R.string.action_more_options),
                                    tint = tokens.colors.onSurface,
                                    modifier = Modifier.size(if (isLandscape) 20.dp else 24.dp)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = isTopMenuExpanded,
                        onDismissRequest = {
                            isTopMenuExpanded = false
                        },
                        offset = DpOffset(x = 0.dp, y = 12.dp),
                        shape = tokens.shapes.large,
                        containerColor = tokens.colors.surfaceContainerHigh,
                        shadowElevation = 6.dp,
                        modifier = Modifier.width(260.dp)
                    ) {
                        NierikaHorizontalAnimatedContent(
                            targetState = isSubmenuVisible,
                            isForward = { _, target -> target },
                            modifier = Modifier.width(260.dp),
                            label = "verticalMenuSubmenu"
                        ) { inSubmenu ->
                            if (!inSubmenu) {
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = tokens.spacing.inlineGap)) {
                                    if (isItemInTrash) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.menu_restore),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.colors.primary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(NierikaIcons.RestoreFromTrash),
                                                    contentDescription = null,
                                                    tint = tokens.colors.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                isTopMenuExpanded = false
                                                isSubmenuVisible = false
                                                onRestoreClick()
                                            }
                                        )

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp),
                                            color = tokens.colors.outlineVariant
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.menu_copy_to_clipboard),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.FileCopy),
                                                contentDescription = null,
                                                tint = tokens.colors.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            isTopMenuExpanded = false
                                            isSubmenuVisible = false
                                            operations.copyToClipboard(currentItem)
                                        }
                                    )

                                    if (currentItem.isVideo) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.menu_save_frame),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(NierikaIcons.PhotoCamera),
                                                    contentDescription = null,
                                                    tint = tokens.colors.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                isTopMenuExpanded = false
                                                isSubmenuVisible = false
                                                operations.saveVideoFrame(currentItem.uri, currentVideoPositionMs)
                                            }
                                        )

                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(R.string.video_cd_pip),
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        painter = painterResource(NierikaIcons.PictureInPictureAlt),
                                                        contentDescription = null,
                                                        tint = tokens.colors.onSurface,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    isTopMenuExpanded = false
                                                    isSubmenuVisible = false
                                                    operations.enterPip()
                                                }
                                            )
                                        }

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.menu_open_with),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(NierikaIcons.OpenInNew),
                                                    contentDescription = null,
                                                    tint = tokens.colors.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                isTopMenuExpanded = false
                                                isSubmenuVisible = false
                                                operations.openWith(currentItem)
                                            }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.menu_detect_text),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(NierikaIcons.DocumentScanner),
                                                    contentDescription = null,
                                                    tint = tokens.colors.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                isTopMenuExpanded = false
                                                isSubmenuVisible = false
                                                operations.detectTextOcr(currentItem)
                                            }
                                        )

                                        if (!isInVault && !isItemInTrash) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(R.string.menu_set_as_wallpaper),
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        painter = painterResource(NierikaIcons.Wallpaper),
                                                        contentDescription = null,
                                                        tint = tokens.colors.onSurface,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    isTopMenuExpanded = false
                                                    isSubmenuVisible = false
                                                    operations.setAsWallpaper(currentItem)
                                                }
                                            )
                                        }
                                    }

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.menu_duplicate),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.AddToPhotos),
                                                contentDescription = null,
                                                tint = tokens.colors.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            isTopMenuExpanded = false
                                            isSubmenuVisible = false
                                            onDuplicateClick()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.menu_rotate),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.ScreenRotation),
                                                contentDescription = null,
                                                tint = tokens.colors.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            isTopMenuExpanded = false
                                            isSubmenuVisible = false
                                            onRotateClick()
                                        }
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = tokens.spacing.elementGap, horizontal = 12.dp),
                                        color = tokens.colors.outlineVariant
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.menu_add_to),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.colors.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.CreateNewFolder),
                                                contentDescription = null,
                                                tint = tokens.colors.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.KeyboardArrowRight),
                                                contentDescription = null,
                                                tint = tokens.colors.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = { isSubmenuVisible = true }
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = tokens.spacing.inlineGap)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isSubmenuVisible = false }
                                            .padding(horizontal = 12.dp, vertical = tokens.spacing.elementGap),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                                    ) {
                                        Icon(
                                            painter = painterResource(NierikaIcons.ArrowBack),
                                            contentDescription = stringResource(R.string.action_back),
                                            tint = tokens.colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.menu_add_to),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.colors.onSurface
                                        )
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = tokens.spacing.inlineGap, horizontal = 12.dp),
                                        color = tokens.colors.outlineVariant
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.album_form_new_title),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.colors.primary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(NierikaIcons.Add),
                                                contentDescription = null,
                                                tint = tokens.colors.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = {
                                            isTopMenuExpanded = false
                                            onCreateAlbumClick()
                                        }
                                    )

                                    val recentAlbums = customAlbums.take(5)
                                    if (recentAlbums.isNotEmpty()) {
                                        recentAlbums.forEach { album ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = album.name,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = tokens.colors.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        painter = painterResource(NierikaIcons.Folder),
                                                        contentDescription = null,
                                                        tint = tokens.colors.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                },
                                                onClick = {
                                                    isTopMenuExpanded = false
                                                    onAddToAlbumClick(album)
                                                }
                                            )
                                        }
                                    } else {
                                        DropdownMenuItem(
                                            enabled = false,
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.album_no_custom_albums),
                                                    fontSize = 13.sp,
                                                    color = tokens.colors.onSurfaceVariant
                                                )
                                            },
                                            onClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            uiMorphProgressProvider = uiMorphProgressProvider,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Capsula flotante acumulativa de salto de video (±5s, ±10s, ±15s) reutilizando NierikaOdometerCount
        AnimatedVisibility(
            visible = currentItem.isVideo && seekAccumulatedSeconds > 0,
            enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec(), initialScale = 0.72f),
            exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec(), targetScale = 0.72f),
            modifier = Modifier
                .align(if (displayedSeekForward) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = tokens.spacing.sectionGap)
        ) {
            Surface(
                shape = tokens.shapes.pill,
                color = tokens.colors.surfaceContainerHigh,
                contentColor = tokens.colors.primary,
                shadowElevation = 6.dp,
                modifier = Modifier.nierikaPopScale(trigger = seekPulseTrigger, initialScale = 0.86f)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.elementGap
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                ) {
                    val seekStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                    if (!displayedSeekForward) {
                        Icon(
                            painter = painterResource(NierikaIcons.Replay5),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (displayedSeekForward) "+" else "-",
                        color = tokens.colors.primary,
                        style = seekStyle
                    )
                    NierikaOdometerCount(
                        count = displayedSeekSeconds,
                        color = tokens.colors.primary,
                        style = seekStyle
                    )
                    Text(
                        text = "s",
                        color = tokens.colors.primary,
                        style = seekStyle
                    )
                    if (displayedSeekForward) {
                        Icon(
                            painter = painterResource(NierikaIcons.Forward5),
                            contentDescription = null,
                            tint = tokens.colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = areControlsVisible,
            enter = slideInVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                initialOffsetY = { it * 2 }
            ),
            exit = slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                targetOffsetY = { it * 2 }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val progress = uiMorphProgressProvider().coerceIn(0f, 1.15f)
                        translationY = size.height * 1.35f * progress
                    }
                    .navigationBarsPadding()
                    .padding(bottom = if (isLandscape) 4.dp else if (screenWidthDp >= 600) 24.dp else 16.dp)
            ) {
                if (videoPlaybackState != null) {
                    AnimatedVisibility(
                        visible = currentItem.isVideo,
                        enter = slideInVertically(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            initialOffsetY = { it * 2 }
                        ) + expandVertically(
                            animationSpec = motionScheme.fastSpatialSpec()
                        ),
                        exit = slideOutVertically(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            targetOffsetY = { it * 2 }
                        ) + shrinkVertically(
                            animationSpec = motionScheme.fastSpatialSpec()
                        )
                    ) {
                        VideoPlayerControls(
                            isPlaying = videoPlaybackState.isPlaying,
                            currentPositionMs = videoPlaybackState.currentPositionMs,
                            durationMs = videoPlaybackState.durationMs,
                            playbackSpeed = videoPlaybackState.playbackSpeed,
                            isMuted = isVideoMuted,
                            isControlsVisible = areControlsVisible,
                            isLandscape = isLandscape,
                            hasCarousel = isThumbnailCarouselEnabled && !isLandscape && !isLandscapeMode,
                            screenWidthDp = screenWidthDp,
                            onPlayPauseClick = videoPlaybackState.onPlayPauseClick,
                            onSeek = videoPlaybackState.onSeek,
                            onSpeedClick = videoPlaybackState.onSpeedClick,
                            onMuteClick = { onToggleMute(!isVideoMuted) },
                            onSkip5s = { isForward ->
                                if (seekAccumulatedSeconds == 0 || seekIsForward != isForward) {
                                    seekIsForward = isForward
                                    seekAccumulatedSeconds = 5
                                } else {
                                    seekAccumulatedSeconds += 5
                                }
                                seekPulseTrigger++
                                videoPlaybackState.onSkip5s(isForward)
                            },
                            onSaveFrameClick = onSaveFrameClick,
                            onPipClick = onPipClick,
                            onRotateClick = onRotateClick,
                            sliderStyle = sliderStyle,
                            currentPositionProvider = videoPlaybackState.currentPositionProvider,
                            onScrubbingChanged = onScrubbingChanged,
                            onScrubbingDetailChanged = videoPlaybackState.onScrubbingDetailChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (!isCompactLandscape) 8.dp else 0.dp)
                        )
                    }
                }

                if (!isCompactLandscape) {
                    if (isThumbnailCarouselEnabled && !isLandscape && !isLandscapeMode) {
                        MediaThumbnailHeroCarousel(
                            mediaItems = activeItems,
                            pagerState = pagerState,
                            onSelectIndex = { index ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = index,
                                        animationSpec = motionScheme.fastSpatialSpec()
                                    )
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    MediaViewerBottomBar(
                        isLandscape = isLandscape,
                        isCompactLandscape = isCompactLandscape,
                        isItemInTrash = isItemInTrash,
                        isInVault = isInVault,
                        isFavorite = isFavorite,
                        adaptiveHorizontalPadding = adaptiveHorizontalPadding,
                        onShareClick = { operations.shareMedia(currentItem) },
                        onDeleteClick = onDeleteClick,
                        onPickMedia = onPickMedia,
                        onRestoreClick = onRestoreClick,
                        onRestoreFromVaultClick = onRestoreFromVaultClick,
                        onInfoClick = onInfoClick,
                        onEditClick = {
                            onEditClick()
                            operations.launchEditor(currentItem)
                        },
                        onToggleFavorite = onToggleFavorite,
                        onRemoveFromAlbumClick = onRemoveFromAlbumClick
                    )
                }
            }
        }
    }
}
