package com.example.liuxueba.ui.moderation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.liuxueba.R
import com.example.liuxueba.data.posts.PostsRepositoryException
import com.example.liuxueba.domain.posts.ModeratedPost
import com.example.liuxueba.domain.posts.ModerationRepository
import com.example.liuxueba.ui.theme.AppBackgroundLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostManagementPage(repository: ModerationRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf<List<ModeratedPost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var reloadVersion by remember { mutableIntStateOf(0) }
    var pendingPostId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repository, reloadVersion) {
        isLoading = true
        errorMessage = null
        try {
            posts = repository.listModeratedPosts()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            posts = emptyList()
            errorMessage = (error as? PostsRepositoryException)?.userMessage
                ?: context.getString(R.string.moderation_load_failed)
        } finally {
            isLoading = false
        }
    }

    fun changeVisibility(post: ModeratedPost) {
        if (isLoading || pendingPostId != null) return
        pendingPostId = post.post.id
        errorMessage = null
        scope.launch {
            try {
                val updated = repository.setHidden(post.post.id, hidden = !post.isHidden)
                posts = posts.map { if (it.post.id == post.post.id) updated else it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage = (error as? PostsRepositoryException)?.userMessage
                    ?: context.getString(R.string.moderation_update_failed)
            } finally {
                pendingPostId = null
            }
        }
    }

    val isBusy = isLoading || pendingPostId != null
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.moderation_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.moderation_back)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            isLoading = true
                            reloadVersion++
                        },
                        enabled = !isBusy
                    ) { Text(stringResource(R.string.moderation_refresh)) }
                }
            )
        }
    ) { padding ->
        AppBackgroundLayer(Modifier.padding(padding)) {
            Column(Modifier.fillMaxSize()) {
                if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                errorMessage?.let { message ->
                    Text(
                        message,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!isLoading && posts.isEmpty() && errorMessage == null) {
                    Text(
                        stringResource(R.string.moderation_empty),
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(posts, key = { it.post.id }) { post ->
                        ModeratedPostCard(
                            moderatedPost = post,
                            isSaving = pendingPostId == post.post.id,
                            actionEnabled = !isBusy,
                            onToggleVisibility = { changeVisibility(post) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeratedPostCard(
    moderatedPost: ModeratedPost,
    isSaving: Boolean,
    actionEnabled: Boolean,
    onToggleVisibility: () -> Unit
) {
    val post = moderatedPost.post
    val hidden = moderatedPost.isHidden
    val colors = MaterialTheme.colorScheme
    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                post.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(
                    R.string.moderation_post_metadata,
                    post.authorNickname,
                    post.category,
                    post.createdAt.take(10)
                ),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                post.content,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hidden) colors.errorContainer else colors.secondaryContainer,
                    contentColor = if (hidden) colors.onErrorContainer else colors.onSecondaryContainer
                ) {
                    Text(
                        stringResource(if (hidden) R.string.moderation_hidden else R.string.moderation_visible),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                FilledTonalButton(onClick = onToggleVisibility, enabled = actionEnabled) {
                    Text(stringResource(when {
                        isSaving -> R.string.moderation_saving
                        hidden -> R.string.moderation_restore
                        else -> R.string.moderation_hide
                    }))
                }
            }
        }
    }
}
