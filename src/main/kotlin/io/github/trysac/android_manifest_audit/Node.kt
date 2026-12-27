package io.github.trysac.android_manifest_audit

/** Namespace URI of the android attributes; the prefix is never used for matching. */
internal const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

private const val MAX_NAME = 200
private val COMPONENT_TAGS = setOf("activity", "activity-alias", "service", "receiver", "provider")
private val PERMISSION_TAGS = setOf("uses-permission", "uses-permission-sdk-23")

/** A parsed XML element: its name, line and the attributes of the android namespace. */
internal class Node(
    val name: String,
    val line: Int,
    val attrs: Map<String, String>,
) {
    val children: MutableList<Node> = mutableListOf()

    fun attr(key: String): String? = attrs[key]
}

internal fun Node.application(): Node? = children.firstOrNull { it.name == "application" }

internal fun Node.components(): List<Node> = application()?.children.orEmpty().filter { it.name in COMPONENT_TAGS }

internal fun Node.permissionNodes(): List<Node> = children.filter { it.name in PERMISSION_TAGS }

internal fun Node.label(): String = (attr("name") ?: "?").take(MAX_NAME)
