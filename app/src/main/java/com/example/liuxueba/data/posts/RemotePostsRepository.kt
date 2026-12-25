package com.example.liuxueba.data.posts

import com.example.liuxueba.data.auth.TokenStore
import com.example.liuxueba.data.remote.CreatePostRequestDto
import com.example.liuxueba.data.remote.CreateCommentRequestDto
import com.example.liuxueba.data.remote.CommentDto
import com.example.liuxueba.data.remote.InteractionStateDto
import com.example.liuxueba.data.remote.PostDto
import com.example.liuxueba.data.remote.PostsApi
import com.example.liuxueba.domain.posts.CommunityPost
import com.example.liuxueba.domain.posts.CommunityComment
import com.example.liuxueba.domain.posts.InteractionState
import com.example.liuxueba.domain.posts.InteractionSummary
import com.example.liuxueba.domain.posts.ModeratedPost
import com.example.liuxueba.domain.posts.ModerationRepository
import com.example.liuxueba.domain.posts.PostCursor
import com.example.liuxueba.domain.posts.PostsRepository
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import java.io.IOException

class PostsRepositoryException(val userMessage: String, val statusCode: Int? = null) : Exception(userMessage)

class RemotePostsRepository(
    private val api: PostsApi,
    private val tokenStore: TokenStore
) : PostsRepository, ModerationRepository {
    override suspend fun listPosts(limit: Int, category: String?, before: PostCursor?): List<CommunityPost> =
        request {
            api.listPosts(limit, category, before?.createdAt, before?.id)
                .requireBody(invalidInputMessage = "分页参数不符合要求，请刷新列表")
                .map { it.toDomain() }
        }

    override suspend fun getPost(id: String): CommunityPost = request {
        api.getPost(id).requireBody().toDomain()
    }

    override suspend fun listModeratedPosts(): List<ModeratedPost> = request {
        api.listModeratedPosts(bearerToken()).requireBody(adminOnly = true).map { it.toModeratedPost() }
    }

    override suspend fun setHidden(postId: String, hidden: Boolean): ModeratedPost = request {
        val authorization = bearerToken()
        val response = if (hidden) api.hidePost(postId, authorization) else api.restorePost(postId, authorization)
        response.requireBody(adminOnly = true).toModeratedPost()
    }

    override suspend fun createPost(title: String, content: String, category: String): CommunityPost = request {
        api.createPost(bearerToken(), CreatePostRequestDto(title, content, category))
            .requireBody(invalidInputMessage = "帖子内容不符合要求，请检查长度和字符")
            .toDomain()
    }

    override suspend fun deletePost(id: String): Unit = request {
        val response = api.deletePost(id, bearerToken())
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw PostsRepositoryException(when (response.code()) {
                401 -> "登录状态已失效，请重新登录"
                403 -> "无权删除他人的帖子"
                404 -> "帖子不存在或已被删除"
                else -> "删除帖子失败，请稍后重试"
            }, response.code())
        }
    }

    override suspend fun listComments(postId: String): List<CommunityComment> = request {
        api.listComments(postId).requireBody().map { it.toDomain() }
    }

    override suspend fun createComment(postId: String, content: String): CommunityComment = request {
        api.createComment(postId, bearerToken(), CreateCommentRequestDto(content))
            .requireBody(invalidInputMessage = "评论内容不符合要求，请检查长度和字符")
            .toDomain()
    }

    override suspend fun interactionSummary(): InteractionSummary = request {
        val token = bearerToken()
        val summary = api.interactions(token).requireBody()
        InteractionSummary(summary.likedPostIds.toSet(), summary.favoritedPostIds.toSet())
    }

    override suspend fun toggleLike(postId: String): InteractionState = request {
        api.toggleLike(postId, bearerToken()).requireBody().toDomain()
    }

    override suspend fun toggleFavorite(postId: String): InteractionState = request {
        api.toggleFavorite(postId, bearerToken()).requireBody().toDomain()
    }

    override suspend fun myPosts(): List<CommunityPost> = request {
        api.myPosts(bearerToken()).requireBody().map { it.toDomain() }
    }

    override suspend fun myComments(): List<CommunityComment> = request {
        api.myComments(bearerToken()).requireBody().map { it.toDomain() }
    }

    override suspend fun myFavorites(): List<CommunityPost> = request {
        api.myFavorites(bearerToken()).requireBody().map { it.toDomain() }
    }

    private fun bearerToken(): String = "Bearer " + (tokenStore.read()?.takeIf(String::isNotBlank)
        ?: throw PostsRepositoryException("登录状态已失效，请重新登录"))

    private suspend fun <T> request(block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: PostsRepositoryException) {
        throw error
    } catch (_: JsonParseException) {
        throw PostsRepositoryException("服务器返回的数据无法读取")
    } catch (_: IOException) {
        throw PostsRepositoryException("网络连接失败，请检查网络后重试")
    }

    private fun <T> retrofit2.Response<T>.requireBody(
        adminOnly: Boolean = false,
        invalidInputMessage: String = "请求内容不符合要求"
    ): T {
        if (!isSuccessful) {
            errorBody()?.close()
            throw PostsRepositoryException(when (code()) {
                401 -> "登录状态已失效，请重新登录"
                403 -> if (adminOnly) "需要管理员权限" else "帖子服务暂时不可用，请稍后重试"
                404 -> "帖子已下架、删除或不存在"
                422 -> invalidInputMessage
                else -> "帖子服务暂时不可用，请稍后重试"
            }, code())
        }
        return body() ?: throw PostsRepositoryException("服务器未返回帖子数据")
    }

    private fun PostDto.toModeratedPost(): ModeratedPost = ModeratedPost(
        post = toDomain(),
        isHidden = isHidden ?: throw PostsRepositoryException("服务器未返回帖子的下架状态")
    )

    private fun PostDto.toDomain(): CommunityPost {
        fun required(value: String?): String = value?.takeIf(String::isNotBlank)
            ?: throw PostsRepositoryException("服务器返回的帖子信息不完整")
        return CommunityPost(
            id = required(id),
            title = required(title),
            content = required(content),
            category = required(category),
            likes = likes ?: 0,
            authorNickname = required(authorNickname),
            createdAt = required(createdAt),
            authorId = authorId.orEmpty()
        )
    }

    private fun CommentDto.toDomain(): CommunityComment {
        fun required(value: String?): String = value?.takeIf(String::isNotBlank)
            ?: throw PostsRepositoryException("服务器返回的评论信息不完整")
        return CommunityComment(
            id = required(id),
            postId = required(postId),
            authorNickname = required(authorNickname),
            content = required(content),
            createdAt = required(createdAt)
        )
    }

    private fun InteractionStateDto.toDomain(): InteractionState = InteractionState(
        postId = postId ?: throw PostsRepositoryException("服务器返回的互动信息不完整"),
        liked = liked,
        favorited = favorited,
        likes = likes
    )
}
