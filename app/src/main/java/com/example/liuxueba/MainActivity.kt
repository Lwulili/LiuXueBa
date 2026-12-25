
package com.example.liuxueba

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.liuxueba.ui.theme.AccentAmber
import com.example.liuxueba.ui.theme.AccentCoral
import com.example.liuxueba.ui.theme.AccentEmerald
import com.example.liuxueba.ui.theme.AccentViolet
import com.example.liuxueba.ui.theme.AppBackgroundLayer
import com.example.liuxueba.ui.theme.HeroGradientEnd
import com.example.liuxueba.ui.theme.HeroGradientMid
import com.example.liuxueba.ui.theme.HeroGradientStart
import com.example.liuxueba.ui.theme.LiuXueBaTheme
import com.example.liuxueba.ui.theme.avatarColorsFor
import com.example.liuxueba.ui.theme.postCategoryColors
import com.example.liuxueba.ui.theme.programCategoryColors
import com.example.liuxueba.ui.theme.regionBadgeColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.liuxueba.ui.auth.AuthNotice
import com.example.liuxueba.ui.auth.AuthRoute
import com.example.liuxueba.ui.auth.AuthViewModel
import com.example.liuxueba.ui.auth.canAccessConfiguredApi
import com.example.liuxueba.di.AppContainer
import com.example.liuxueba.data.posts.PostsRepositoryException
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.CommunityComment
import com.example.liuxueba.domain.posts.ModerationRepository
import com.example.liuxueba.domain.posts.PostCursor
import com.example.liuxueba.domain.posts.PostsRepository
import com.example.liuxueba.data.institution.InstitutionRepositoryException
import com.example.liuxueba.domain.institution.Institution
import com.example.liuxueba.domain.institution.InstitutionRepository
import com.example.liuxueba.ui.institution.OfficialSourceLink
import com.example.liuxueba.ui.institution.ProgramChoice
import com.example.liuxueba.ui.institution.ProgramComparisonBar
import com.example.liuxueba.ui.institution.ProgramComparisonDialog
import com.example.liuxueba.ui.common.SEARCH_CHARACTER_LIMIT
import com.example.liuxueba.ui.common.TextDraft
import com.example.liuxueba.ui.moderation.PostManagementPage
import com.example.liuxueba.ui.profile.ProfilePage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var apiAccessAllowed by mutableStateOf(false)
    private val requestLocalApiPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { apiAccessAllowed = canAccessConfiguredApi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        apiAccessAllowed = canAccessConfiguredApi()
        val authViewModel = ViewModelProvider(
            this, AuthViewModel.factory(AppContainer.authRepository(applicationContext))
        )[AuthViewModel::class.java]
        val postsRepository = AppContainer.postsRepository(applicationContext)
        val institutionRepository = AppContainer.institutionRepository()
        setContent {
            LiuXueBaTheme {
                MainScreen(
                    authViewModel = authViewModel,
                    postsRepository = postsRepository,
                    moderationRepository = postsRepository,
                    institutionRepository = institutionRepository,
                    apiAccessAllowed = apiAccessAllowed,
                    onRequestApiAccess = {
                        requestLocalApiPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    },
                    onOpenPermissionSettings = {
                        startActivity(Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null)
                        ))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        apiAccessAllowed = canAccessConfiguredApi()
    }
}

@Composable
private fun MainScreen(
    authViewModel: AuthViewModel,
    postsRepository: PostsRepository,
    moderationRepository: ModerationRepository,
    institutionRepository: InstitutionRepository,
    apiAccessAllowed: Boolean,
    onRequestApiAccess: () -> Unit,
    onOpenPermissionSettings: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAuthPage by rememberSaveable { mutableStateOf(false) }
    val admin = authViewModel.currentUser?.takeIf { it.role == "admin" }
    var showPostManagement by rememberSaveable(admin?.id) { mutableStateOf(false) }
    var openPrograms by rememberSaveable { mutableStateOf(false) }
    var pendingPostToOpen by remember { mutableStateOf<CommunityPost?>(null) }
    val tabStateHolder = rememberSaveableStateHolder()
    var sessionRestoreStarted by remember { mutableStateOf(false) }

    LaunchedEffect(apiAccessAllowed, showAuthPage) {
        if (apiAccessAllowed && !showAuthPage && !sessionRestoreStarted) {
            sessionRestoreStarted = true
            authViewModel.restoreSession()
        }
    }

    if (showAuthPage) {
        AuthRoute(viewModel = authViewModel, onExit = { showAuthPage = false })
        return
    }

    if (admin != null && showPostManagement) {
        val onBack = { showPostManagement = false }
        BackHandler(onBack = onBack)
        if (apiAccessAllowed) {
            PostManagementPage(repository = moderationRepository, onBack = onBack)
        } else {
            Scaffold { padding ->
                AppBackgroundLayer(Modifier.padding(padding)) {
                    LocalApiPermissionPage(onRequestApiAccess, onOpenPermissionSettings, onBack)
                }
            }
        }
        return
    }

    val tabs = listOf(
        "首页" to Icons.Rounded.Home,
        "社区" to Icons.Rounded.Email,
        "院校" to Icons.Rounded.Place,
        "我的" to Icons.Rounded.Person
    )

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 2.dp
            ) {
                tabs.forEachIndexed { index, (title, icon) ->
                    val isSelected = selectedTab == index
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tabIconScale"
                    )
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                modifier = Modifier.scale(iconScale)
                            )
                        },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { innerPadding ->

        AppBackgroundLayer(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enterOffset: (Int) -> Int = { width -> if (forward) width / 8 else -width / 8 }
                    val exitOffset: (Int) -> Int = { width -> if (forward) -width / 10 else width / 10 }
                    (fadeIn(animationSpec = tween(220)) + slideInHorizontally(
                        animationSpec = tween(240),
                        initialOffsetX = enterOffset
                    )).togetherWith(
                        fadeOut(animationSpec = tween(160)) + slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = exitOffset
                        )
                    )
                },
                label = "mainTabTransition"
            ) { tab ->
                if (tab != 3 && !apiAccessAllowed) {
                    LocalApiPermissionPage(onRequestApiAccess, onOpenPermissionSettings)
                    return@AnimatedContent
                }
                when (tab) {
                    0 -> HomePage(
                        postsRepository = postsRepository,
                        institutionRepository = institutionRepository,
                        onOpenCommunity = { selectedTab = 1 },
                        onOpenInstitutions = { selectedTab = 2 },
                        onOpenPrograms = {
                            openPrograms = true
                            selectedTab = 2
                        },
                        onOpenPost = { post ->
                            pendingPostToOpen = post
                            selectedTab = 1
                        }
                    )
                    1 -> CommunityPage(
                        postsRepository = postsRepository,
                        isLoggedIn = authViewModel.currentUser != null,
                        currentUserId = authViewModel.currentUser?.id,
                        isAdmin = admin != null,
                        initialPostToOpen = pendingPostToOpen,
                        onConsumedInitialPost = { pendingPostToOpen = null },
                        onRequireLogin = {
                            authViewModel.reset()
                            showAuthPage = true
                        }
                    )
                    2 -> tabStateHolder.SaveableStateProvider("institutions") {
                        InstitutionPage(
                            institutionRepository = institutionRepository,
                            openPrograms = openPrograms,
                            onProgramsOpened = { openPrograms = false }
                        )
                    }
                    3 -> ProfilePage(
                        user = authViewModel.currentUser,
                        isRestoringSession = authViewModel.uiState.isRestoringSession,
                        sessionRestoreFailed = authViewModel.uiState.notice == AuthNotice.SESSION_RESTORE_FAILED,
                        onRetrySessionRestore = authViewModel::retrySessionRestore,
                        isUpdatingProfile = authViewModel.uiState.isUpdatingProfile,
                        profileError = authViewModel.uiState.profileError?.let { profileErrorMessage(it) },
                        onLogoutClick = authViewModel::logout,
                        onUpdateNickname = authViewModel::updateNickname,
                        onClearProfileError = authViewModel::clearProfileError,
                        postsRepository = postsRepository,
                        onRequireLogin = {
                            authViewModel.reset()
                            showAuthPage = true
                        },
                        onLoginClick = {
                            authViewModel.reset()
                            showAuthPage = true
                        },
                        onOpenPost = { post ->
                            pendingPostToOpen = post
                            selectedTab = 1
                        },
                        onOpenPostManagement = { showPostManagement = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalApiPermissionPage(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    PageContainer {
        if (onBack != null) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.moderation_back)) }
        }
        Text(
            stringResource(R.string.local_api_permission_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.local_api_permission_message))
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) {
            Text(stringResource(R.string.local_api_permission_allow))
        }
        TextButton(onClick = onOpenSettings) {
            Text(stringResource(R.string.local_api_permission_settings))
        }
    }
}

