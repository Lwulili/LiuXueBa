package com.example.liuxueba.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.liuxueba.PageContainer
import com.example.liuxueba.R
import com.example.liuxueba.domain.auth.AuthUser
import com.example.liuxueba.data.posts.PostsRepositoryException
import com.example.liuxueba.domain.posts.CommunityComment
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.PostsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ProfilePage(
    user: AuthUser?,
    isRestoringSession: Boolean = false,
    isUpdatingProfile: Boolean = false,
    profileError: String? = null,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onUpdateNickname: (String) -> Unit = {},
    onClearProfileError: () -> Unit = {},
    postsRepository: PostsRepository? = null,
    onRequireLogin: () -> Unit = onLoginClick
) {
    var showNicknameDialog by remember { mutableStateOf(false) }
    var contentType by remember { mutableStateOf<String?>(null) }
    var contentPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var contentComments by remember { mutableStateOf<List<CommunityComment>>(emptyList()) }
    var contentLoading by remember { mutableStateOf(false) }
    var contentError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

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
        Spacer(Modifier.height(24.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(20.dp)) {
                if (user == null) {
                    if (isRestoringSession) {
                        CircularProgressIndicator()
                    } else {
                        Text("欢迎来到留学吧", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("登录后即可发布帖子、评论和收藏内容。")
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) {
                            Text("登录 / 注册")
                        }
                    }
                } else {
                    Text(stringResource(R.string.profile_greeting, user.nickname), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("用户名：${user.username}")
                    Text(user.email)
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            onClearProfileError()
                            showNicknameDialog = true
                        },
                        enabled = !isUpdatingProfile,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isUpdatingProfile) "保存中…" else "修改昵称") }
                    profileError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onLogoutClick, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.profile_logout))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("我的功能", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        listOf("我的帖子", "我的评论", "我的收藏", "账户设置", "关于留学吧").forEach {
            ProfileItem(it, onClick = { if (it in setOf("我的帖子", "我的评论", "我的收藏")) openContent(it) })
        }
    }

    if (showNicknameDialog && user != null) {
        NicknameDialog(
            initialNickname = user.nickname,
            isSaving = isUpdatingProfile,
            onDismiss = { if (!isUpdatingProfile) showNicknameDialog = false },
            onSave = {
                onUpdateNickname(it)
                showNicknameDialog = false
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
            onDismiss = { contentType = null }
        )
    }
}

@Composable
private fun NicknameDialog(
    initialNickname: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var nickname by remember(initialNickname) { mutableStateOf(initialNickname) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改昵称") },
        text = {
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("昵称") },
                singleLine = true,
                enabled = !isSaving
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(nickname.trim()) },
                enabled = !isSaving && nickname.trim().isNotEmpty()
            ) { Text(if (isSaving) "保存中…" else "保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") } }
    )
}

@Composable
private fun ProfileItem(title: String, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(18.dp).clickable(onClick = onClick), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text("›", color = MaterialTheme.colorScheme.secondary)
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
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (!isLoading && errorMessage == null && posts.isEmpty() && comments.isEmpty()) {
                    Text("暂无内容", color = MaterialTheme.colorScheme.secondary)
                }
                posts.forEach { post ->
                    Text(post.title, style = MaterialTheme.typography.titleMedium)
                    Text(post.content, maxLines = 2)
                    Spacer(Modifier.height(12.dp))
                }
                comments.forEach { comment ->
                    Text(comment.content)
                    Text("来自：${comment.authorNickname}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}
