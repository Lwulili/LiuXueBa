package com.example.liuxueba.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.liuxueba.PageContainer
import com.example.liuxueba.R
import com.example.liuxueba.data.posts.PostsRepositoryException
import com.example.liuxueba.domain.auth.AuthUser
import com.example.liuxueba.domain.posts.CommunityComment
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.PostsRepository
import com.example.liuxueba.ui.common.TextDraft
import com.example.liuxueba.ui.theme.HeroGradientEnd
import com.example.liuxueba.ui.theme.HeroGradientMid
import com.example.liuxueba.ui.theme.HeroGradientStart
import com.example.liuxueba.ui.theme.postCategoryColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ProfilePage(
    user: AuthUser?,
    isRestoringSession: Boolean = false,
    sessionRestoreFailed: Boolean = false,
    onRetrySessionRestore: () -> Unit = {},
    isUpdatingProfile: Boolean = false,
    profileError: String? = null,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onUpdateNickname: (String) -> Unit = {},
    onClearProfileError: () -> Unit = {},
    postsRepository: PostsRepository? = null,
    onRequireLogin: () -> Unit = onLoginClick,
    onOpenPost: (CommunityPost) -> Unit = {},
    onOpenPostManagement: () -> Unit
) {
    var showNicknameDialog by rememberSaveable(user?.id) { mutableStateOf(false) }
    var requestedNicknameSave by rememberSaveable(user?.id) { mutableStateOf(false) }
    var showAccountSettingsDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var contentType by remember { mutableStateOf<String?>(null) }
    var contentPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var contentComments by remember { mutableStateOf<List<CommunityComment>>(emptyList()) }
    var contentLoading by remember { mutableStateOf(false) }
    var contentError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(requestedNicknameSave, isUpdatingProfile, profileError) {
        if (requestedNicknameSave && !isUpdatingProfile) {
            requestedNicknameSave = false
            if (profileError == null) showNicknameDialog = false
        }
    }

    fun openContent(type: String) {
        if (user == null || postsRepository == null) {
            onRequireLogin()
            return
        }
        contentType = type
        contentLoading = true
        contentError = null
        contentPosts = emptyList()
        contentComments = emptyList()
        scope.launch {
            try {
                when (type) {
                    "我的帖子" -> contentPosts = postsRepository.myPosts()
                    "我的收藏" -> contentPosts = postsRepository.myFavorites()
                    "我的评论" -> contentComments = postsRepository.myComments()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                contentError = (error as? PostsRepositoryException)?.userMessage ?: "内容加载失败，请稍后重试"
            } finally {
                contentLoading = false
            }
        }
    }

    PageContainer {
        Text("个人中心", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            "管理你的账号资料与社区互动记录",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                // Vibrant gradient top accent strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                            )
                        )
                )
                Column(Modifier.padding(20.dp)) {
                    if (user == null) {
                        if (isRestoringSession) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("正在恢复登录状态…", color = MaterialTheme.colorScheme.secondary)
                            }
                        } else {
                            Text("欢迎来到留学吧", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "登录后即可发布帖子、发表评论、点赞和收藏感兴趣的留学经验。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            if (sessionRestoreFailed) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    stringResource(R.string.auth_session_restore_failed),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = onRetrySessionRestore) { Text("重试恢复登录") }
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onLoginClick,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("登录 / 注册")
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(HeroGradientStart, HeroGradientMid)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.nickname.firstOrNull()?.uppercase() ?: "U",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(R.string.profile_greeting, user.nickname),
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    val isAdmin = user.role == "admin"
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isAdmin) Color(0xFFFFEDD5) else Color(0xFFDBEAFE)
                                    ) {
                                        Text(
                                            text = if (isAdmin) "管理员" else "普通用户",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isAdmin) Color(0xFFC2410C) else Color(0xFF1D4ED8)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${user.username} · ${user.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = {
                                    onClearProfileError()
                                    showNicknameDialog = true
                                },
                                enabled = !isUpdatingProfile,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(if (isUpdatingProfile) "保存中…" else "修改昵称") }
                            OutlinedButton(
                                onClick = onLogoutClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.profile_logout))
                            }
                        }
                        if (!showNicknameDialog) {
                            profileError?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("我的功能", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))

        if (user?.role == "admin") {
            ProfileItem(
                title = stringResource(R.string.moderation_title),
                subtitle = stringResource(R.string.moderation_profile_description),
                icon = Icons.Rounded.Settings,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenPostManagement
            )
        }

        data class MenuEntry(
            val title: String,
            val subtitle: String,
            val icon: ImageVector,
            val iconBg: Color,
            val iconTint: Color
        )

        listOf(
            MenuEntry("我的帖子", "查看你发布的社区经验与讨论", Icons.Rounded.Create, Color(0xFFDBEAFE), Color(0xFF1D4ED8)),
            MenuEntry("我的评论", "回顾你参与过的帖子回复", Icons.Rounded.Email, Color(0xFFF3E8FF), Color(0xFF7E22CE)),
            MenuEntry("我的收藏", "快速打开收藏的干货帖子", Icons.Rounded.Star, Color(0xFFFEF3C7), Color(0xFFD97706)),
            MenuEntry("账户设置", "查看当前账号信息与身份", Icons.Rounded.Settings, Color(0xFFCCFBF1), Color(0xFF0F766E)),
            MenuEntry("关于留学吧", "版本说明与项目简介", Icons.Rounded.Info, Color(0xFFFFE4E6), Color(0xFFE11D48))
        ).forEach { entry ->
            ProfileItem(
                title = entry.title,
                subtitle = entry.subtitle,
                icon = entry.icon,
                iconBg = entry.iconBg,
                iconTint = entry.iconTint,
                onClick = {
                    when (entry.title) {
                        "我的帖子", "我的评论", "我的收藏" -> openContent(entry.title)
                        "账户设置" -> if (user == null) onRequireLogin() else showAccountSettingsDialog = true
                        "关于留学吧" -> showAboutDialog = true
                    }
                }
            )
        }
    }

    if (showAccountSettingsDialog && user != null) {
        AlertDialog(
            onDismissRequest = { showAccountSettingsDialog = false },
            title = { Text("账户设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("用户名：${user.username}")
                    Text("昵称：${user.nickname}")
                    Text("邮箱：${user.email}")
                    Text("身份：${if (user.role == "admin") "管理员" else "普通用户"}")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccountSettingsDialog = false
                        onClearProfileError()
                        showNicknameDialog = true
                    }
                ) { Text("修改昵称") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountSettingsDialog = false }) { Text("关闭") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("关于留学吧") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("版本：1.0")
                    Text("留学吧是一款面向留学申请者与在读学生的经验交流与院校专业查询应用，支持账号登录、社区发帖互动及全球热门院校资料检索。")
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("知道了") }
            }
        )
    }

    if (showNicknameDialog && user != null) {
        NicknameDialog(
            initialNickname = user.nickname,
            isSaving = isUpdatingProfile,
            saveError = profileError,
            onEdit = onClearProfileError,
            onDismiss = {
                if (!isUpdatingProfile) {
                    onClearProfileError()
                    showNicknameDialog = false
                }
            },
            onSave = {
                requestedNicknameSave = true
                onUpdateNickname(it)
            }
        )
    }

    contentType?.let { type ->
        ContentDialog(
            title = type,
            posts = contentPosts,
            comments = contentComments,
            isLoading = contentLoading,
            errorMessage = contentError,
            onPostClick = { post ->
                contentType = null
                onOpenPost(post)
            },
            onDismiss = { contentType = null }
        )
    }
}

