package com.junkfood.seal.ui.page.videolist

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.App
import com.junkfood.seal.R
import com.junkfood.seal.database.backup.BackupUtil
import com.junkfood.seal.database.backup.BackupUtil.BackupDestination.Clipboard
import com.junkfood.seal.database.backup.BackupUtil.BackupDestination.File
import com.junkfood.seal.database.backup.BackupUtil.toJsonString
import com.junkfood.seal.database.backup.BackupUtil.toURLListString
import com.junkfood.seal.database.objects.DownloadedVideoInfo
import com.junkfood.seal.player.PlaybackProgress
import com.junkfood.seal.player.PlayerActivity
import com.junkfood.seal.ui.common.AsyncImageImpl
import com.junkfood.seal.ui.common.HapticFeedback.slightHapticFeedback
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.LocalFixedColorRoles
import com.junkfood.seal.ui.common.LocalWindowWidthState
import com.junkfood.seal.ui.common.motion.SealMotion
import com.junkfood.seal.ui.component.CheckBoxItem
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.DismissButton
import com.junkfood.seal.ui.component.SealDialog
import com.junkfood.seal.ui.component.SealSearchBar
import com.junkfood.seal.ui.component.SelectionGroupDefaults
import com.junkfood.seal.ui.component.SelectionGroupItem
import com.junkfood.seal.ui.component.SelectionGroupRow
import com.junkfood.seal.ui.component.VideoFilterChip
import com.junkfood.seal.ui.svg.DynamicColorImageVectors
import com.junkfood.seal.ui.svg.drawablevectors.videoSteaming
import com.junkfood.seal.util.AUDIO_REGEX
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.ToastUtil
import com.junkfood.seal.util.toDurationText
import com.junkfood.seal.util.toFileSizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel

fun DownloadedVideoInfo.filterByType(
    videoFilter: Boolean = false,
    audioFilter: Boolean = true,
): Boolean {
    return if (!(videoFilter || audioFilter)) true
    else if (audioFilter) this.videoPath.contains(Regex(AUDIO_REGEX, RegexOption.IGNORE_CASE))
    else !this.videoPath.contains(Regex(AUDIO_REGEX, RegexOption.IGNORE_CASE))
}

fun DownloadedVideoInfo.filterSort(
    viewState: VideoListViewModel.VideoListViewState,
    filterSet: Set<String>,
): Boolean {
    return filterByType(videoFilter = viewState.videoFilter, audioFilter = viewState.audioFilter) &&
        filterByExtractor(filterSet.elementAtOrNull(viewState.activeFilterIndex))
}

