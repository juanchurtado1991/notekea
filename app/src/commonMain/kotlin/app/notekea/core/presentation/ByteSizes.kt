package app.notekea.core.presentation

private const val BYTES_PER_KB = 1_000L
private const val BYTES_PER_MB = 1_000_000L
private const val BYTES_PER_GB = 1_000_000_000L
private const val TENTHS = 10

/** Gigabytes of 10⁹ with one decimal ("2.7 GB"), or megabytes under a tenth of a gigabyte. */
fun formatBytes(bytes: Long): String = when {
    bytes < BYTES_PER_GB / TENTHS -> "${rounded(bytes, BYTES_PER_MB)} MB"
    else -> "${oneDecimal(bytes, BYTES_PER_GB)} GB"
}

/** A download speed in the largest unit that keeps it above 1, with one decimal: "24.5 MB/s", "850 KB/s". */
fun formatSpeed(bytesPerSecond: Long): String = when {
    bytesPerSecond >= BYTES_PER_GB -> "${oneDecimal(bytesPerSecond, BYTES_PER_GB)} GB/s"
    bytesPerSecond >= BYTES_PER_MB -> "${oneDecimal(bytesPerSecond, BYTES_PER_MB)} MB/s"
    else -> "${rounded(bytesPerSecond, BYTES_PER_KB)} KB/s"
}

private fun oneDecimal(value: Long, unit: Long): String {
    val tenths = rounded(value * TENTHS, unit)
    return "${tenths / TENTHS}.${tenths % TENTHS}"
}

private fun rounded(value: Long, unit: Long): Long = (value + unit / 2) / unit
