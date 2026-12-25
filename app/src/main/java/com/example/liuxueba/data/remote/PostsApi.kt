package com.example.liuxueba.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PostsApi {
    @GET("me/posts")
    suspend fun myPosts(@Header("Authorization") authorization: String): Response<List<PostDto>>

    @GET("me/comments")
    suspend fun myComments(@Header("Authorization") authorization: String): Response<List<CommentDto>>

    @GET("me/favorites")
    suspend fun myFavorites(@Header("Authorization") authorization: String): Response<List<PostDto>>

    @GET("posts")
    suspend fun listPosts(
        @Query("limit") limit: Int,
        @Query("category") category: String?,
        @Query("before_created_at") beforeCreatedAt: String?,
        @Query("before_id") beforeId: String?
    ): Response<List<PostDto>>

    @GET("admin/posts")
    suspend fun listModeratedPosts(@Header("Authorization") authorization: String): Response<List<PostDto>>

    @POST("admin/posts/{postId}/hide")
    suspend fun hidePost(
        @Path("postId") postId: String,
        @Header("Authorization") authorization: String
    ): Response<PostDto>

    @POST("admin/posts/{postId}/restore")
    suspend fun restorePost(
        @Path("postId") postId: String,
        @Header("Authorization") authorization: String
    ): Response<PostDto>

    @GET("posts/{id}")
    suspend fun getPost(@Path("id") id: String): Response<PostDto>

    @POST("posts")
    suspend fun createPost(
        @Header("Authorization") authorization: String,
        @Body request: CreatePostRequestDto
    ): Response<PostDto>

    @DELETE("posts/{id}")
    suspend fun deletePost(
        @Path("id") id: String,
        @Header("Authorization") authorization: String
    ): Response<Unit>

    @GET("posts/interactions")
    suspend fun interactions(@Header("Authorization") authorization: String): Response<InteractionSummaryDto>

    @POST("posts/{postId}/like")
    suspend fun toggleLike(
        @Path("postId") postId: String,
        @Header("Authorization") authorization: String
    ): Response<InteractionStateDto>

    @POST("posts/{postId}/favorite")
    suspend fun toggleFavorite(
        @Path("postId") postId: String,
        @Header("Authorization") authorization: String
    ): Response<InteractionStateDto>

    @GET("posts/{postId}/comments")
    suspend fun listComments(@Path("postId") postId: String): Response<List<CommentDto>>

    @POST("posts/{postId}/comments")
    suspend fun createComment(
        @Path("postId") postId: String,
        @Header("Authorization") authorization: String,
        @Body request: CreateCommentRequestDto
    ): Response<CommentDto>
}

class CreatePostRequestDto(val title: String, val content: String, val category: String)
class CreateCommentRequestDto(val content: String)

data class PostDto(
    val id: String? = null,
    val title: String? = null,
    val content: String? = null,
    val category: String? = null,
    @SerializedName("author_id") val authorId: String? = null,
    @SerializedName("author_nickname") val authorNickname: String? = null,
    val likes: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("is_hidden") val isHidden: Boolean? = null
)

data class CommentDto(
    val id: String? = null,
    @SerializedName("post_id") val postId: String? = null,
    @SerializedName("author_nickname") val authorNickname: String? = null,
    val content: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class InteractionSummaryDto(
    @SerializedName("liked_post_ids") val likedPostIds: List<String> = emptyList(),
    @SerializedName("favorited_post_ids") val favoritedPostIds: List<String> = emptyList()
)

data class InteractionStateDto(
    @SerializedName("post_id") val postId: String? = null,
    val liked: Boolean = false,
    val favorited: Boolean = false,
    val likes: Int = 0
)
