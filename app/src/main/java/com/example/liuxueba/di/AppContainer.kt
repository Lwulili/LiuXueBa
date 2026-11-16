package com.example.liuxueba.di

import com.example.liuxueba.BuildConfig
import com.example.liuxueba.data.auth.RemoteAuthRepository
import com.example.liuxueba.data.auth.EncryptedTokenStore
import com.example.liuxueba.data.posts.RemotePostsRepository
import com.example.liuxueba.data.remote.ApiClient
import com.example.liuxueba.domain.auth.AuthRepository
import com.example.liuxueba.domain.posts.PostsRepository
import com.example.liuxueba.data.institution.RemoteInstitutionRepository
import com.example.liuxueba.domain.institution.InstitutionRepository
import android.content.Context

/** Production dependency assembly; presentation depends only on the domain interface. */
object AppContainer {
    fun authRepository(context: Context): AuthRepository {
        val tokenStore = EncryptedTokenStore(context.applicationContext)
        return RemoteAuthRepository(
            ApiClient.createAuthApi(BuildConfig.API_BASE_URL),
            tokenStore
        )
    }

    fun postsRepository(context: Context): PostsRepository = RemotePostsRepository(
        ApiClient.createPostsApi(BuildConfig.API_BASE_URL),
        EncryptedTokenStore(context.applicationContext)
    )

    fun institutionRepository(): InstitutionRepository =
        RemoteInstitutionRepository(ApiClient.createInstitutionsApi(BuildConfig.API_BASE_URL))
}
