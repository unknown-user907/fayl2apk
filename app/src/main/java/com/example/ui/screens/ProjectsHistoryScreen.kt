package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.apk.SourceMode
import com.example.data.BuildProjectEntity
import com.example.ui.components.ProjectBuildCard

@Composable
fun ProjectsHistoryScreen(
    projects: List<BuildProjectEntity>,
    onSaveProject: (BuildProjectEntity) -> Unit,
    onShareProject: (BuildProjectEntity) -> Unit,
    onRebuildProject: (BuildProjectEntity) -> Unit,
    onDeleteProject: (BuildProjectEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf<SourceMode?>(null) }
    var pendingDelete by remember { mutableStateOf<BuildProjectEntity?>(null) }

    val filtered = remember(projects, query, filterMode) {
        projects.filter { p ->
            val matchesMode = filterMode == null || p.sourceMode.equals(filterMode?.id, ignoreCase = true)
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                p.appName.contains(q, ignoreCase = true) ||
                p.packageName.contains(q, ignoreCase = true) ||
                p.sourceFileName.contains(q, ignoreCase = true)
            matchesMode && matchesQuery
        }
    }

    val emptyPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_projects)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.nav_history),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Jami ${projects.size} ta yig'ilgan APK • Cheksiz mahalliy arxiv",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Tozalash", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filterMode == null,
                onClick = { filterMode = null },
                label = { Text("Barchasi") },
            )
            SourceMode.entries.forEach { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = if (filterMode == mode) null else mode },
                    label = { Text(mode.label) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_projects,
                    contentDescription = stringResource(R.string.cd_empty_projects),
                    placeholder = emptyPreviewPainter,
                    error = emptyPreviewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (projects.isEmpty()) {
                        stringResource(R.string.empty_projects_title)
                    } else {
                        "Mos loyiha topilmadi"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (projects.isEmpty()) {
                        stringResource(R.string.empty_projects_desc)
                    } else {
                        "Qidiruv so'zini yoki filtrni o'zgartirib ko'ring."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { project ->
                    ProjectBuildCard(
                        project = project,
                        onSave = { onSaveProject(project) },
                        onShare = { onShareProject(project) },
                        onRebuild = { onRebuildProject(project) },
                        onDelete = { pendingDelete = project },
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Loyihani o'chirasizmi?") },
            text = { Text("${target.appName} va uning APK fayli qurilmadan o'chiriladi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.delete_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Bekor qilish")
                }
            },
        )
    }
}
