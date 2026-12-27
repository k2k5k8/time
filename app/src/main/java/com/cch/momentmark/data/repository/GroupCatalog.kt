package com.cch.momentmark.data.repository

/** One identity/name/icon catalog for the form, drawer and cards, including pre-Room references. */
object GroupCatalog {
    val defaults: List<Group> = listOf(
        builtin("study", "学业", "manaPurple", 0),
        builtin("heart", "生活", "hpRed", 1),
        builtin("travel", "旅行", "xpBlue", 2),
        builtin("work", "工作", "amber", 3),
        builtin("family", "家庭", "goldInk", 4),
        builtin("health", "健康", "hpRed", 5),
        builtin("memory", "纪念", "manaPurple", 6),
        builtin("inspire", "灵感", "goldInk", 7),
    )

    private fun builtin(id: String, name: String, color: String, order: Int) =
        Group(id, name, color, Int.MAX_VALUE - 8 + order, iconKey = id)

    /** Real IDs win over names; a persisted group with a builtin name owns its old short ID too. */
    fun resolve(reference: String?, groups: List<Group>): Group? {
        val value = reference?.trim()?.takeIf(String::isNotEmpty) ?: return null
        groups.firstOrNull { it.id == value }?.let { return it }
        groups.firstOrNull { it.name.equals(value, ignoreCase = true) }?.let { return it }
        val builtin = defaults.firstOrNull {
            it.id.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        } ?: return null
        return groups.firstOrNull { it.name.equals(builtin.name, ignoreCase = true) }
            ?: groups.firstOrNull { it.id == builtin.id }
            ?: builtin
    }

    private val uuid = Regex("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}")

    fun displayName(reference: String): String =
        if (uuid.matches(reference)) "未命名分组 · ${reference.takeLast(4)}" else reference

    /** Keep stored routes first, builtins second and old free-form names last, even on repeated merges. */
    fun availableGroups(groups: List<Group>, references: List<String?> = emptyList()): List<Group> {
        val result = groups.sortedBy { it.sortOrder }.toMutableList()
        defaults.forEach { builtin ->
            if (resolve(builtin.name, groups)?.id == builtin.id && result.none { it.id == builtin.id }) {
                result += builtin
            }
        }
        references.forEach { reference ->
            val value = reference?.trim()?.takeIf(String::isNotEmpty) ?: return@forEach
            if (resolve(value, result) == null) {
                result += Group(value, displayName(value), "manaPurple", Int.MAX_VALUE, "default")
            }
        }
        return result
    }

    fun iconKey(reference: String?): String = resolve(reference, emptyList())?.iconKey ?: "default"
}