@Composable
private fun NicknameDialog(
    initialNickname: String,
    isSaving: Boolean,
    saveError: String?,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var nickname by rememberSaveable(initialNickname, stateSaver = TextDraft.Saver) {
        mutableStateOf(TextDraft(initialNickname))
    }
    val trimmed = nickname.text
    val nicknameError = when {
        nickname.rejectedPaste || (trimmed.isNotEmpty() && trimmed.length !in 2..20) -> "昵称需要 2—20 个字符"
        trimmed.any(Char::isWhitespace) -> "昵称不能包含空格"
        else -> nickname.error("昵称", 20, required = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改昵称") },
        text = {
            Column {
                OutlinedTextField(
                    value = nickname.input,
                    onValueChange = {
                        nickname = nickname.updated(it, 20)
                        if (saveError != null) onEdit()
                    },
                    label = { Text("昵称") },
                    supportingText = { Text(nicknameError ?: "2—20 个字符，不能包含空格") },
                    isError = nicknameError != null,
                    singleLine = true,
                    enabled = !isSaving
                )
                saveError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(trimmed) },
                enabled = !isSaving && trimmed.isNotEmpty() && nicknameError == null
            ) { Text(if (isSaving) "保存中…" else "保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") } }
    )
}

@Composable
private fun ProfileItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun ContentDialog(
    title: String,
    posts: List<CommunityPost>,
    comments: List<CommunityComment>,
    isLoading: Boolean,
    errorMessage: String?,
    onPostClick: (CommunityPost) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (!isLoading && errorMessage == null && posts.isEmpty() && comments.isEmpty()) {
                    Text("暂无内容", color = MaterialTheme.colorScheme.secondary)
                }
                posts.forEach { post ->
                    val (catBg, catFg) = postCategoryColors(post.category)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clickable { onPostClick(post) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(12.dp)) {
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = catFg
                                    )
                                }
                                Text(
                                    "查看帖子 ›",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                post.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                post.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                comments.forEach { comment ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(comment.content, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "发表于 ${comment.createdAt.take(10)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}
