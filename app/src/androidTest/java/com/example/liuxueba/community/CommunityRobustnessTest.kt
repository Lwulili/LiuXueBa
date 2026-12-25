package com.example.liuxueba.community

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.liuxueba.CommunityPage
import com.example.liuxueba.data.posts.PostsRepositoryException
import com.example.liuxueba.domain.posts.CommunityComment
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.InteractionSummary
import com.example.liuxueba.domain.posts.PostCursor
import com.example.liuxueba.domain.posts.PostsRepository
import com.example.liuxueba.ui.theme.LiuXueBaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CommunityRobustnessTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun postDraftUsesCodePointsAndCanBeRetriedAfterRestore() {
        val repository = CommunityFixture()
        val restore = StateRestorationTester(compose)
        restore.setContent {
            LiuXueBaTheme { CommunityPage(repository, isLoggedIn = true, currentUserId = "writer") }
        }
        compose.onNodeWithText("＋ 发布帖子").performClick()
        val title = field("帖子标题")
        val body = field("帖子内容")
        val publish = compose.onNodeWithText("发布")
        publish.assertIsNotEnabled()

        title.performTextReplacement("🎓".repeat(101))
        compose.onNodeWithText("标题最多 100 个字符").assertIsDisplayed()
        publish.assertIsNotEnabled()

        val validTitle = "🎓".repeat(51)
        title.performTextReplacement(" $validTitle ")
        compose.onNodeWithText("51/100").assertIsDisplayed()
        body.performScrollTo().performTextReplacement("　 ")
        compose.onNodeWithText("正文不能为空").assertExists()
        publish.assertIsNotEnabled()
        body.performTextReplacement("申请经验草稿")
        publish.assertIsEnabled()

        restore.emulateSavedInstanceStateRestore()
        title.assertExists()
        compose.onNodeWithText("51/100").assertExists()
        body.assertExists()
        publish.assertIsEnabled()
        compose.runOnIdle { repository.failNextPublish = true }
        publish.performClick()
        compose.onNodeWithText("网络连接失败，请检查网络后重试").assertIsDisplayed()
        publish.assertIsEnabled().performClick()
        compose.onNodeWithText("发布新帖子").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(validTitle to "申请经验草稿", validTitle to "申请经验草稿"), repository.publishAttempts)
            assertEquals(1, repository.published.size)
        }
    }

    @Test
    fun paginationRetriesTheSameCursorAndKeepsLoadedPosts() {
        val repository = CommunityFixture(count = 22)
        compose.setContent {
            LiuXueBaTheme { CommunityPage(repository) }
        }
        val feed = compose.onNode(hasScrollToNodeAction())
        compose.onNodeWithText("社区动态 (20)").assertIsDisplayed()
        compose.runOnIdle { repository.failNextPage = true }
        feed.performScrollToNode(hasText("加载更多"))
        compose.onNodeWithText("加载更多").performClick()
        compose.onNodeWithText("重试加载更多").assertIsDisplayed()
        feed.performScrollToNode(hasText("测试帖子 20"))
        compose.onNodeWithText("测试帖子 20").assertIsDisplayed()
        feed.performScrollToNode(hasText("重试加载更多"))
        compose.onNodeWithText("重试加载更多").performClick()
        feed.performScrollToNode(hasText("测试帖子 22"))
        compose.onNodeWithText("测试帖子 22").assertIsDisplayed()
        compose.onNodeWithText("加载更多").assertDoesNotExist()
        compose.runOnIdle {
            val cursor = PostCursor(CommunityFixture.CREATED_AT, "post-20")
            assertEquals(listOf(null, cursor, cursor), repository.pageRequests)
        }
    }

    @Test
    fun commentDraftStaysWithItsPostAcrossRestore() {
        val repository = CommunityFixture(count = 1)
        val restore = StateRestorationTester(compose)
        restore.setContent {
            LiuXueBaTheme { CommunityPage(repository, isLoggedIn = true, currentUserId = "writer") }
        }

        compose.onNodeWithText("测试帖子 1").performClick()
        val comment = field("发表评论")
        comment.performScrollTo().performTextReplacement("评论草稿 🎓")
        restore.emulateSavedInstanceStateRestore()
        comment.performScrollTo()
        compose.onNodeWithText("6/2000").assertExists()
        compose.onNodeWithText("发送评论").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("post-1" to "评论草稿 🎓"), repository.replies) }
        comment.performScrollTo()
        compose.onNodeWithText("0/2000").assertExists()
    }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasText(label))

    private class CommunityFixture(count: Int = 0) : PostsRepository {
        private val feed = (1..count).map { number -> post("post-$number", "测试帖子 $number") }
        val published = mutableListOf<CommunityPost>()
        val publishAttempts = mutableListOf<Pair<String, String>>()
        val pageRequests = mutableListOf<PostCursor?>()
        val replies = mutableListOf<Pair<String, String>>()
        var failNextPage = false
        var failNextPublish = false

        override suspend fun listPosts(limit: Int, category: String?, before: PostCursor?): List<CommunityPost> {
            pageRequests.add(before)
            if (failNextPage && before != null) {
                failNextPage = false
                throw PostsRepositoryException("网络连接失败，请检查网络后重试")
            }
            val all = (published + feed).filter { category == null || it.category == category }
            val offset = if (before == null) 0 else all.indexOfFirst { it.id == before.id } + 1
            return all.drop(offset).take(limit)
        }

        override suspend fun createPost(title: String, content: String, category: String): CommunityPost {
            publishAttempts.add(title to content)
            if (failNextPublish) {
                failNextPublish = false
                throw PostsRepositoryException("网络连接失败，请检查网络后重试")
            }
            return post("new-post", title).copy(content = content, category = category).also(published::add)
        }

        override suspend fun getPost(id: String) = (published + feed).first { it.id == id }
        override suspend fun listComments(postId: String) = replies.mapIndexedNotNull { i, (id, text) ->
            if (id == postId) reply(i, id, text) else null
        }

        override suspend fun createComment(postId: String, content: String): CommunityComment {
            return reply(replies.size, postId, content).also { replies.add(postId to content) }
        }

        override suspend fun interactionSummary() = InteractionSummary(emptySet(), emptySet())
        override suspend fun deletePost(id: String) = error("Unexpected delete")
        override suspend fun toggleLike(postId: String) = error("Unexpected like")
        override suspend fun toggleFavorite(postId: String) = error("Unexpected favorite")
        override suspend fun myPosts() = emptyList<CommunityPost>()
        override suspend fun myComments() = emptyList<CommunityComment>()
        override suspend fun myFavorites() = emptyList<CommunityPost>()

        private fun post(id: String, title: String) =
            CommunityPost(id, title, "留学经验", "申请经验", 0, "留学同学", CREATED_AT, "writer")

        private fun reply(index: Int, postId: String, content: String) =
            CommunityComment("reply-$index", postId, "留学同学", content, CREATED_AT)

        companion object {
            const val CREATED_AT = "2026-12-24T00:00:00Z"
        }
    }
}
