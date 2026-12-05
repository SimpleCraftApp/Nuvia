package com.aylinlabs.nuvia

internal const val VAULT_PAGE_SIZE = 48
internal data class VaultCatalogPage(val items: List<PrivateItem>, val hasNext: Boolean)
