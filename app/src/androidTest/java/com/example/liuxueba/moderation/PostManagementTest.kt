package com.example.liuxueba.moderation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.liuxueba.domain.auth.AuthUser
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.ModeratedPost
import com.example.liuxueba.domain.posts.ModerationRepository
import com.example.liuxueba.ui.moderation.PostManagementPage
import com.example.liuxueba.ui.profile.ProfilePage
import com.example.liuxueba.ui.theme.LiuXueBaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PostManagementTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onlyAdminCanOpenManagementAndTogglePostVisibility() {
        val repository = InMemoryModerationRepository()
        val student = AuthUser(
            id = "student",
            username = "student",
            email = "student@example.com",
            nickname = "留学同学",
            role = "user"
        )
        var user by mutableStateOf(student)
        compose.setContent {
            LiuXueBaTheme {
                var showManagement by remember { mutableStateOf(false) }
                if (showManagement) {
                    PostManagementPage(repository, onBack = { showManagement = false })
                } else {
                    ProfilePage(
                        user = user,
                        onLoginClick = {},
                        onLogoutClick = {},
                        onOpenPostManagement = { showManagement = true }
                    )
                }
            }
        }

        compose.onNodeWithText("个人中心").assertIsDisplayed()
        compose.onNodeWithText("帖子管理").assertDoesNotExist()
        compose.runOnIdle { user = student.copy(id = "admin", role = "admin") }
        compose.onNodeWithText("帖子管理").performScrollTo().performClick()

        compose.onNodeWithText("英国硕士申请记录").assertIsDisplayed()
        compose.onNodeWithText("可见").assertIsDisplayed()
        compose.onNodeWithText("下架").performClick()
        compose.onNodeWithText("英国硕士申请记录").assertIsDisplayed()
        compose.onNodeWithText("已下架").assertIsDisplayed()
        compose.onNodeWithText("恢复").performClick()
        compose.onNodeWithText("可见").assertIsDisplayed()
        compose.onNodeWithText("下架").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("post-1" to true, "post-1" to false), repository.updates) }

        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("个人中心").assertIsDisplayed()
    }

    private class InMemoryModerationRepository : ModerationRepository {
        val updates = mutableListOf<Pair<String, Boolean>>()
        private var entry = ModeratedPost(
            post = CommunityPost(
                id = "post-1",
                title = "英国硕士申请记录",
                content = "分享准备申请材料的一些经验。",
                category = "申请经验",
                likes = 0,
                authorNickname = "留学同学",
                createdAt = "2026-11-15T10:00:00Z"
            ),
            isHidden = false
        )

        override suspend fun listModeratedPosts(): List<ModeratedPost> = listOf(entry)

        override suspend fun setHidden(postId: String, hidden: Boolean): ModeratedPost {
            updates.add(postId to hidden)
            entry = entry.copy(isHidden = hidden)
            return entry
        }
    }
}
