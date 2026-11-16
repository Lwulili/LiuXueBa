package com.example.liuxueba.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface InstitutionsApi {
    @GET("institutions")
    suspend fun list(@Query("keyword") keyword: String? = null): Response<List<UniversityDto>>

    @GET("institutions/{id}/programs")
    suspend fun programs(@Path("id") universityId: String): Response<List<ProgramDto>>
}

data class UniversityDto(
    val id: String? = null,
    val name: String? = null,
    @SerializedName("name_cn") val nameCn: String? = null,
    val location: String? = null,
    val description: String? = null,
    @SerializedName("source_url") val sourceUrl: String? = null,
    @SerializedName("verified_on") val verifiedOn: String? = null,
    val programs: List<ProgramDto> = emptyList()
)

data class ProgramDto(
    val id: String? = null,
    @SerializedName("university_id") val universityId: String? = null,
    val name: String? = null,
    @SerializedName("name_cn") val nameCn: String? = null,
    val category: String? = null,
    @SerializedName("degree_level") val degreeLevel: String? = null,
    val duration: String? = null,
    val tuition: String? = null,
    val ielts: String? = null,
    @SerializedName("academic_requirement") val academicRequirement: String? = null,
    @SerializedName("source_url") val sourceUrl: String? = null,
    @SerializedName("verified_on") val verifiedOn: String? = null
)
