package com.cch.momentmark.data.repository

import androidx.room.withTransaction
import com.cch.momentmark.data.local.GroupDao
import com.cch.momentmark.data.local.GroupEntity
import com.cch.momentmark.data.local.MomentDao
import com.cch.momentmark.data.local.TaskDao
import com.cch.momentmark.data.local.MomentMarkDatabase
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Group(
    val id: String,
    val name: String,
    val colorToken: String,
    val sortOrder: Int,
    /** Persisted emoji or legacy semantic key; changing order never changes the icon. */
    val iconKey: String = "default",
)

interface GroupRepositoryPort {
    fun observeAll(): Flow<List<Group>> = kotlinx.coroutines.flow.emptyFlow()
    suspend fun create(name: String): Result<Group> = Result.failure(UnsupportedOperationException())
    suspend fun create(name: String, iconKey: String): Result<Group> = create(name)
    suspend fun rename(id: String, name: String): Result<Unit> = Result.failure(UnsupportedOperationException())
    suspend fun reorder(orderedIds: List<String>): Result<Unit> = Result.failure(UnsupportedOperationException())
    suspend fun dissolve(id: String): Result<Unit> = Result.failure(UnsupportedOperationException())
}

class GroupRepository(
    private val database: MomentMarkDatabase,
    private val groupDao: GroupDao,
    private val momentDao: MomentDao,
    private val taskDao: TaskDao,
    private val nowMillis: () -> Long,
) : GroupRepositoryPort {
    override fun observeAll(): Flow<List<Group>> =
        groupDao.observeAll().map { list -> list.map { it.toGroup() } }

    override suspend fun create(name: String): Result<Group> = create(name, GroupCatalog.iconKey(name))

    override suspend fun create(name: String, iconKey: String): Result<Group> = runCatching {
        val normalized = name.trim()
        require(normalized.isNotEmpty()) { "分组名称不能为空。" }
        val normalizedIcon = iconKey.trim()
        require(normalizedIcon.isNotEmpty()) { "请选择分组表情。" }
        database.withTransaction {
            require(groupDao.findByNormalizedName(normalized) == null) { "分组名称已存在。" }
            val now = nowMillis()
            val sortOrder = groupDao.nextSortOrder()
            val entity = GroupEntity(
                id = UUID.randomUUID().toString(), name = normalized,
                colorToken = COLOR_TOKENS[sortOrder % COLOR_TOKENS.size],
                sortOrder = sortOrder, createdAt = now, updatedAt = now,
                iconKey = normalizedIcon,
            )
            groupDao.insert(entity)
            entity.toGroup()
        }
    }

    override suspend fun rename(id: String, name: String): Result<Unit> = runCatching {
        val normalized = name.trim()
        require(normalized.isNotEmpty()) { "分组名称不能为空。" }
        database.withTransaction {
            val existing = groupDao.findByNormalizedName(normalized)
            require(existing == null || existing.id == id) { "分组名称已存在。" }
            require(groupDao.findById(id) != null) { "分组不存在。" }
            // Old names and builtin short IDs must keep following this same group after a rename.
            replaceAliases(id, id)
            groupDao.rename(id, normalized, nowMillis())
        }
    }

    override suspend fun reorder(orderedIds: List<String>): Result<Unit> = runCatching {
        orderedIds.forEachIndexed { index, id -> groupDao.updateSortOrder(id, index, nowMillis()) }
    }

    override suspend fun dissolve(id: String): Result<Unit> = runCatching {
        database.withTransaction {
            require(groupDao.findById(id) != null) { "分组不存在。" }
            replaceAliases(id, null)
            groupDao.delete(id)
        }
    }

    private suspend fun replaceAliases(id: String, replacement: String?) {
        val groups = groupDao.getAll().map { it.toGroup() }
        groupDao.referencedGroups().forEach { reference ->
            if (GroupCatalog.resolve(reference, groups)?.id == id && reference != replacement) {
                groupDao.replaceMomentGroup(reference, replacement)
                groupDao.replaceTaskGroup(reference, replacement)
                groupDao.replaceRepeatGroup(reference, replacement)
            }
        }
    }

    companion object {
        val COLOR_TOKENS = listOf("manaPurple", "amber", "hpRed", "goldInk", "xpBlue")
    }
}

private fun GroupEntity.toGroup() = Group(id, name, colorToken, sortOrder, iconKey)
