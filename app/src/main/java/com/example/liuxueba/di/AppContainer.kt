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
    @Volatile
    private var sharedTokenStore: EncryptedTokenStore? = null

    private fun tokenStore(context: Context): EncryptedTokenStore =
        sharedTokenStore ?: synchronized(this) {
            sharedTokenStore ?: EncryptedTokenStore(context.applicationContext).also {
                sharedTokenStore = it
            }
        }

    fun authRepository(context: Context): AuthRepository {
        return RemoteAuthRepository(
            ApiClient.createAuthApi(BuildConfig.API_BASE_URL),
            tokenStore(context)
        )
    }

    fun postsRepository(context: Context): PostsRepository = RemotePostsRepository(
        ApiClient.createPostsApi(BuildConfig.API_BASE_URL),
        tokenStore(context)
    )

    fun institutionRepository(): InstitutionRepository =
        RemoteInstitutionRepository(ApiClient.createInstitutionsApi(BuildConfig.API_BASE_URL))
}
