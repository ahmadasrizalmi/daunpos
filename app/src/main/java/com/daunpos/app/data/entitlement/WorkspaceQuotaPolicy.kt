package com.daunpos.app.data.entitlement

data class WorkspaceQuotaDecision(
    val writableWorkspaceIds: Set<String>,
    val readOnlyWorkspaceIds: Set<String>,
    val selectedWorkspaceId: String?
)

/**
 * Pure policy only. It never deletes a workspace or its database.
 * Existing selection is retained when it remains within the effective quota.
 */
object WorkspaceQuotaPolicy {

    fun evaluate(
        workspaceIds: List<String>,
        selectedWorkspaceId: String?,
        entitlements: EffectiveEntitlements
    ): WorkspaceQuotaDecision {
        val uniqueIds = workspaceIds.distinct()
        if (uniqueIds.isEmpty()) {
            return WorkspaceQuotaDecision(emptySet(), emptySet(), null)
        }

        val quota = entitlements.maxWorkspaces.coerceAtLeast(1)
        val selectedIsKnown = selectedWorkspaceId?.let(uniqueIds::contains) == true
        val ordered = buildList {
            if (selectedIsKnown) add(selectedWorkspaceId!!)
            uniqueIds.filterNot { it == selectedWorkspaceId }.forEach(::add)
        }
        val writable = ordered.take(quota).toSet()
        val readOnly = uniqueIds.filterNot { it in writable }.toSet()
        val effectiveSelection = selectedWorkspaceId
            ?.takeIf { it in writable }
            ?: ordered.firstOrNull { it in writable }

        return WorkspaceQuotaDecision(writable, readOnly, effectiveSelection)
    }
}
