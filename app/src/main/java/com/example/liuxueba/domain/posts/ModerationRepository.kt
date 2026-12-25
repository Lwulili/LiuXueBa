package com.example.liuxueba.domain.posts

interface ModerationRepository {
    suspend fun listModeratedPosts(): List<ModeratedPost>
    suspend fun setHidden(postId: String, hidden: Boolean): ModeratedPost
}

data class ModeratedPost(val post: CommunityPost, val isHidden: Boolean)
