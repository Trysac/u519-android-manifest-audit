package io.github.trysac.android_manifest_audit

private const val PERMISSION_PREFIX = "android.permission."
private val DANGEROUS_NAMES =
    listOf(
        "READ_CALENDAR",
        "WRITE_CALENDAR",
        "CAMERA",
        "READ_CONTACTS",
        "WRITE_CONTACTS",
        "GET_ACCOUNTS",
        "ACCESS_FINE_LOCATION",
        "ACCESS_COARSE_LOCATION",
        "ACCESS_BACKGROUND_LOCATION",
        "RECORD_AUDIO",
        "READ_PHONE_STATE",
        "READ_PHONE_NUMBERS",
        "CALL_PHONE",
        "READ_CALL_LOG",
        "WRITE_CALL_LOG",
        "ANSWER_PHONE_CALLS",
        "ADD_VOICEMAIL",
        "USE_SIP",
        "BODY_SENSORS",
        "SEND_SMS",
        "RECEIVE_SMS",
        "READ_SMS",
        "RECEIVE_WAP_PUSH",
        "RECEIVE_MMS",
        "READ_EXTERNAL_STORAGE",
        "WRITE_EXTERNAL_STORAGE",
        "ACTIVITY_RECOGNITION",
        "READ_MEDIA_IMAGES",
        "READ_MEDIA_VIDEO",
        "READ_MEDIA_AUDIO",
        "POST_NOTIFICATIONS",
        "NEARBY_WIFI_DEVICES",
        "BLUETOOTH_CONNECT",
        "BLUETOOTH_SCAN",
        "BLUETOOTH_ADVERTISE",
    )
private val DANGEROUS = DANGEROUS_NAMES.map { PERMISSION_PREFIX + it }.toSet()

/** The audit rules MAN001 to MAN006 applied to a parsed manifest. */
internal object Rules {
    fun check(
        root: Node,
        config: AuditConfig,
    ): List<Finding> {
        val found =
            root.components().flatMap { componentFindings(it) } +
                permissionFindings(root, config) +
                applicationFindings(root)
        return found.sortedWith(compareBy<Finding>({ it.line }, { it.rule }))
    }

    fun isExported(component: Node): Boolean = component.attr("exported") == "true"

    private fun componentFindings(c: Node): List<Finding> {
        val filters = c.children.filter { it.name == "intent-filter" }
        return buildList {
            if (filters.isNotEmpty() && c.attr("exported") == null) {
                add(
                    Finding(
                        "MAN001",
                        Severity.HIGH,
                        c.line,
                        c.label(),
                        "component has an intent filter but no android:exported (required from API 31)",
                    ),
                )
            }
            if (isExported(c) && !isProtected(c) && filters.none { isLauncher(it) }) {
                add(
                    Finding(
                        "MAN002",
                        Severity.HIGH,
                        c.line,
                        c.label(),
                        "component is exported without a permission",
                    ),
                )
            }
        }
    }

    private fun isProtected(c: Node): Boolean =
        !c.attr("permission").isNullOrBlank() ||
            (!c.attr("readPermission").isNullOrBlank() && !c.attr("writePermission").isNullOrBlank())

    private fun isLauncher(filter: Node): Boolean {
        val actions = filter.children.filter { it.name == "action" }.map { it.attr("name") }
        val categories = filter.children.filter { it.name == "category" }.map { it.attr("name") }
        return "android.intent.action.MAIN" in actions && "android.intent.category.LAUNCHER" in categories
    }

    private fun permissionFindings(
        root: Node,
        config: AuditConfig,
    ): List<Finding> =
        root.permissionNodes().mapNotNull { node ->
            val name = node.attr("name")
            if (name != null && name in DANGEROUS && name !in config.allowedPermissions) {
                Finding("MAN003", Severity.MEDIUM, node.line, node.label(), "dangerous permission is requested")
            } else {
                null
            }
        }

    private fun applicationFindings(root: Node): List<Finding> {
        val app = root.application() ?: return emptyList()
        return buildList {
            val backup = app.attr("allowBackup")
            val hasRules = app.attr("fullBackupContent") != null || app.attr("dataExtractionRules") != null
            if ((backup == null || backup == "true") && !hasRules) {
                add(
                    Finding(
                        "MAN004",
                        Severity.LOW,
                        app.line,
                        "application",
                        "backup is allowed without fullBackupContent or dataExtractionRules",
                    ),
                )
            }
            if (app.attr("usesCleartextTraffic") == "true") {
                add(Finding("MAN005", Severity.MEDIUM, app.line, "application", "cleartext traffic is allowed"))
            }
            if (app.attr("debuggable") == "true") {
                add(Finding("MAN006", Severity.HIGH, app.line, "application", "application is debuggable"))
            }
        }
    }
}
