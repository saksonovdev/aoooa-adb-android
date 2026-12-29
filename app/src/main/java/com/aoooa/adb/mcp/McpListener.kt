package com.aoooa.adb.mcp

/** Snapshot of the bound socket, independent of preferences for the next start. */
internal data class McpListener(
    val port: Int,
    val allowLan: Boolean,
    val addresses: List<String> = emptyList()
) {
    fun pending(port: Int, lan: Boolean) = this.port != port || allowLan != lan
}
