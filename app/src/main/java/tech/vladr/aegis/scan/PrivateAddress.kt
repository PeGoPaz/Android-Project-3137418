package tech.vladr.aegis.scan

/** Whether a MAC address was made up by the device instead of given to it by its maker. */
fun isPrivateAddress(address: String): Boolean {
    val first = address.trim().take(2).toIntOrNull(16) ?: return false
    return first and LOCAL != 0 && first and GROUP == 0
}

private const val LOCAL = 0x02
private const val GROUP = 0x01
