package com.example.liuxueba.ui.institution

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.liuxueba.ProgramInfo
import com.example.liuxueba.UniversityInfo

internal data class ProgramChoice(val university: UniversityInfo, val program: ProgramInfo) {
    val key = program.id?.let { "program:$it" } ?: "sample:${university.name}/${program.name}"
}

@Composable
internal fun ProgramComparisonBar(choices: List<ProgramChoice>, onOpen: () -> Unit, onClear: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text("专业对比（${choices.size}/2）", style = MaterialTheme.typography.titleSmall)
                if (choices.isEmpty()) {
                    Text("从专业详情加入", style = MaterialTheme.typography.bodySmall)
                }
                choices.singleOrNull()?.let { choice ->
                    Text(
                        "${choice.university.nameCn} · ${choice.program.nameCn}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (choices.isNotEmpty()) {
                TextButton(onClick = onClear) { Text("清空") }
            }
            if (choices.size == 2) {
                TextButton(onClick = onOpen) { Text("查看对比") }
            }
        }
    }
}

@Composable
internal fun ProgramComparisonDialog(first: ProgramChoice, second: ProgramChoice, onClose: () -> Unit) {
    val firstProgram = first.program
    val secondProgram = second.program
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("硕士专业对比") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ComparisonProgramHeader(first, Modifier.weight(1f))
                    ComparisonProgramHeader(second, Modifier.weight(1f))
                }
                ComparisonField("学位类型", firstProgram.degreeLevel, secondProgram.degreeLevel)
                ComparisonField("学制", firstProgram.duration, secondProgram.duration)
                ComparisonField("国际学生学费", firstProgram.tuition, secondProgram.tuition)
                ComparisonField("IELTS 要求", firstProgram.ielts, secondProgram.ielts)
                ComparisonField("学术背景", firstProgram.academicRequirement, secondProgram.academicRequirement)
                ComparisonField("资料核验日期", firstProgram.verifiedOn, secondProgram.verifiedOn)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OfficialSourceLink(
                        url = firstProgram.officialUrl,
                        label = "课程官网",
                        modifier = Modifier.weight(1f),
                        accessibleLabel = "${first.university.nameCn}课程官网",
                        openUri = uriHandler::openUri
                    )
                    OfficialSourceLink(
                        url = secondProgram.officialUrl,
                        label = "课程官网",
                        modifier = Modifier.weight(1f),
                        accessibleLabel = "${second.university.nameCn}课程官网",
                        openUri = uriHandler::openUri
                    )
                }
                Text(
                    "演示资料，申请要求和学费以院校官网为准。",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("关闭") } }
    )
}

@Composable
private fun ComparisonProgramHeader(choice: ProgramChoice, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(choice.university.nameCn, style = MaterialTheme.typography.labelMedium)
        Text(choice.program.nameCn, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun ComparisonField(label: String, first: String, second: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HorizontalDivider()
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(first, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(second, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun OfficialSourceLink(
    url: String,
    label: String,
    modifier: Modifier = Modifier,
    accessibleLabel: String = label,
    openUri: (String) -> Unit = LocalUriHandler.current::openUri
) {
    val uri = remember(url) { Uri.parse(url.trim()) }
    val isWebUrl = !uri.host.isNullOrBlank() && (uri.scheme == "https" || uri.scheme == "http")
    var openFailed by remember(url) { mutableStateOf(false) }
    Column(modifier) {
        if (isWebUrl) {
            TextButton(
                modifier = Modifier.semantics { contentDescription = accessibleLabel },
                onClick = {
                    openFailed = try {
                        openUri(uri.toString())
                        false
                    } catch (_: IllegalArgumentException) {
                        true
                    }
                }
            ) { Text(label) }
            if (openFailed) {
                Text("无法打开链接", color = MaterialTheme.colorScheme.error)
            }
        } else {
            Text("暂无官网链接", style = MaterialTheme.typography.bodySmall)
        }
    }
}
