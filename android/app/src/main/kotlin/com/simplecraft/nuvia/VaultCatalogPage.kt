package com.simplecraft.nuvia

internal const val VAULT_PAGE_SIZE = 48
internal data class VaultCatalogPage(val items: List<PrivateItem>, val hasNext: Boolean)
internal data class VaultPageSeek(val anchor: PrivateItem, val backwards: Boolean)
