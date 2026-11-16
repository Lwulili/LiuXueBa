package com.example.liuxueba.domain.institution

data class InstitutionProgram(
    val id: String,
    val universityId: String,
    val name: String,
    val nameCn: String,
    val category: String,
    val degreeLevel: String,
    val duration: String,
    val tuition: String,
    val ielts: String,
    val academicRequirement: String,
    val sourceUrl: String,
    val verifiedOn: String
)

data class Institution(
    val id: String,
    val name: String,
    val nameCn: String,
    val location: String,
    val description: String,
    val sourceUrl: String,
    val verifiedOn: String,
    val programs: List<InstitutionProgram>
)

interface InstitutionRepository {
    suspend fun listInstitutions(keyword: String? = null): List<Institution>
    suspend fun listPrograms(universityId: String): List<InstitutionProgram>
}
