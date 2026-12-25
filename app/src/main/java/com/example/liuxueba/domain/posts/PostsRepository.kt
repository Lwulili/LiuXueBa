package com.example.liuxueba.domain.posts

interface PostsRepository {
    suspend fun listPosts(
        limit: Int = 50,
        category: String? = null,
        before: PostCursor? = null
    ): List<CommunityPost>
    suspend fun getPost(id: String): CommunityPost
    suspend fun createPost(title: String, content: String, category: String): CommunityPost
    suspend fun deletePost(id: String)
    suspend fun listComments(postId: String): List<CommunityComment>
    suspend fun createComment(postId: String, content: String): CommunityComment
    suspend fun interactionSummary(): InteractionSummary
    suspend fun toggleLike(postId: String): InteractionState
    suspend fun toggleFavorite(postId: String): InteractionState
    suspend fun myPosts(): List<CommunityPost>
    suspend fun myComments(): List<CommunityComment>
    suspend fun myFavorites(): List<CommunityPost>
}

data class PostCursor(val createdAt: String, val id: String)

data class InteractionSummary(val likedPostIds: Set<String>, val favoritedPostIds: Set<String>)
data class InteractionState(val postId: String, val liked: Boolean, val favorited: Boolean, val likes: Int)
