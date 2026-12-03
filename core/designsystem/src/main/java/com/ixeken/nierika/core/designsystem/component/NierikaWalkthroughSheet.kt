package com.ixeken.nierika.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.walkthrough.HeroCollections
import com.ixeken.nierika.core.designsystem.component.walkthrough.HeroCustomization
import com.ixeken.nierika.core.designsystem.component.walkthrough.HeroM3Expressive
import com.ixeken.nierika.core.designsystem.component.walkthrough.HeroTimeline
import com.ixeken.nierika.core.designsystem.component.walkthrough.HeroZipArchive
import com.ixeken.nierika.core.designsystem.component.walkthrough.WalkthroughPageData
import com.ixeken.nierika.core.designsystem.component.walkthrough.WalkthroughPageType
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaVerticalAnimatedContent
import kotlinx.coroutines.launch

/**
 * Hoja modal Material 3 Expressive que despliega el recorrido interactivo de 5 paginas
 * destacando las capacidades clave y la personalizacion de Nierika Gallery.
 * Descompuesta en submódulos especializados para optimizar mantenimiento y legibilidad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NierikaWalkthroughSheet(
    onDismissRequest: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val coroutineScope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens

    val pages = listOf(
        WalkthroughPageData(
            badgeRes = R.string.walkthrough_badge_m3,
            titleRes = R.string.walkthrough_title_m3,
            descRes = R.string.walkthrough_desc_m3,
            icon = NierikaIcons.Palette,
            pageType = WalkthroughPageType.M3_EXPRESSIVE
        ),
        WalkthroughPageData(
            badgeRes = R.string.walkthrough_badge_timeline,
            titleRes = R.string.walkthrough_title_timeline,
            descRes = R.string.walkthrough_desc_timeline,
            icon = NierikaIcons.PhotoLibrary,
            pageType = WalkthroughPageType.TIMELINE
        ),
        WalkthroughPageData(
            badgeRes = R.string.walkthrough_badge_collections,
            titleRes = R.string.walkthrough_title_collections,
            descRes = R.string.walkthrough_desc_collections,
            icon = NierikaIcons.CollectionsBookmark,
            pageType = WalkthroughPageType.COLLECTIONS
        ),
        WalkthroughPageData(
            badgeRes = R.string.walkthrough_badge_zip,
            titleRes = R.string.walkthrough_title_zip,
            descRes = R.string.walkthrough_desc_zip,
            icon = NierikaIcons.FolderZip,
            pageType = WalkthroughPageType.ZIP_ARCHIVE
        ),
        WalkthroughPageData(
            badgeRes = R.string.walkthrough_badge_customization,
            titleRes = R.string.walkthrough_title_customization,
            descRes = R.string.walkthrough_desc_customization,
            icon = NierikaIcons.Palette,
            pageType = WalkthroughPageType.CUSTOMIZATION
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val isLastPage = pagerState.currentPage == pages.size - 1

    BackHandler {
        coroutineScope.launch {
            sheetState.hide()
            onDismissRequest()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        shape = tokens.modalSheet.topCorner,
        containerColor = tokens.modalSheet.containerSurface,
        tonalElevation = 6.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = tokens.spacing.screenPadding, bottom = tokens.spacing.elementGap)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(tokens.shapes.pill)
                    .background(tokens.colors.outlineVariant)
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.sectionGap)
                .padding(bottom = tokens.spacing.sectionGap)
        ) {
            // Cabecera con Logo Nierika y boton Saltar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = tokens.spacing.mediumGap),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.nierika_logo),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = tokens.colors.onSurface
                    )
                }

                if (!isLastPage) {
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    page = pages.size - 1,
                                    animationSpec = motionScheme.fastSpatialSpec()
                                )
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.walkthrough_action_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.colors.primary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(tokens.spacing.touchTargetMin))
                }
            }

            // Pager horizontal con las 5 diapositivas
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(364.dp)
            ) { pageIndex ->
                WalkthroughPageContent(
                    data = pages[pageIndex],
                    isActive = pagerState.currentPage == pageIndex,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Indicador de puntos con morphing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { dotIndex ->
                    val isSelected = pagerState.currentPage == dotIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 6.dp,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "dotWidth"
                    )
                    val dotColor = if (isSelected) {
                        tokens.colors.primary
                    } else {
                        tokens.colors.outlineVariant
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = dotWidth, height = 6.dp)
                            .clip(tokens.shapes.pill)
                            .background(dotColor)
                            .clickable {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = dotIndex,
                                        animationSpec = motionScheme.fastSpatialSpec()
                                    )
                                }
                            }
                    )
                }
            }

            // Barra de acciones con acceso directo a Ajustes en la ultima diapositiva
            val showDualActions = isLastPage && onOpenSettings != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = showDualActions,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = motionScheme.fastSpatialSpec()
                    ) + expandHorizontally(
                        expandFrom = Alignment.Start,
                        animationSpec = motionScheme.fastSpatialSpec()
                    ),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = motionScheme.fastSpatialSpec()
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.Start,
                        animationSpec = motionScheme.fastSpatialSpec()
                    ),
                    modifier = Modifier.clipToBounds()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButtonWithAnimatedShape(
                            onClick = {
                                coroutineScope.launch {
                                    sheetState.hide()
                                    onComplete()
                                }
                            },
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.walkthrough_action_explore),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                    }
                }

                ButtonWithAnimatedShape(
                    onClick = {
                        if (isLastPage) {
                            coroutineScope.launch {
                                sheetState.hide()
                                onComplete()
                                onOpenSettings?.invoke()
                            }
                        } else {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = motionScheme.fastSpatialSpec()
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    NierikaVerticalAnimatedContent(
                        targetState = isLastPage,
                        isForward = { _, target -> target },
                        label = "btnTextContent"
                    ) { last ->
                        val labelRes = when {
                            last && onOpenSettings != null -> R.string.walkthrough_action_customize
                            last -> R.string.walkthrough_action_start
                            else -> R.string.walkthrough_action_next
                        }
                        val iconRes = when {
                            last && onOpenSettings != null -> NierikaIcons.Tune
                            last -> NierikaIcons.Check
                            else -> NierikaIcons.ArrowForward
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renderiza el contenedor de cada diapositiva enlazando la ilustracion con sus textos.
 */
@Composable
private fun WalkthroughPageContent(
    data: WalkthroughPageData,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = tokens.shapes.large,
            color = tokens.colors.surfaceContainerHighest,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(tokens.spacing.mediumGap),
                contentAlignment = Alignment.Center
            ) {
                when (data.pageType) {
                    WalkthroughPageType.M3_EXPRESSIVE -> HeroM3Expressive()
                    WalkthroughPageType.TIMELINE -> HeroTimeline()
                    WalkthroughPageType.COLLECTIONS -> HeroCollections()
                    WalkthroughPageType.ZIP_ARCHIVE -> HeroZipArchive()
                    WalkthroughPageType.CUSTOMIZATION -> HeroCustomization(isActive = isActive)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = tokens.spacing.screenPadding, start = 4.dp, end = 4.dp)
        ) {
            Text(
                text = stringResource(data.badgeRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.colors.primary,
                modifier = Modifier.padding(bottom = tokens.spacing.inlineGap)
            )
            Text(
                text = stringResource(data.titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                text = stringResource(data.descRes),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.onSurfaceVariant
            )
        }
    }
}
