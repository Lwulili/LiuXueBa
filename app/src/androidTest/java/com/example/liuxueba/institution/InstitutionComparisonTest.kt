package com.example.liuxueba.institution

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.example.liuxueba.InstitutionPage
import com.example.liuxueba.domain.institution.Institution
import com.example.liuxueba.domain.institution.InstitutionProgram
import com.example.liuxueba.domain.institution.InstitutionRepository
import com.example.liuxueba.ui.theme.LiuXueBaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InstitutionComparisonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun comparesSameNamedProgramsAcrossSchoolsAndKeepsSelectionAfterRestore() {
        val repository = Catalog()
        val restoration = StateRestorationTester(compose)
        val openedSources = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedSources.add(uri)
            }
        }
        restoration.setContent {
            LiuXueBaTheme {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    InstitutionPage(repository)
                }
            }
        }

        compose.onNodeWithText("专业").performClick()
        openProgram("　 星河大学 ")
        compose.onNodeWithText("加入对比").performClick()
        compose.onNodeWithText("关闭").performClick()
        compose.onNodeWithText("专业对比（1/2）").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        awaitText("专业对比（1/2）")
        openProgram("远山大学")
        compose.onNodeWithText("加入对比").performClick()
        compose.onNodeWithText("关闭").performClick()
        openProgram("松林大学")
        compose.onNodeWithText("加入对比").assertIsNotEnabled()
        compose.onNodeWithText("关闭").performClick()

        compose.onNodeWithText("查看对比").performClick()
        compose.onNodeWithText("硕士专业对比").assertIsDisplayed()
        compose.onNodeWithText("星河大学").assertIsDisplayed()
        compose.onNodeWithText("远山大学").assertIsDisplayed()
        compose.onNodeWithText("1 年").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2 年").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("星河大学课程官网")
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.runOnIdle { assertEquals(listOf("https://example.org/river/computing"), openedSources) }

        compose.onNodeWithText("关闭").performClick()
        openProgram("远山大学")
        compose.onNodeWithText("移出对比").performClick()
        compose.onNodeWithText("关闭").performClick()
        compose.onNodeWithText("专业对比（1/2）").assertIsDisplayed()
        compose.onNodeWithText("清空").performClick()
        compose.onNodeWithText("专业对比（0/2）").assertIsDisplayed()
    }

    @Test
    fun pastedUniversityNameTrimsWhitespaceAndOverlongSearchCanBeCorrected() {
        compose.setContent { LiuXueBaTheme { InstitutionPage(Catalog()) } }
        val searchField = compose.onNode(hasSetTextAction())
        val universityCard = hasText("星河大学") and !hasSetTextAction()

        searchField.performTextReplacement("　星河大学 ")
        compose.onNode(universityCard).assertIsDisplayed()

        searchField.performTextReplacement("9".repeat(300))
        compose.waitUntil(5_000) {
            compose.onNodeWithText("搜索词最多 80 个字符").isDisplayed() &&
                !compose.onNode(universityCard).isDisplayed()
        }

        searchField.performTextReplacement("星河大学")
        compose.onNodeWithText("搜索词最多 80 个字符").assertDoesNotExist()
        compose.onNode(universityCard).assertIsDisplayed()
    }

    private fun openProgram(school: String) {
        compose.onNode(hasSetTextAction()).performTextReplacement(school)
        awaitText("计算机科学硕士")
        compose.onNodeWithText("计算机科学硕士").performClick()
    }

    private fun awaitText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private class Catalog : InstitutionRepository {
        private val schools = listOf(
            school("river", "星河大学", "1 年"),
            school("mountain", "远山大学", "2 年"),
            school("pine", "松林大学", "9 月")
        )

        override suspend fun listInstitutions(keyword: String?) = schools

        override suspend fun listPrograms(universityId: String) =
            schools.first { it.id == universityId }.programs

        private fun school(id: String, name: String, duration: String) = Institution(
            id = id,
            name = id,
            nameCn = name,
            location = "英国",
            description = "测试院校资料",
            sourceUrl = "https://example.org/$id",
            verifiedOn = "2026-01-15",
            programs = listOf(
                InstitutionProgram(
                    id = "$id-computing",
                    universityId = id,
                    name = "MSc Computer Science",
                    nameCn = "计算机科学硕士",
                    category = "计算机与信息技术",
                    degreeLevel = "硕士",
                    duration = duration,
                    tuition = "以官网为准",
                    ielts = "7.0",
                    academicRequirement = "计算机相关背景",
                    sourceUrl = "https://example.org/$id/computing",
                    verifiedOn = "2026-01-15"
                )
            )
        )
    }
}