private fun profileErrorMessage(error: com.example.liuxueba.domain.auth.AuthFailure): String = when (error) {
    com.example.liuxueba.domain.auth.AuthFailure.INVALID_INPUT -> "昵称需要 2—20 个字符且不能包含空格"
    com.example.liuxueba.domain.auth.AuthFailure.INVALID_CREDENTIALS -> "登录状态已失效，请重新登录"
    com.example.liuxueba.domain.auth.AuthFailure.NETWORK -> "网络连接失败，请稍后重试"
    else -> "资料保存失败，请稍后重试"
}

// 通用页面滚动布局
@Composable
fun PageContainer(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        content = content
    )
}

// 首页
@Composable
fun HomePage(
    postsRepository: PostsRepository? = null,
    institutionRepository: InstitutionRepository? = null,
    onOpenCommunity: () -> Unit = {},
    onOpenInstitutions: () -> Unit = {},
    onOpenPrograms: () -> Unit = {},
    onOpenPost: (CommunityPost) -> Unit = {}
) {
    var keyword by rememberSaveable(stateSaver = TextDraft.Saver) { mutableStateOf(TextDraft()) }
    var posts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var institutions by remember { mutableStateOf<List<Institution>>(emptyList()) }
    var isLoadingPosts by remember { mutableStateOf(false) }
    var isLoadingInstitutions by remember { mutableStateOf(false) }
    var postsLoadFailed by remember { mutableStateOf(false) }
    var institutionsLoadFailed by remember { mutableStateOf(false) }
    var reloadVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(postsRepository, reloadVersion) {
        isLoadingPosts = true
        postsLoadFailed = false
        try {
            posts = postsRepository?.listPosts().orEmpty()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            postsLoadFailed = true
        } finally {
            isLoadingPosts = false
        }
    }

    LaunchedEffect(institutionRepository, reloadVersion) {
        isLoadingInstitutions = true
        institutionsLoadFailed = false
        try {
            institutions = institutionRepository?.listInstitutions().orEmpty()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            institutionsLoadFailed = true
        } finally {
            isLoadingInstitutions = false
        }
    }

    val isLoadingHome = isLoadingPosts || isLoadingInstitutions
    val loadError = when {
        postsLoadFailed && institutionsLoadFailed -> "帖子和院校资料暂时无法加载"
        postsLoadFailed -> "帖子暂时无法加载"
        institutionsLoadFailed -> "院校资料暂时无法加载"
        else -> null
    }
    val searchError = keyword.error("搜索词", SEARCH_CHARACTER_LIMIT)
    val query = keyword.text.takeIf { searchError == null }.orEmpty()
    val matchingPosts = posts.filter { post ->
        query.isNotEmpty() && (post.title.contains(query, true) || post.content.contains(query, true) || post.category.contains(query, true))
    }
    val matchingInstitutions = institutions.filter { university ->
        query.isNotEmpty() && (university.name.contains(query, true) || university.nameCn.contains(query, true) ||
                university.location.contains(query, true) ||
                university.programs.any { it.name.contains(query, true) || it.nameCn.contains(query, true) })
    }
    val hotPosts = posts.sortedWith(compareByDescending<CommunityPost> { it.likes }.thenByDescending { it.createdAt }).take(3)

    PageContainer {
        Text(
            "留学吧",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Text("让留学信息交流更简单")

        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            "2026 留学申请季 · 26 所名校资料",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "探索你的留学之路",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "覆盖英美港新澳加热门院校与硕士项目，与申请者分享真实经验。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text("搜索留学信息", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = keyword.input,
            onValueChange = { keyword = keyword.updated(it, SEARCH_CHARACTER_LIMIT) },
            modifier = Modifier.fillMaxWidth(),
            isError = searchError != null,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "搜索") },
            placeholder = { Text("搜索大学、专业、国家或留学经验") },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            singleLine = true
        )
        searchError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (isLoadingHome && posts.isEmpty() && institutions.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        loadError?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { reloadVersion++ }) {
                Text("重新加载")
            }
        }

        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            Column {
                Spacer(Modifier.height(16.dp))
                Text("搜索结果", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                matchingInstitutions.take(6).forEach { university ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable(onClick = onOpenInstitutions),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("院校 · ${university.nameCn}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${university.name} · ${university.location}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("›", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                matchingPosts.take(6).forEach { post ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable { onOpenPost(post) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("帖子 · ${post.title}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${post.category} · ${post.authorNickname}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text("›", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                if (!isLoadingHome && loadError == null && matchingInstitutions.isEmpty() && matchingPosts.isEmpty()) {
                    Text("没有找到相关内容", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text("快捷入口", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard(
                title = "全球院校",
                subtitle = "英美港新澳加 26 校",
                icon = Icons.Rounded.Place,
                gradientColors = listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE)),
                accentColor = Color(0xFF2563EB),
                modifier = Modifier.weight(1f),
                onClick = onOpenInstitutions
            )
            QuickCard(
                title = "热门专业",
                subtitle = "55 个硕士项目要求",
                icon = Icons.Rounded.Star,
                gradientColors = listOf(Color(0xFFECFDF5), Color(0xFFD1FAE5)),
                accentColor = Color(0xFF059669),
                modifier = Modifier.weight(1f),
                onClick = onOpenPrograms
            )
        }

        Spacer(Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("热门留学讨论", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFFFFE4E6)
            ) {
                Text(
                    "HOT",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCoral
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (hotPosts.isEmpty()) {
            PostCard("英国硕士申请应该如何准备？", "分享申请时间规划、材料准备和选校经验。", "申请经验", onClick = onOpenCommunity)
        } else {
            hotPosts.forEachIndexed { index, post ->
                PostCard(
                    title = post.title,
                    description = post.content,
                    category = post.category,
                    rank = index + 1,
                    likes = post.likes,
                    onClick = { onOpenPost(post) }
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// 社区页面
private const val COMMUNITY_PAGE_SIZE = 20
private const val POST_TITLE_LIMIT = 100
private const val POST_BODY_LIMIT = 10_000
private const val COMMENT_LIMIT = 2_000

@Composable
fun CommunityPage(
    postsRepository: PostsRepository,
    isLoggedIn: Boolean = false,
    currentUserId: String? = null,
    isAdmin: Boolean = false,
    initialPostToOpen: CommunityPost? = null,
    onConsumedInitialPost: () -> Unit = {},
    onRequireLogin: () -> Unit = {}
) {

    val categories = listOf(
        "全部", "申请经验", "留学生活", "选校讨论", "就业交流"
    )

    var selectedCategory by rememberSaveable { mutableStateOf("全部") }
    var posts by remember(postsRepository, selectedCategory) { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var isLoadingPosts by remember(postsRepository, selectedCategory) { mutableStateOf(true) }
    var postsError by remember(postsRepository, selectedCategory) { mutableStateOf<String?>(null) }
    var nextPage by remember(postsRepository, selectedCategory) { mutableStateOf<PostCursor?>(null) }
    var requestedPage by remember(postsRepository, selectedCategory) { mutableStateOf<PostCursor?>(null) }
    var postsLoadVersion by remember(postsRepository, selectedCategory) { mutableIntStateOf(0) }
    var isPublishing by remember { mutableStateOf(false) }
    var publishError by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by rememberSaveable(currentUserId) { mutableStateOf(false) }
    var selectedPostId by rememberSaveable { mutableStateOf<String?>(null) }

    var likedPostIds by remember {
        mutableStateOf(setOf<String>())
    }
    var savedPostIds by remember {
        mutableStateOf(setOf<String>())
    }
    var likeCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var interactionError by remember { mutableStateOf<String?>(null) }
    var interactionInFlight by remember { mutableStateOf<Set<String>>(emptySet()) }
    var detailPost by remember { mutableStateOf<CommunityPost?>(null) }
    var isLoadingDetail by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var detailLoadVersion by remember { mutableIntStateOf(0) }
    var comments by remember { mutableStateOf<List<CommunityComment>>(emptyList()) }
    var isLoadingComments by remember { mutableStateOf(false) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var commentDraft by rememberSaveable(currentUserId, stateSaver = TextDraft.Saver) {
        mutableStateOf(TextDraft())
    }
    var isSendingComment by remember { mutableStateOf(false) }
    var commentSendError by remember { mutableStateOf<String?>(null) }
    var commentsLoadVersion by remember { mutableIntStateOf(0) }
    var isDeletingPost by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val authorize: (() -> Unit) -> Unit = { action ->
        if (isLoggedIn) action() else onRequireLogin()
    }

    fun loadPosts(before: PostCursor? = null) {
        requestedPage = before
        isLoadingPosts = true
        postsError = null
        postsLoadVersion++
    }

    LaunchedEffect(postsRepository, selectedCategory, postsLoadVersion) {
        isLoadingPosts = true
        val before = requestedPage
        try {
            val page = postsRepository.listPosts(
                limit = COMMUNITY_PAGE_SIZE + 1,
                category = selectedCategory.takeUnless { it == "全部" },
                before = before
            )
            val visible = page.take(COMMUNITY_PAGE_SIZE)
            posts = if (before == null) visible else (posts + visible).distinctBy(CommunityPost::id)
            nextPage = visible.lastOrNull()?.let { last ->
                PostCursor(last.createdAt, last.id).takeIf { page.size > COMMUNITY_PAGE_SIZE && it != before }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            postsError = (error as? PostsRepositoryException)?.userMessage ?: "帖子列表加载失败，请稍后重试"
        } finally {
            isLoadingPosts = false
        }
    }

    fun openPost(post: CommunityPost) {
        selectedPostId = post.id
        detailPost = post
        detailError = null
        interactionError = null
        comments = emptyList()
        commentDraft = TextDraft()
        commentsError = null
        commentSendError = null
    }

    fun closePost() {
        showDeleteConfirm = false
        selectedPostId = null
        detailPost = null
        commentDraft = TextDraft()
    }

    LaunchedEffect(initialPostToOpen) {
        val target = initialPostToOpen ?: return@LaunchedEffect
        openPost(target)
        onConsumedInitialPost()
    }

    LaunchedEffect(postsRepository, currentUserId) {
        likedPostIds = emptySet()
        savedPostIds = emptySet()
        likeCounts = emptyMap()
        interactionError = null
        if (currentUserId == null) {
            return@LaunchedEffect
        }
        try {
            val summary = postsRepository.interactionSummary()
            likedPostIds = summary.likedPostIds
            savedPostIds = summary.favoritedPostIds
            interactionError = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            interactionError = (error as? PostsRepositoryException)?.userMessage ?: "点赞和收藏状态加载失败"
        }
    }

    LaunchedEffect(postsRepository, selectedPostId, detailLoadVersion) {
        val postId = selectedPostId ?: return@LaunchedEffect
        isLoadingDetail = true
        detailError = null
        try {
            detailPost = postsRepository.getPost(postId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val failure = error as? PostsRepositoryException
            if (failure?.statusCode == 404) detailPost = null
            detailError = failure?.userMessage ?: "帖子详情加载失败"
        } finally {
            isLoadingDetail = false
        }
    }

    LaunchedEffect(postsRepository, selectedPostId, commentsLoadVersion) {
        val postId = selectedPostId ?: return@LaunchedEffect
        isLoadingComments = true
        commentsError = null
        try {
            comments = postsRepository.listComments(postId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            commentsError = (error as? PostsRepositoryException)?.userMessage ?: "评论加载失败，请重试"
        } finally {
            isLoadingComments = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("留学社区", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "与申请者和在读留学生交流经验",
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { authorize { showCreateDialog = true } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("＋ 发布帖子") }

                Spacer(Modifier.height(24.dp))
                Text("帖子分类", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("社区动态 (${posts.size})", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { loadPosts() }, enabled = !isLoadingPosts) { Text("刷新") }
                }
                interactionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (!isLoadingPosts && postsError == null && posts.isEmpty()) {
                    Text(
                        if (selectedCategory == "全部") "暂时还没有帖子，来发布第一篇吧！" else "该分类暂时没有帖子。",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (requestedPage == null) {
                    if (isLoadingPosts) LinearProgressIndicator(Modifier.fillMaxWidth())
                    postsError?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { loadPosts() }) { Text("重新加载") }
                    }
                }
            }
        }

        items(posts, key = CommunityPost::id) { post ->
            CommunityPostCard(
                post = post,
                liked = post.id in likedPostIds,
                likeCount = likeCounts[post.id] ?: post.likes,
                onClick = { openPost(post) }
            )
        }

        nextPage?.let { before ->
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (requestedPage != null) {
                        if (isLoadingPosts) LinearProgressIndicator(Modifier.fillMaxWidth())
                        postsError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                    OutlinedButton(onClick = { loadPosts(before) }, enabled = !isLoadingPosts) {
                        Text(if (requestedPage != null && postsError != null) "重试加载更多" else "加载更多")
                    }
                }
            }
        }
    }

    // 发布帖子弹窗
    if (showCreateDialog && isLoggedIn) {
        CreatePostDialog(
            onDismiss = {
                showCreateDialog = false
                publishError = null
            },
            onPublish = publish@{ title, content, category ->
                if (isPublishing) return@publish
                isPublishing = true
                publishError = null
                scope.launch {
                    try {
                        val createdPost = postsRepository.createPost(title, content, category)
                        if (selectedCategory == "全部") {
                            posts = listOf(createdPost) + posts.filterNot { it.id == createdPost.id }
                            loadPosts()
                        } else {
                            selectedCategory = "全部"
                        }
                        showCreateDialog = false
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        publishError = (error as? PostsRepositoryException)?.userMessage ?: "帖子发布失败，请稍后重试"
                    } finally {
                        isPublishing = false
                    }
                }
            },
            isPublishing = isPublishing,
            errorMessage = publishError
        )
    }

    val activePost = detailPost?.takeIf { it.id == selectedPostId }
    if (selectedPostId != null && activePost == null) {
        AlertDialog(
            onDismissRequest = ::closePost,
            title = { Text("帖子详情") },
            text = {
                val error = detailError
                if (error == null || isLoadingDetail) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { TextButton(onClick = ::closePost) { Text("关闭") } },
            dismissButton = {
                if (detailError != null && !isLoadingDetail) {
                    TextButton(onClick = {
                        detailLoadVersion++
                        commentsLoadVersion++
                    }) { Text("重新加载") }
                }
            }
        )
    }

    activePost?.let { post ->
        val liked = post.id in likedPostIds
        val likeCount = likeCounts[post.id] ?: post.likes
        val canDelete = currentUserId != null && (post.authorId == currentUserId || isAdmin)

        PostDetailDialog(
            post = post,
            liked = liked,
            likeCount = likeCount,
            saved = post.id in savedPostIds,
            interactionEnabled = post.id !in interactionInFlight && !isDeletingPost && !isLoadingDetail,
            canDelete = canDelete,
            isDeleting = isDeletingPost,
            onDeleteClick = { showDeleteConfirm = true },
            onLike = {
                authorize { scope.launch {
                    if (post.id in interactionInFlight) return@launch
                    interactionInFlight = interactionInFlight + post.id
                    try {
                        val state = postsRepository.toggleLike(post.id)
                        likedPostIds = if (state.liked) likedPostIds + post.id else likedPostIds - post.id
                        likeCounts = likeCounts + (post.id to state.likes)
                        interactionError = null
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (error: Exception) { interactionError = (error as? PostsRepositoryException)?.userMessage ?: "点赞操作失败" }
                    finally { interactionInFlight = interactionInFlight - post.id }
                } }
            },
            onSave = {
                authorize { scope.launch {
                    if (post.id in interactionInFlight) return@launch
                    interactionInFlight = interactionInFlight + post.id
                    try {
                        val state = postsRepository.toggleFavorite(post.id)
                        savedPostIds = if (state.favorited) savedPostIds + post.id else savedPostIds - post.id
                        likeCounts = likeCounts + (post.id to state.likes)
                        interactionError = null
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (error: Exception) { interactionError = (error as? PostsRepositoryException)?.userMessage ?: "收藏操作失败" }
                    finally { interactionInFlight = interactionInFlight - post.id }
                } }
            },
            interactionError = interactionError,
            isLoggedIn = isLoggedIn,
            onRequireLogin = onRequireLogin,
            isLoading = isLoadingDetail,
            errorMessage = detailError,
            onRetryDetail = { detailLoadVersion++ },
            comments = comments,
            isLoadingComments = isLoadingComments,
            commentsError = commentsError,
            commentDraft = if (isLoggedIn) commentDraft else TextDraft(),
            onCommentTextChange = {
                commentDraft = commentDraft.updated(it, COMMENT_LIMIT)
                commentSendError = null
            },
            isSendingComment = isSendingComment,
            commentSendError = commentSendError,
            onRetryComments = { commentsLoadVersion++ },
            onSendComment = { content ->
                if (!isLoggedIn) {
                    onRequireLogin()
                } else if (content.isNotBlank() && !isSendingComment) {
                    isSendingComment = true
                    commentSendError = null
                    scope.launch {
                        try {
                            val createdComment = postsRepository.createComment(post.id, content)
                            if (selectedPostId == post.id) {
                                comments = (comments + createdComment).distinctBy(CommunityComment::id)
                                commentDraft = TextDraft()
                                commentsLoadVersion++
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            commentSendError = (error as? PostsRepositoryException)?.userMessage
                                ?: "评论发送失败，请稍后重试"
                        } finally {
                            isSendingComment = false
                        }
                    }
                }
            },
            onDismiss = {
                if (!isDeletingPost && !isSendingComment) closePost()
            }
        )

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { if (!isDeletingPost) showDeleteConfirm = false },
                title = { Text("确认删除帖子") },
                text = { Text("确定要删除《${post.title}》吗？删除后帖子及其评论将无法恢复。") },
                confirmButton = {
                    TextButton(
                        enabled = !isDeletingPost,
                        onClick = delete@{
                            if (isDeletingPost) return@delete
                            isDeletingPost = true
                            scope.launch {
                                interactionError = null
                                try {
                                    postsRepository.deletePost(post.id)
                                    posts = posts.filterNot { it.id == post.id }
                                    likedPostIds = likedPostIds - post.id
                                    savedPostIds = savedPostIds - post.id
                                    closePost()
                                    loadPosts()
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    showDeleteConfirm = false
                                    interactionError = (error as? PostsRepositoryException)?.userMessage
                                        ?: "删除帖子失败，请稍后重试"
                                } finally {
                                    isDeletingPost = false
                                }
                            }
                        }
                    ) {
                        Text(
                            if (isDeletingPost) "删除中…" else "确认删除",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !isDeletingPost,
                        onClick = { showDeleteConfirm = false }
                    ) { Text("取消") }
                }
            )
        }
    }
}

// 社区帖子卡片
@Composable
fun CommunityPostCard(
    post: CommunityPost,
    liked: Boolean,
    likeCount: Int = post.likes,
    onClick: () -> Unit
) {
    val (catBg, catFg) = postCategoryColors(post.category)
    val (avatarBg, avatarFg) = avatarColorsFor(post.authorNickname)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = catBg
                ) {
                    Text(
                        post.category,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        color = catFg,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(avatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            post.authorNickname.firstOrNull()?.uppercase() ?: "U",
                            style = MaterialTheme.typography.labelMedium,
                            color = avatarFg
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        post.authorNickname,
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                post.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))

            Text(
                post.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (liked) "♥ $likeCount 已赞" else "♡ $likeCount",
                    color = if (liked) AccentCoral else MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    "查看详情 ›",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

// 发布帖子弹窗
@Composable
private fun CreatePostDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String) -> Unit,
    isPublishing: Boolean = false,
    errorMessage: String? = null
) {
    var title by rememberSaveable(stateSaver = TextDraft.Saver) { mutableStateOf(TextDraft()) }
    var content by rememberSaveable(stateSaver = TextDraft.Saver) { mutableStateOf(TextDraft()) }
    var category by rememberSaveable { mutableStateOf("申请经验") }
    val titleError = title.error("标题", POST_TITLE_LIMIT, required = true)
    val contentError = content.error("正文", POST_BODY_LIMIT, required = true)

    val categories = listOf(
        "申请经验", "留学生活", "选校讨论", "就业交流"
    )

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("发布新帖子")
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {

                OutlinedTextField(
                    value = title.input,
                    onValueChange = { title = title.updated(it, POST_TITLE_LIMIT) },
                    label = { Text("帖子标题") },
                    placeholder = { Text("请输入帖子标题") },
                    supportingText = { Text(titleError ?: "${title.characterCount}/$POST_TITLE_LIMIT") },
                    isError = titleError != null,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isPublishing,
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = content.input,
                    onValueChange = { content = content.updated(it, POST_BODY_LIMIT) },
                    label = { Text("帖子内容") },
                    placeholder = { Text("分享你的留学经历或问题...") },
                    supportingText = { Text(contentError ?: "${content.characterCount}/$POST_BODY_LIMIT") },
                    isError = contentError != null,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isPublishing,
                    minLines = 4,
                    maxLines = 8
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    "选择分类",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(Modifier.height(8.dp))

                categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        enabled = !isPublishing,
                        label = { Text(item) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.text.isNotEmpty() &&
                        content.text.isNotEmpty() &&
                        titleError == null &&
                        contentError == null &&
                        !isPublishing,
                onClick = {
                    onPublish(
                        title.text,
                        content.text,
                        category
                    )
                }
            ) {
                Text(if (isPublishing) "发布中…" else "发布")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isPublishing) {
                Text("取消")
            }
        }
    )
}

// 帖子详情弹窗

@Composable
private fun PostDetailDialog(
    post: CommunityPost,
    liked: Boolean,
    likeCount: Int = post.likes,
    saved: Boolean,
    interactionEnabled: Boolean,
    canDelete: Boolean = false,
    isDeleting: Boolean = false,
    onDeleteClick: () -> Unit = {},
    onLike: () -> Unit,
    onSave: () -> Unit,
    interactionError: String? = null,
    isLoggedIn: Boolean,
    onRequireLogin: () -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onRetryDetail: () -> Unit,
    comments: List<CommunityComment>,
    isLoadingComments: Boolean,
    commentsError: String?,
    commentDraft: TextDraft,
    onCommentTextChange: (String) -> Unit,
    isSendingComment: Boolean,
    commentSendError: String?,
    onRetryComments: () -> Unit,
    onSendComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(post.title)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {

                // 帖子内容
                Text(
                    post.category,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    post.content,
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(Modifier.height(8.dp))
                Text("发布者：${post.authorNickname}", style = MaterialTheme.typography.bodySmall)
                Text(post.createdAt, style = MaterialTheme.typography.bodySmall)

                if (isLoading) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                errorMessage?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetryDetail, enabled = !isLoading) { Text("重新加载帖子") }
                }

                Spacer(Modifier.height(16.dp))

                // 点赞
                Text(
                    "点赞数：$likeCount"
                )

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (liked) {
                        FilledTonalButton(onClick = onLike, enabled = interactionEnabled) {
                            Text("♥ 已点赞")
                        }
                    } else {
                        OutlinedButton(onClick = onLike, enabled = interactionEnabled) {
                            Text("♡ 点赞")
                        }
                    }
                    if (saved) {
                        FilledTonalButton(onClick = onSave, enabled = interactionEnabled) {
                            Text("★ 已收藏")
                        }
                    } else {
                        OutlinedButton(onClick = onSave, enabled = interactionEnabled) {
                            Text("☆ 收藏")
                        }
                    }
                }

                interactionError?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                // 评论列表
                Text(
                    "全部评论（${comments.size}）",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(12.dp))

                if (isLoadingComments) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                commentsError?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetryComments) { Text("重新加载评论") }
                }

                if (!isLoadingComments && commentsError == null && comments.isEmpty()) {
                    Text(
                        "还没有评论，来发表第一条评论吧！",
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    comments.forEach { comment ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor =
                                    MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    comment.authorNickname,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(comment.content)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 评论输入框
                val commentError = commentDraft.error("评论", COMMENT_LIMIT, required = true)
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = commentDraft.input,
                        onValueChange = onCommentTextChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("发表评论") },
                        placeholder = { Text("分享你的想法...") },
                        supportingText = { Text(commentError ?: "${commentDraft.characterCount}/$COMMENT_LIMIT") },
                        isError = commentError != null,
                        readOnly = !isLoggedIn,
                        enabled = !isSendingComment,
                        minLines = 2,
                        maxLines = 4
                    )
                    if (!isLoggedIn) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .clickable(onClick = onRequireLogin)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        onSendComment(commentDraft.text)
                    },
                    enabled = !isSendingComment && !isDeleting &&
                            (!isLoggedIn || (commentDraft.text.isNotEmpty() && commentError == null)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSendingComment) "发送中…" else "发送评论")
                }
                commentSendError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting && !isSendingComment) {
                Text("关闭")
            }
        },
        dismissButton = if (canDelete) {
            {
                TextButton(
                    onClick = onDeleteClick,
                    enabled = !isDeleting
                ) {
                    Text(
                        if (isDeleting) "删除中…" else "删除帖子",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        } else null
    )
}


// 院校和专业数据模型：必须定义在顶层，供院校列表、专业列表和详情弹窗共同使用。
data class ProgramInfo(
    val name: String,
    val nameCn: String,
    val category: String,
    val degreeLevel: String = "待核验",
    val duration: String = "待核验",
    val tuition: String = "待核验",
    val ielts: String = "待核验",
    val academicRequirement: String = "待核验",
    val officialUrl: String = "待补充",
    val verifiedOn: String = "待核验",
    val id: String? = null
)

data class UniversityInfo(
    val name: String,
    val nameCn: String,
    val location: String,
    val description: String,
    val programs: List<ProgramInfo>,
    val officialUrl: String = "待补充",
    val verifiedOn: String = "待核验"
)

// 院校页面

@Composable
fun InstitutionPage(
    institutionRepository: InstitutionRepository? = null,
    openPrograms: Boolean = false,
    onProgramsOpened: () -> Unit = {}
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0=院校，1=专业
    var universityKeyword by rememberSaveable(stateSaver = TextDraft.Saver) { mutableStateOf(TextDraft()) }
    var programKeyword by rememberSaveable(stateSaver = TextDraft.Saver) { mutableStateOf(TextDraft()) }
    var selectedProgramCategory by rememberSaveable { mutableStateOf("全部") }
    var comparisonIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var showComparison by rememberSaveable { mutableStateOf(false) }

    var selectedUniversity by remember { mutableStateOf<UniversityInfo?>(null) }
    var selectedProgram by remember { mutableStateOf<ProgramChoice?>(null) }

    LaunchedEffect(openPrograms) {
        if (openPrograms) {
            selectedSection = 1
            onProgramsOpened()
        }
    }

    val demoUniversities = remember {
        listOf(
            UniversityInfo(
                name = "University of Oxford",
                nameCn = "牛津大学",
                location = "英国 · 牛津",
                description = "英国知名研究型大学，提供多个学科领域的学习与研究机会。",
                programs = listOf(
                    ProgramInfo("MSc Computer Science", "计算机科学硕士", "计算机与信息技术"),
                    ProgramInfo("MSc Financial Economics", "金融经济学硕士", "经济与金融")
                )
            ),
            UniversityInfo(
                name = "University of Cambridge",
                nameCn = "剑桥大学",
                location = "英国 · 剑桥",
                description = "英国知名研究型大学，拥有多个学院和学术研究领域。",
                programs = listOf(
                    ProgramInfo("MPhil in Advanced Computer Science", "高级计算机科学硕士", "计算机与信息技术"),
                    ProgramInfo("MPhil in Management", "管理学硕士", "商业与管理")
                )
            ),
            UniversityInfo(
                name = "Imperial College London",
                nameCn = "帝国理工学院",
                location = "英国 · 伦敦",
                description = "以科学、工程、医学和商学等领域的教学与研究著称。",
                programs = listOf(
                    ProgramInfo("MSc Computing", "计算机硕士", "计算机与信息技术"),
                    ProgramInfo("MSc Finance", "金融学硕士", "经济与金融")
                )
            ),
            UniversityInfo(
                name = "University College London",
                nameCn = "伦敦大学学院",
                location = "英国 · 伦敦",
                description = "位于伦敦的综合性研究型大学，学科领域广泛。",
                programs = listOf(
                    ProgramInfo("MSc Computer Science", "计算机科学硕士", "计算机与信息技术"),
                    ProgramInfo("MSc Data Science", "数据科学硕士", "计算机与信息技术")
                )
            ),
            UniversityInfo(
                name = "The University of Manchester",
                nameCn = "曼彻斯特大学",
                location = "英国 · 曼彻斯特",
                description = "英国综合性研究型大学，设有多个学科和专业。",
                programs = listOf(
                    ProgramInfo("MSc Advanced Computer Science", "高级计算机科学硕士", "计算机与信息技术"),
                    ProgramInfo("MSc Management", "管理学硕士", "商业与管理")
                )
            ),
            UniversityInfo(
                name = "The University of Edinburgh",
                nameCn = "爱丁堡大学",
                location = "英国 · 爱丁堡",
                description = "位于苏格兰爱丁堡的综合性研究型大学。",
                programs = listOf(
                    ProgramInfo("MSc Artificial Intelligence", "人工智能硕士", "计算机与信息技术"),
                    ProgramInfo("MSc Business Analytics", "商业分析硕士", "商业与管理")
                )
            )
        )
    }

    var universities by remember { mutableStateOf(demoUniversities) }
    var institutionError by remember { mutableStateOf<String?>(null) }
    var isLoadingInstitutions by remember { mutableStateOf(institutionRepository != null) }
    var institutionLoadAttempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(institutionRepository, institutionLoadAttempt) {
        if (institutionRepository == null) return@LaunchedEffect
        isLoadingInstitutions = true
        institutionError = null
        try {
            universities = institutionRepository.listInstitutions().map { university ->
                UniversityInfo(
                    name = university.name,
                    nameCn = university.nameCn,
                    location = university.location,
                    description = university.description,
                    officialUrl = university.sourceUrl,
                    verifiedOn = university.verifiedOn,
                    programs = university.programs.map { program ->
                        ProgramInfo(
                            name = program.name, nameCn = program.nameCn, category = program.category,
                            degreeLevel = program.degreeLevel, duration = program.duration, tuition = program.tuition,
                            ielts = program.ielts, academicRequirement = program.academicRequirement,
                            officialUrl = program.sourceUrl,
                            verifiedOn = program.verifiedOn,
                            id = program.id
                        )
                    }
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            institutionError = (error as? InstitutionRepositoryException)?.userMessage ?: "院校资料加载失败"
        } finally {
            isLoadingInstitutions = false
        }
    }

    val allPrograms = remember(universities) {
        universities.flatMap { university ->
            university.programs.map { program -> ProgramChoice(university, program) }
        }
    }
    val programsByKey = remember(allPrograms) { allPrograms.associateBy(ProgramChoice::key) }
    val comparison = comparisonIds.mapNotNull(programsByKey::get)

    val programCategories = listOf("全部") +
            allPrograms.map { it.program.category }.distinct()

    val universitySearchError = universityKeyword.error("搜索词", SEARCH_CHARACTER_LIMIT)
    val programSearchError = programKeyword.error("搜索词", SEARCH_CHARACTER_LIMIT)
    val universityQuery = universityKeyword.text
    val programQuery = programKeyword.text
    val filteredUniversities = remember(universities, universityQuery, universitySearchError) {
        if (universitySearchError != null) emptyList() else universities.filter { university ->
            university.name.contains(universityQuery, ignoreCase = true) ||
                    university.nameCn.contains(universityQuery, ignoreCase = true) ||
                    university.location.contains(universityQuery, ignoreCase = true)
        }
    }
    val filteredPrograms = remember(allPrograms, programQuery, programSearchError, selectedProgramCategory) {
        if (programSearchError != null) emptyList() else allPrograms.filter { (university, program) ->
            val categoryMatches = selectedProgramCategory == "全部" || program.category == selectedProgramCategory
            val keywordMatches = program.name.contains(programQuery, ignoreCase = true) ||
                    program.nameCn.contains(programQuery, ignoreCase = true) ||
                    university.name.contains(programQuery, ignoreCase = true) ||
                    university.nameCn.contains(programQuery, ignoreCase = true) ||
                    university.location.contains(programQuery, ignoreCase = true)
            categoryMatches && keywordMatches
        }
    }
    val activeSearchError = if (selectedSection == 0) universitySearchError else programSearchError

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // 固定区域：标题
        Spacer(Modifier.height(18.dp))
        Text(
            text = "院校与专业",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "探索全球热门院校与硕士项目，找到适合自己的留学方向",
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall
        )
        institutionError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            if (universities === demoUniversities) {
                Text("当前显示本地演示资料", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { institutionLoadAttempt++ }) { Text("重试加载") }
        }
        if (isLoadingInstitutions) LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))

        // 固定区域：院校 / 专业切换
        PrimaryTabRow(
            selectedTabIndex = selectedSection,
            containerColor = Color.Transparent
        ) {
            Tab(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                text = { Text("院校") }
            )
            Tab(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                text = { Text("专业") }
            )
        }

        Spacer(Modifier.height(12.dp))

        // 固定区域：搜索框
        OutlinedTextField(
            value = if (selectedSection == 0) universityKeyword.input else programKeyword.input,
            onValueChange = { value ->
                if (selectedSection == 0) {
                    universityKeyword = universityKeyword.updated(value, SEARCH_CHARACTER_LIMIT)
                } else {
                    programKeyword = programKeyword.updated(value, SEARCH_CHARACTER_LIMIT)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            isError = activeSearchError != null,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "搜索") },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            placeholder = {
                Text(
                    if (selectedSection == 0) {
                        "搜索大学中英文名或国家/地区"
                    } else {
                        "搜索专业名称、大学或地区"
                    }
                )
            },
            singleLine = true
        )
        activeSearchError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        // 固定区域：专业分类，仅专业页显示
        AnimatedVisibility(
            visible = selectedSection == 1,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    programCategories.forEach { category ->
                        FilterChip(
                            selected = selectedProgramCategory == category,
                            onClick = { selectedProgramCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }
        }

        if (selectedSection == 1 || comparison.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ProgramComparisonBar(
                choices = comparison,
                onOpen = { showComparison = true },
                onClear = { comparisonIds = arrayListOf() }
            )
        }

        Spacer(Modifier.height(12.dp))

        // 列表区域：只让下方列表滚动，顶部控件保持可见
        if (activeSearchError == null) AnimatedContent(
            targetState = selectedSection,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            transitionSpec = {
                val forward = targetState > initialState
                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { w -> if (forward) w / 8 else -w / 8 })
                    .togetherWith(
                        fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { w -> if (forward) -w / 10 else w / 10 }
                    )
            },
            label = "institutionSectionTransition"
        ) { section ->
            Column(Modifier.fillMaxSize()) {
                if (section == 0 && universitySearchError == null) {
            Text(
                text = "全部院校（${filteredUniversities.size}）",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))

            if (filteredUniversities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        "没有找到相关院校",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = filteredUniversities,
                        key = { university -> university.name }
                    ) { university ->
                        val (regionBg, regionFg) = regionBadgeColors(university.location)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedUniversity = university },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        university.nameCn,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = regionBg
                                    ) {
                                        Text(
                                            university.location,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = regionFg
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    university.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "查看详情与 ${university.programs.size} 个热门专业 ›",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        } else if (section == 1 && programSearchError == null) {
            Text(
                text = "专业列表（${filteredPrograms.size}）",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))

            if (filteredPrograms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        "没有找到符合条件的专业",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = filteredPrograms,
                        key = ProgramChoice::key
                    ) { choice ->
                        val (university, program) = choice
                        val (progBg, progFg) = programCategoryColors(program.category)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedProgram = choice },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = progBg
                                ) {
                                    Text(
                                        program.category,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        color = progFg,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    program.nameCn,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    program.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${university.nameCn} · ${university.location}",
                                    color = MaterialTheme.colorScheme.secondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    val programChoice = selectedProgram
    when {
        showComparison && comparison.size == 2 -> {
            val (first, second) = comparison
            ProgramComparisonDialog(first, second, onClose = { showComparison = false })
        }

        programChoice != null -> {
            val (university, program) = programChoice
            val isSelected = programChoice.key in comparisonIds
            val atCapacity = comparison.size == 2 && !isSelected
            AlertDialog(
                onDismissRequest = { selectedProgram = null },
                title = { Text(program.nameCn) },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 450.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            program.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(university.nameCn, style = MaterialTheme.typography.bodyMedium)
                        if (atCapacity) {
                            Text("对比已选满，请先移出一个专业。", color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "专业基本信息",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        InfoRow("专业类别", program.category)
                        InfoRow("学位类型", program.degreeLevel)
                        InfoRow("学制", program.duration)

                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        Text(
                            "申请要求",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        InfoRow("国际学生学费", program.tuition)
                        InfoRow("IELTS 要求", program.ielts)
                        InfoRow("学术背景", program.academicRequirement)

                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        Text(
                            "官方信息",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        OfficialSourceLink(program.officialUrl, "查看课程官网")
                        InfoRow("资料核验日期", program.verifiedOn)

                        Spacer(Modifier.height(16.dp))
                        Text(
                            "提示：当前展示的是项目演示数据，具体招生要求、学费和学制需要以大学官方公布的信息为准。",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !isLoadingInstitutions && !atCapacity && programChoice.key in programsByKey,
                        onClick = {
                            comparisonIds = if (isSelected) {
                                ArrayList(comparisonIds - programChoice.key)
                            } else {
                                ArrayList(comparison.map(ProgramChoice::key) + programChoice.key)
                            }
                        }
                    ) {
                        Text(if (isSelected) "移出对比" else "加入对比")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedProgram = null }) {
                        Text("关闭")
                    }
                }
            )
        }

        selectedUniversity != null -> {
            val university = selectedUniversity!!
            AlertDialog(
                onDismissRequest = { selectedUniversity = null },
                title = { Text(university.nameCn) },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            university.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(university.location)
                        Spacer(Modifier.height(12.dp))
                        Text(university.description)
                        Spacer(Modifier.height(8.dp))
                        OfficialSourceLink(university.officialUrl, "查看院校官网")
                        InfoRow("资料核验日期", university.verifiedOn)
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "相关专业",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(10.dp))

                        university.programs.forEach { program ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable {
                                        selectedProgram = ProgramChoice(university, program)
                                    }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        program.nameCn,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        program.name,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "查看专业详情",
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedUniversity = null }) {
                        Text("关闭")
                    }
                }
            )
        }
    }
}

// 通用信息展示组件，放在顶层，供专业详情页面调用
@Composable
fun InfoRow(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// 快捷入口卡片
@Composable
fun QuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(16.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F172A))
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
            }
        }
    }
}

// 帖子卡片
@Composable
fun PostCard(
    title: String,
    description: String,
    category: String,
    rank: Int? = null,
    likes: Int? = null,
    onClick: () -> Unit = {}
) {
    val (catBg, catFg) = postCategoryColors(category)
    val rankColor = when (rank) {
        1 -> AccentCoral
        2 -> AccentAmber
        3 -> AccentViolet
        else -> AccentEmerald
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    rank?.let {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = rankColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "TOP $it",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                color = rankColor,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = catBg
                    ) {
                        Text(
                            category,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            color = catFg,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                likes?.let {
                    Text(
                        "♥ $it",
                        color = AccentCoral,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)

            Spacer(Modifier.height(6.dp))

            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
