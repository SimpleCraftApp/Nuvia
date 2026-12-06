package com.simplecraft.nuvia

internal enum class VaultMoveCopy { UNPROCESSED, FAILED, CONFIRMED, UNCERTAIN }
internal enum class VaultMoveOriginal { RETAINED, TRASHED, UNCERTAIN }

internal data class VaultMoveOutcome(val copy: VaultMoveCopy, val original: VaultMoveOriginal)

internal class VaultMoveSummary(outcomes: List<VaultMoveOutcome>) {
    val copies = outcomes.count { it.copy == VaultMoveCopy.CONFIRMED }
    val moved = outcomes.count { it.original == VaultMoveOriginal.TRASHED }
    val retained = outcomes.count { it.original == VaultMoveOriginal.RETAINED }
    val unprocessed = outcomes.count { it.copy == VaultMoveCopy.UNPROCESSED }
    val uncertain = outcomes.count { it.copy == VaultMoveCopy.UNCERTAIN || it.original == VaultMoveOriginal.UNCERTAIN }
    val complete = outcomes.isNotEmpty() && copies == outcomes.size && moved == outcomes.size
}
