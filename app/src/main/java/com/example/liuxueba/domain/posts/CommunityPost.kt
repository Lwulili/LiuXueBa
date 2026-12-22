package com.example.liuxueba.domain.posts

data class CommunityPost(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    val likes: Int,
    val authorNickname: String,
    val createdAt: String,
    val authorId: String = ""
)

data class CommunityComment(
    val id: String,
    val postId: String,
    val authorNickname: String,
    val content: String,
    val createdAt: String
)
