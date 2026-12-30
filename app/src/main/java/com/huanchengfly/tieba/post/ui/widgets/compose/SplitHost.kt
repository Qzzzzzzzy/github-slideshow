package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * 给任意「帖子列表」页面加上左右分栏的通用外壳。
 *
 * 列表项点击时先调用 [LocalSplitThreadOpener]，返回 true 表示帖子已在右栏打开；
 * 返回 false（窄屏或用户关闭了分栏）时由调用方照旧整页跳转。
 *
 * @param resetKey 变化时关闭右栏帖子，例如搜索页更换关键词。
 */
@Composable
fun SplitHost(
    navigator: DestinationsNavigator,
    resetKey: Any? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val splitEnabled by rememberPreferenceAsState(
        key = booleanPreferencesKey(WideScreenSplitDefaults.PREF_KEY),
        defaultValue = context.appPreferences.wideScreenSplitEnabled,
    )
    var canShowSplit by remember { mutableStateOf(false) }
    var activeThread by remember { mutableStateOf<SplitThreadTarget?>(null) }
    var isDetailExpanded by remember { mutableStateOf(false) }
    var scrollToTopTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(splitEnabled, resetKey) {
        activeThread = null
        isDetailExpanded = false
    }

    val latestSplitEnabled by rememberUpdatedState(splitEnabled)
    val splitOpener: (SplitThreadTarget) -> Boolean = remember {
        { target ->
            if (!canShowSplit || !latestSplitEnabled) {
                false
            } else {
                if (activeThread?.sessionKey == target.sessionKey) {
                    scrollToTopTrigger += 1
                } else {
                    activeThread = target
                    isDetailExpanded = false
                }
                true
            }
        }
    }

    ProvideNavigator(navigator = navigator) {
        WideScreenSplitLayout(
            activeTarget = activeThread,
            splitMinWidth = WideScreenSplitDefaults.ExploreSplitMinWidth,
            isDetailExpanded = isDetailExpanded,
            showForumChipInDetail = true,
            scrollToTopTrigger = scrollToTopTrigger,
            onCanShowSplitChanged = { canShowSplit = it },
            onToggleExpanded = { isDetailExpanded = !isDetailExpanded },
            onCloseDetail = {
                activeThread = null
                isDetailExpanded = false
            },
            onForumInfoResolved = { resolvedName, resolvedId ->
                val current = activeThread
                if (current != null && current.forumName.isNullOrBlank() && resolvedName.isNotBlank()) {
                    activeThread = current.copy(
                        forumName = resolvedName,
                        forumId = current.forumId ?: resolvedId.takeIf { it > 0L },
                    )
                }
            },
        ) { _, _ ->
            CompositionLocalProvider(LocalSplitThreadOpener provides splitOpener) {
                content()
            }
        }
    }
}
