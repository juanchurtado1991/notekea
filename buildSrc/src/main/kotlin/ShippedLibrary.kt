import java.io.File
import java.io.Serializable

/** A library an installer carries, with the licences its POM names. */
data class ShippedLibrary(
    val group: String,
    val name: String,
    val version: String,
    val licenses: List<String>,
    val jars: List<File>
) : Serializable {
    val module: String get() = "$group:$name"
}