fun DownloadedVideoInfo.filterByExtractor(extractor: String?): Boolean {
    return extractor.isNullOrEmpty() || (this.extractor == extractor)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VideoListPage(
    viewModel: VideoListViewModel = koinViewModel(),
    onMenuOpen: () -> Unit = {},
    onNavigateBack: () -> Unit,
) {
    val viewState by viewModel.stateFlow.collectAsStateWithLifecycle()
    val fullVideoList by viewModel.videoListFlow.collectAsStateWithLifecycle(emptyList())
    val searchedVideoList by
        viewModel.searchedVideoListFlow.collectAsStateWithLifecycle(emptyList())

    val videoList = if (viewState.isSearching) searchedVideoList else fullVideoList
    val filterSet by viewModel.filterSetFlow.collectAsState(mutableSetOf())
    val fileSizeMap by
        viewModel.fileSizeMapFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val progressMap by
        viewModel.progressMapFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val sidecarInfoMap by
        viewModel.sidecarInfoMapFlow.collectAsStateWithLifecycle(initialValue = emptyMap())

    val scope = rememberCoroutineScope()
    val softKeyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val windowWidthSizeClass = LocalWindowWidthState.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hostState = remember { SnackbarHostState() }

    var currentVideoInfo by remember { mutableStateOf(DownloadedVideoInfo()) }
    var isSelectEnabled by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var showRemoveMultipleItemsDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }

    val lazyGridState = rememberLazyGridState()
    val selectedItemIds = remember(videoList, viewState) { mutableStateListOf<Int>() }

    LaunchedEffect(isSelectEnabled) {
        if (!isSelectEnabled) {
            delay(200)
            selectedItemIds.clear()
        }
    }

    val filteredList by
        remember(videoList, viewState, filterSet) {
            derivedStateOf { videoList.filter { it.filterSort(viewState, filterSet) } }
        }

    val selectedVideoCount =
        remember(selectedItemIds.size, videoList) {
            mutableIntStateOf(
                videoList.count { info ->
                    selectedItemIds.contains(info.id) &&
                        info.filterByType(videoFilter = true, audioFilter = false)
                }
            )
        }
    val selectedAudioCount =
        remember(selectedItemIds.size, videoList) {
            mutableIntStateOf(
                videoList.count { info ->
                    selectedItemIds.contains(info.id) &&
                        info.filterByType(videoFilter = false, audioFilter = true)
                }
            )
        }

    val selectedFileSizeSum by
        remember(selectedItemIds.size, fileSizeMap) {
            derivedStateOf {
                selectedItemIds.fold(0L) { acc: Long, id: Int ->
                    acc + fileSizeMap.getOrElse(id) { 0L }
                }
            }
        }

    val checkBoxState by
        remember(selectedItemIds.size, filteredList.size) {
            derivedStateOf {
                if (selectedItemIds.isEmpty()) ToggleableState.Off
                else if (
                    selectedItemIds.size == filteredList.size && filteredList.isNotEmpty()
                )
                    ToggleableState.On
                else ToggleableState.Indeterminate
            }
        }

    BackHandler(isSelectEnabled || viewState.isSearching) {
        if (isSelectEnabled) {
            isSelectEnabled = false
        } else {
            viewModel.toggleSearch(false)
        }
    }

    LaunchedEffect(sheetState.targetValue, isSelectEnabled) {
        if (showBottomSheet || isSelectEnabled) {
            softKeyboardController?.hide()
        }
    }

    fun playInBuiltInPlayer(info: DownloadedVideoInfo, isFileAvailable: Boolean) {
        if (!isFileAvailable) {
            ToastUtil.makeToast(R.string.file_unavailable)
            return
        }
        PlayerActivity.launch(
            context = context,
            mediaPath = info.videoPath,
            title = info.videoTitle,
            author = info.videoAuthor,
            thumbnailUrl = info.thumbnailUrl,
        )
    }

    fun openInExternalPlayer(info: DownloadedVideoInfo) {
        FileUtil.openFile(path = info.videoPath) {
            ToastUtil.makeToast(R.string.file_unavailable)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            AnimatedVisibility(
                isSelectEnabled,
                enter = SealMotion.expressiveBottomBarEnter(),
                exit = SealMotion.expressiveBottomBarExit(),
            ) {
                Box(
                    modifier =
                        Modifier.fillMaxWidth().padding(bottom = 16.dp).navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    HorizontalFloatingToolbar(
                        expanded = true,
                        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                    ) {
                        val selectAllText = stringResource(R.string.select_all)
                        TriStateCheckbox(
                            modifier =
                                Modifier.semantics { this.contentDescription = selectAllText },
                            state = checkBoxState,
                            onClick = {
                                view.slightHapticFeedback()
                                when (checkBoxState) {
                                    ToggleableState.On -> selectedItemIds.clear()
                                    else -> {
                                        for (item in filteredList) {
                                            if (!selectedItemIds.contains(item.id)) {
                                                selectedItemIds.add(item.id)
                                            }
                                        }
                                    }
                                }
                            },
                        )
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            text =
                                stringResource(R.string.multiselect_item_count)
                                    .format(selectedVideoCount.intValue, selectedAudioCount.intValue),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        IconButton(
                            onClick = {
                                view.slightHapticFeedback()
                                showRemoveMultipleItemsDialog = true
                            },
                            enabled = selectedItemIds.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(id = R.string.remove),
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = hostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Header matching DownloadPageV2
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (windowWidthSizeClass != WindowWidthSizeClass.Expanded) {
                    IconButton(onClick = onMenuOpen) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = stringResource(R.string.show_navigation_drawer),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(R.string.media_library),
                    style =
                        if (windowWidthSizeClass == WindowWidthSizeClass.Expanded)
                            MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Medium
                            )
                        else
                            MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                    modifier = Modifier.weight(1f),
                )
                if (fullVideoList.isNotEmpty()) {
                    IconToggleButton(
                        onCheckedChange = {
                            view.slightHapticFeedback()
                            viewModel.toggleSearch(it)
                            if (it) {
                                scope.launch {
                                    delay(50)
                                    lazyGridState.animateScrollToItem(0)
                                }
                            }
                        },
                        checked = viewState.isSearching,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.search),
                        )
                    }
                }
                var headerMenuExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    IconButton(onClick = { headerMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(id = R.string.show_more_actions),
                        )
                    }
                    DropdownMenu(
                        expanded = headerMenuExpanded,
                        onDismissRequest = { headerMenuExpanded = false },
                    ) {
                        if (filteredList.isNotEmpty()) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                                        contentDescription = null,
                                    )
                                },
                                text = { Text(stringResource(id = R.string.export_backup)) },
                                onClick = {
                                    showExportDialog = true
                                    headerMenuExpanded = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(imageVector = Icons.Outlined.Restore, contentDescription = null)
                            },
                            text = { Text(stringResource(id = R.string.import_backup)) },
                            onClick = {
                                showImportDialog = true
                                headerMenuExpanded = false
                            },
                        )
                    }
                }
            }

            if (fullVideoList.isNotEmpty()) {
                // M3E SelectionGroupRow matching DownloadPageV2
                SelectionGroupRow(
                    modifier =
                        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp)
                ) {
                    val allSelected = !viewState.videoFilter && !viewState.audioFilter
                    SelectionGroupItem(
                        colors =
                            SelectionGroupDefaults.colors(
                                activeContainerColor = LocalFixedColorRoles.current.tertiaryFixed,
                                activeContentColor = LocalFixedColorRoles.current.onTertiaryFixed,
                            ),
                        selected = allSelected,
                        onClick = {
                            if (viewState.videoFilter) viewModel.clickVideoFilter()
                            if (viewState.audioFilter) viewModel.clickAudioFilter()
                        },
                    ) {
                        Text(stringResource(R.string.all))
                    }
                    SelectionGroupItem(
                        colors =
                            SelectionGroupDefaults.colors(
                                activeContainerColor = LocalFixedColorRoles.current.tertiaryFixed,
                                activeContentColor = LocalFixedColorRoles.current.onTertiaryFixed,
                            ),
                        selected = viewState.videoFilter,
                        onClick = { viewModel.clickVideoFilter() },
                    ) {
                        Text(stringResource(R.string.video))
                    }
                    SelectionGroupItem(
                        colors =
                            SelectionGroupDefaults.colors(
                                activeContainerColor = LocalFixedColorRoles.current.tertiaryFixed,
                                activeContentColor = LocalFixedColorRoles.current.onTertiaryFixed,
                            ),
                        selected = viewState.audioFilter,
                        onClick = { viewModel.clickAudioFilter() },
                    ) {
                        Text(stringResource(R.string.audio))
                    }
                }

                if (filterSet.size > 1) {
                    Row(
                        modifier =
                            Modifier.horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        filterSet.forEachIndexed { index, extractor ->
                            VideoFilterChip(
                                selected = viewState.activeFilterIndex == index,
                                onClick = { viewModel.clickExtractorFilter(index) },
                                label = extractor,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = viewState.isSearching,
                    enter = SealMotion.expressiveExpandEnter(),
                    exit = SealMotion.expressiveShrinkExit(),
                ) {
                    SealSearchBar(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        text = viewState.searchText,
                        placeholderText = stringResource(R.string.search_in_downloads),
                        onValueChange = viewModel::updateSearchText,
                    )
                }

                Spacer(Modifier.height(4.dp))
            }

            AnimatedVisibility(
                visible = fullVideoList.isEmpty(),
                enter = SealMotion.expressiveFadeScaleEnter(),
                exit = SealMotion.expressiveFadeScaleExit(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val painter =
                        rememberVectorPainter(image = DynamicColorImageVectors.videoSteaming())
                    Column(
                        modifier = Modifier.align(Alignment.Center).widthIn(max = 360.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = null,
                            modifier =
                                Modifier.padding(vertical = 20.dp)
                                    .fillMaxWidth(0.5f)
                                    .widthIn(max = 240.dp),
                        )
                        Text(
                            text = stringResource(R.string.no_downloaded_media),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (fullVideoList.isNotEmpty()) {
                LazyVerticalGrid(
                    modifier = Modifier.fillMaxSize(),
                    state = lazyGridState,
                    columns = GridCells.Adaptive(240.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 80.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (filteredList.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val videoCount =
                                filteredList.count {
                                    it.filterByType(videoFilter = true, audioFilter = false)
                                }
                            MediaLibrarySubHeader(
                                videoCount = videoCount,
                                audioCount = filteredList.size - videoCount,
                                isGridView = isGridView,
                                onToggleView = { isGridView = !isGridView },
                            )
                        }
                    }

                    if (isGridView) {
                        items(items = filteredList, key = { it.id }) { info ->
                            val fileSize = fileSizeMap.getOrElse(info.id) { 0L }
                            val isFileAvailable = fileSize > 0L
                            val progress = progressMap[info.videoPath]
                            val sidecar = sidecarInfoMap[info.id]
                            MediaLibraryCard(
                                modifier =
                                    Modifier.animateItem(
                                            fadeInSpec = SealMotion.effectsDefault(),
                                            placementSpec = SealMotion.spatialDefault(),
                                            fadeOutSpec = SealMotion.effectsFast(),
                                        )
                                        .padding(bottom = 20.dp),
                                info = info,
                                fileSize = fileSize,
                                progress = progress,
                                hasDanmaku = sidecar?.hasDanmaku == true,
                                hasSubtitles = sidecar?.hasSubtitles == true,
                                isSelectEnabled = isSelectEnabled,
                                isSelected = selectedItemIds.contains(info.id),
                                onClick = {
                                    if (isSelectEnabled) {
                                        if (selectedItemIds.contains(info.id))
                                            selectedItemIds.remove(info.id)
                                        else selectedItemIds.add(info.id)
                                    } else {
                                        playInBuiltInPlayer(info, isFileAvailable)
                                    }
                                },
                                onLongClick = {
                                    view.slightHapticFeedback()
                                    isSelectEnabled = true
                                    if (!selectedItemIds.contains(info.id)) {
                                        selectedItemIds.add(info.id)
                                    }
                                },
                                onPlayBuiltin = { playInBuiltInPlayer(info, isFileAvailable) },
                                onOpenExternal = { openInExternalPlayer(info) },
                                onShare = {
                                    val shareTitle = context.resources.getString(R.string.share)
                                    FileUtil.createIntentForSharingFile(info.videoPath)
                                        ?.runCatching {
                                            context.startActivity(
                                                Intent.createChooser(this, shareTitle)
                                            )
                                        }
                                },
                                onCopyLink = {
                                    clipboardManager.setText(AnnotatedString(info.videoUrl))
                                    ToastUtil.makeToast(R.string.link_copied)
                                },
                                onShowDetails = {
                                    currentVideoInfo = info
                                    scope.launch {
                                        showBottomSheet = true
                                        delay(50)
                                        sheetState.show()
                                    }
                                },
                                onRedownload = {
                                    context.startActivity(
                                        Intent().apply {
                                            action = Intent.ACTION_SEND
                                            setPackage(context.packageName)
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, info.videoUrl)
                                        }
                                    )
                                },
                                onRemove = {
                                    currentVideoInfo = info
                                    showRemoveDialog = true
                                },
                            )
                        }
                    } else {
                        items(
                            items = filteredList,
                            key = { it.id },
                            span = { GridItemSpan(maxLineSpan) },
                        ) { info ->
                            val fileSize = fileSizeMap.getOrElse(info.id) { 0L }
                            val isFileAvailable = fileSize > 0L
                            val progress = progressMap[info.videoPath]
                            val sidecar = sidecarInfoMap[info.id]
                            MediaLibraryListItem(
                                modifier =
                                    Modifier.animateItem(
                                            fadeInSpec = SealMotion.effectsDefault(),
                                            placementSpec = SealMotion.spatialDefault(),
                                            fadeOutSpec = SealMotion.effectsFast(),
                                        )
                                        .padding(bottom = 14.dp),
                                info = info,
                                fileSize = fileSize,
                                progress = progress,
                                hasDanmaku = sidecar?.hasDanmaku == true,
                                hasSubtitles = sidecar?.hasSubtitles == true,
                                isSelectEnabled = isSelectEnabled,
                                isSelected = selectedItemIds.contains(info.id),
                                onClick = {
                                    if (isSelectEnabled) {
                                        if (selectedItemIds.contains(info.id))
                                            selectedItemIds.remove(info.id)
                                        else selectedItemIds.add(info.id)
                                    } else {
                                        playInBuiltInPlayer(info, isFileAvailable)
                                    }
                                },
                                onLongClick = {
                                    view.slightHapticFeedback()
                                    isSelectEnabled = true
                                    if (!selectedItemIds.contains(info.id)) {
                                        selectedItemIds.add(info.id)
                                    }
                                },
                                onPlayBuiltin = { playInBuiltInPlayer(info, isFileAvailable) },
                                onOpenExternal = { openInExternalPlayer(info) },
                                onShare = {
                                    val shareTitle = context.resources.getString(R.string.share)
                                    FileUtil.createIntentForSharingFile(info.videoPath)
                                        ?.runCatching {
                                            context.startActivity(
                                                Intent.createChooser(this, shareTitle)
                                            )
                                        }
                                },
                                onCopyLink = {
                                    clipboardManager.setText(AnnotatedString(info.videoUrl))
                                    ToastUtil.makeToast(R.string.link_copied)
                                },
                                onShowDetails = {
                                    currentVideoInfo = info
                                    scope.launch {
                                        showBottomSheet = true
                                        delay(50)
                                        sheetState.show()
                                    }
                                },
                                onRedownload = {
                                    context.startActivity(
                                        Intent().apply {
                                            action = Intent.ACTION_SEND
                                            setPackage(context.packageName)
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, info.videoUrl)
                                        }
                                    )
                                },
                                onRemove = {
                                    currentVideoInfo = info
                                    showRemoveDialog = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBottomSheet) {
        val isFileAvailable = (fileSizeMap[currentVideoInfo.id] ?: 0L) != 0L
        VideoDetailDrawer(
            sheetState = sheetState,
            info = currentVideoInfo,
            isFileAvailable = isFileAvailable,
            onDismissRequest = {
                scope.launch { sheetState.hide() }.invokeOnCompletion { showBottomSheet = false }
            },
            onDelete = { showRemoveDialog = true },
        )
    }

    var deleteFile by remember { mutableStateOf(false) }

    if (showRemoveDialog) {
        RemoveItemDialog(
            info = currentVideoInfo,
            deleteFile = deleteFile,
            onDeleteFileToggled = { deleteFile = it },
            onRemoveConfirm = {
                viewModel.deleteDownloadHistory(listOf(currentVideoInfo), deleteFile = deleteFile)
            },
            onDismissRequest = { showRemoveDialog = false },
        )
    }

    if (showRemoveMultipleItemsDialog) {
        SealDialog(
            onDismissRequest = { showRemoveMultipleItemsDialog = false },
            icon = { Icon(Icons.Outlined.DeleteSweep, null) },
            title = { Text(stringResource(R.string.delete_info)) },
            text = {
                Column {
                    Text(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        text =
                            stringResource(R.string.delete_multiple_items_msg)
                                .format(selectedItemIds.size),
                    )
                    CheckBoxItem(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        text =
                            stringResource(R.string.delete_file) +
                                " (${selectedFileSizeSum.toFileSizeText()})",
                        checked = deleteFile,
                    ) {
                        deleteFile = !deleteFile
                    }
                }
            },
            confirmButton = {
                ConfirmButton {
                    viewModel.deleteDownloadHistory(
                        infoList = videoList.filter { selectedItemIds.contains(it.id) },
                        deleteFile = deleteFile,
                    )
                    showRemoveMultipleItemsDialog = false
                    isSelectEnabled = false
                }
            },
            dismissButton = { DismissButton { showRemoveMultipleItemsDialog = false } },
        )
    }

    var backupString by remember { mutableStateOf("") }

    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/plain")
        ) { uri ->
            uri?.let {
                scope.launch(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(backupString.toByteArray())
                    }
                    withContext(Dispatchers.Main) { showExportDialog = false }
                }
            }
        }

    if (showExportDialog) {
        val list =
            if (selectedItemIds.isNotEmpty()) {
                videoList.filter { selectedItemIds.contains(it.id) }
            } else {
                filteredList
            }

        ExportDialog(onDismissRequest = { showExportDialog = false }, itemCount = list.size) {
            type,
            destination ->
            list.backupToString(type).let {
                when (destination) {
                    Clipboard -> clipboardManager.setText(AnnotatedString(it))
                    File -> {
                        backupString = it
                        exportLauncher.launch(
                            BackupUtil.getDownloadHistoryExportFilename(context = context)
                        )
                    }
                }
                view.slightHapticFeedback()
                showExportDialog = false
            }
        }
    }

    val importLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                viewModel.importBackupFromUri(context, uri) {
                    viewModel.showImportedSnackbar(hostState, context, it)
                }
            }
        }

    if (showImportDialog) {
        ImportDialog(onDismissRequest = { showImportDialog = false }) { destination ->
            scope.launch {
                when (destination) {
                    Clipboard -> {
                        clipboardManager.getText()?.text?.let { str ->
                            viewModel.importBackupFromText(str) {
                                viewModel.showImportedSnackbar(hostState, context, it)
                            }
                        }
                    }
                    File -> importLauncher.launch("text/plain")
                }
            }
            view.slightHapticFeedback()
            showImportDialog = false
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MediaLibrarySubHeader(
    videoCount: Int,
    audioCount: Int,
    isGridView: Boolean,
    onToggleView: () -> Unit,
) {
    val containerColor =
        MaterialTheme.colorScheme.run {
            if (LocalDarkTheme.current.isDarkTheme()) surfaceContainer else surfaceContainerLowest
        }
    val text = buildString {
        if (videoCount > 0) {
            append(pluralStringResource(R.plurals.video_count, videoCount).format(videoCount))
            if (audioCount > 0) append(", ")
        }
        if (audioCount > 0) {
            append(pluralStringResource(R.plurals.audio_count, audioCount).format(audioCount))
        }
    }

    Row(
        modifier = Modifier.padding(top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.weight(1f))
        FilledIconButton(
            onClick = onToggleView,
            modifier = Modifier.size(40.dp),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor),
        ) {
            AnimatedContent(
                targetState = isGridView,
                transitionSpec = { SealMotion.expressiveIconTransform() },
                label = "libraryToggleView",
            ) { grid ->
                Icon(
                    imageVector =
                        if (grid) Icons.AutoMirrored.Outlined.List else Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.media_library),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaLibraryCard(
    modifier: Modifier = Modifier,
    info: DownloadedVideoInfo,
    fileSize: Long,
    progress: PlaybackProgress?,
    hasDanmaku: Boolean,
    hasSubtitles: Boolean,
    isSelectEnabled: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayBuiltin: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onShowDetails: () -> Unit,
    onRedownload: () -> Unit,
    onRemove: () -> Unit,
) {
    val baseContainerColor =
        MaterialTheme.colorScheme.run {
            if (LocalDarkTheme.current.isDarkTheme()) surfaceContainer else surfaceContainerLowest
        }
    val containerColor by
        animateColorAsState(
            targetValue =
                if (isSelectEnabled && isSelected) MaterialTheme.colorScheme.secondaryContainer
                else baseContainerColor,
            animationSpec = SealMotion.effectsFast(),
            label = "cardColor",
        )
    val borderWidth by
        animateDpAsState(
            targetValue = if (isSelectEnabled && isSelected) 2.dp else 0.dp,
            animationSpec = SealMotion.spatialFast(),
            label = "cardBorder",
        )
    val isFileAvailable = fileSize > 0L
    val isAudio = info.videoPath.contains(Regex(AUDIO_REGEX, RegexOption.IGNORE_CASE))
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        border =
            if (borderWidth > 0.dp) BorderStroke(borderWidth, MaterialTheme.colorScheme.primary)
            else null,
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                if (info.thumbnailUrl.isNotBlank()) {
                    AsyncImageImpl(
                        model = info.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier =
                            Modifier.fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isAudio) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Capability / status badges
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!isFileAvailable) {
                        BadgeChip(
                            text = stringResource(R.string.unavailable),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    if (hasDanmaku) {
                        BadgeChip(text = stringResource(R.string.danmaku))
                    }
                    if (hasSubtitles) {
                        BadgeChip(text = "CC")
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isSelectEnabled,
                    enter = SealMotion.expressiveFadeScaleEnter(0.8f),
                    exit = SealMotion.expressiveFadeScaleExit(0.8f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = null,
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isSelectEnabled && isFileAvailable,
                    enter = SealMotion.expressiveFadeScaleEnter(0.8f),
                    exit = SealMotion.expressiveFadeScaleExit(0.8f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    FilledIconButton(
                        onClick = onPlayBuiltin,
                        modifier = Modifier.size(56.dp),
                        colors =
                            IconButtonDefaults.filledIconButtonColors(
                                containerColor =
                                    LocalFixedColorRoles.current.onSecondaryFixed.copy(alpha = 0.72f),
                                contentColor = LocalFixedColorRoles.current.secondaryFixed,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.play_in_builtin_player),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // File size & duration pill
                val durationLabel =
                    progress?.durationMs?.takeIf { it > 0L }?.let {
                        "  ${(it / 1000L).toInt().toDurationText()}"
                    } ?: ""
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text =
                            if (isFileAvailable) "${fileSize.toFileSizeText()}$durationLabel"
                            else stringResource(R.string.unavailable),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }

                // Watched progress bar overlay
                val animatedFraction by
                    animateFloatAsState(
                        targetValue = progress?.progressFraction ?: 0f,
                        animationSpec = SealMotion.spatialDefault(),
                        label = "cardWatchedProgress",
                    )
                if (animatedFraction > 0.01f) {
                    Box(
                        modifier =
                            Modifier.align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier =
                                Modifier.fillMaxHeight()
                                    .fillMaxWidth(animatedFraction)
                                    .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = info.videoTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (info.videoAuthor.isNotBlank() && info.videoAuthor != "null") {
                        Text(
                            text = info.videoAuthor,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                if (!isSelectEnabled) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.show_more_actions),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        MediaItemActionMenu(
                            expanded = menuExpanded,
                            isFileAvailable = isFileAvailable,
                            onDismissRequest = { menuExpanded = false },
                            onPlayBuiltin = onPlayBuiltin,
                            onOpenExternal = onOpenExternal,
                            onShare = onShare,
                            onCopyLink = onCopyLink,
                            onShowDetails = onShowDetails,
                            onRedownload = onRedownload,
                            onRemove = onRemove,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaLibraryListItem(
    modifier: Modifier = Modifier,
    info: DownloadedVideoInfo,
    fileSize: Long,
    progress: PlaybackProgress?,
    hasDanmaku: Boolean,
    hasSubtitles: Boolean,
    isSelectEnabled: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayBuiltin: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onShowDetails: () -> Unit,
    onRedownload: () -> Unit,
    onRemove: () -> Unit,
) {
    val isFileAvailable = fileSize > 0L
    val isAudio = info.videoPath.contains(Regex(AUDIO_REGEX, RegexOption.IGNORE_CASE))
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = isSelectEnabled) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
                modifier = Modifier.padding(end = 10.dp),
            )
        }

        Box(
            modifier =
                Modifier.width(156.dp)
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (info.thumbnailUrl.isNotBlank()) {
                AsyncImageImpl(
                    model = info.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (isAudio) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (hasDanmaku || hasSubtitles) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (hasDanmaku) BadgeChip(text = stringResource(R.string.danmaku))
                    if (hasSubtitles) BadgeChip(text = "CC")
                }
            }

            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                color = Color.Black.copy(alpha = 0.68f),
                shape = MaterialTheme.shapes.extraSmall,
            ) {
                Text(
                    text =
                        if (isFileAvailable) fileSize.toFileSizeText()
                        else stringResource(R.string.unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }

            val fraction = progress?.progressFraction ?: 0f
            if (fraction > 0.01f) {
                Box(
                    modifier =
                        Modifier.align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier =
                            Modifier.fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = info.videoTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (info.videoAuthor.isNotBlank() && info.videoAuthor != "null") {
                Text(
                    text = info.videoAuthor,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = info.extractor,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        if (!isSelectEnabled) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.show_more_actions),
                        modifier = Modifier.size(20.dp),
                    )
                }
                MediaItemActionMenu(
                    expanded = menuExpanded,
                    isFileAvailable = isFileAvailable,
                    onDismissRequest = { menuExpanded = false },
                    onPlayBuiltin = onPlayBuiltin,
                    onOpenExternal = onOpenExternal,
                    onShare = onShare,
                    onCopyLink = onCopyLink,
                    onShowDetails = onShowDetails,
                    onRedownload = onRedownload,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun BadgeChip(
    text: String,
    containerColor: Color = Color.Black.copy(alpha = 0.68f),
    contentColor: Color = Color.White,
) {
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun MediaItemActionMenu(
    expanded: Boolean,
    isFileAvailable: Boolean,
    onDismissRequest: () -> Unit,
    onPlayBuiltin: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onShowDetails: () -> Unit,
    onRedownload: () -> Unit,
    onRemove: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        if (isFileAvailable) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                text = { Text(stringResource(R.string.play_in_builtin_player)) },
                onClick = {
                    onDismissRequest()
                    onPlayBuiltin()
                },
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
                text = { Text(stringResource(R.string.open_in_external_player)) },
                onClick = {
                    onDismissRequest()
                    onOpenExternal()
                },
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                text = { Text(stringResource(R.string.share)) },
                onClick = {
                    onDismissRequest()
                    onShare()
                },
            )
        } else {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Outlined.FileDownload, null) },
                text = { Text(stringResource(R.string.redownload)) },
                onClick = {
                    onDismissRequest()
                    onRedownload()
                },
            )
        }
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
            text = { Text(stringResource(R.string.copy_link)) },
            onClick = {
                onDismissRequest()
                onCopyLink()
            },
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.Info, null) },
            text = { Text(stringResource(R.string.details)) },
            onClick = {
                onDismissRequest()
                onShowDetails()
            },
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.Delete, null) },
            text = { Text(stringResource(R.string.remove)) },
            onClick = {
                onDismissRequest()
                onRemove()
            },
        )
    }
}

private fun List<DownloadedVideoInfo>.backupToString(type: BackupUtil.BackupType): String {
    return when (type) {
        BackupUtil.BackupType.DownloadHistory -> reversed().toJsonString()
        BackupUtil.BackupType.URLList -> toURLListString()
        else -> throw IllegalArgumentException()
    }
}
