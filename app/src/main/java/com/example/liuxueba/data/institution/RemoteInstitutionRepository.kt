package com.example.liuxueba.data.institution

import com.example.liuxueba.data.remote.InstitutionsApi
import com.example.liuxueba.data.remote.ProgramDto
import com.example.liuxueba.data.remote.UniversityDto
import com.example.liuxueba.domain.institution.Institution
import com.example.liuxueba.domain.institution.InstitutionProgram
import com.example.liuxueba.domain.institution.InstitutionRepository
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import java.io.IOException

class InstitutionRepositoryException(val userMessage: String) : Exception(userMessage)

class RemoteInstitutionRepository(private val api: InstitutionsApi) : InstitutionRepository {
    override suspend fun listInstitutions(keyword: String?): List<Institution> = request {
        api.list(keyword?.trim()?.takeIf(String::isNotBlank)).requireBody().map { it.toDomain() }
    }

    override suspend fun listPrograms(universityId: String): List<InstitutionProgram> = request {
        api.programs(universityId).requireBody().map { it.toDomain() }
    }

    private suspend fun <T> request(block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (error: InstitutionRepositoryException) { throw error }
    catch (_: JsonParseException) { throw InstitutionRepositoryException("院校资料格式无法读取") }
    catch (_: IOException) { throw InstitutionRepositoryException("院校资料加载失败，请检查网络") }

    private fun <T> retrofit2.Response<T>.requireBody(): T {
        if (!isSuccessful) {
            errorBody()?.close()
            throw InstitutionRepositoryException(if (code() == 404) "院校不存在" else "院校服务暂时不可用")
        }
        return body() ?: throw InstitutionRepositoryException("服务器未返回院校资料")
    }

    private fun UniversityDto.toDomain() = Institution(
        id = required(id), name = required(name), nameCn = required(nameCn), location = required(location),
        description = required(description), sourceUrl = required(sourceUrl), verifiedOn = required(verifiedOn),
        programs = programs.map { it.toDomain() }
    )

    private fun ProgramDto.toDomain() = InstitutionProgram(
        id = required(id), universityId = required(universityId), name = required(name), nameCn = required(nameCn),
        category = required(category), degreeLevel = required(degreeLevel), duration = required(duration),
        tuition = required(tuition), ielts = required(ielts), academicRequirement = required(academicRequirement),
        sourceUrl = required(sourceUrl), verifiedOn = required(verifiedOn)
    )

    private fun required(value: String?): String = value?.takeIf(String::isNotBlank)
        ?: throw InstitutionRepositoryException("院校资料不完整")
}
