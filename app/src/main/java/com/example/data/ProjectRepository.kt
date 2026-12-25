package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ProjectRepository(private val dao: BuildProjectDao) {
    val allProjects: Flow<List<BuildProjectEntity>> = dao.observeAll()
    val totalBuildsCount: Flow<Int> = dao.observeCount()

    suspend fun insert(project: BuildProjectEntity): Long = dao.insert(project)

    suspend fun getById(id: Long): BuildProjectEntity? = dao.getById(id)

    suspend fun delete(project: BuildProjectEntity) = withContext(Dispatchers.IO) {
        try {
            val file = File(project.apkPath)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
        dao.deleteById(project.id)
    }
}
