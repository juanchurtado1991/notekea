package app.notekea.chat.eval.web

import java.io.File

/** Pages the web exams plant: each file's first line is the address it stands for, the rest its HTML. */
internal object PlantedPages {
    val folder = File("src/jvmTest/resources/web-exams/pages")

    fun all(): Map<String, String> = folder
        .listFiles()
        .orEmpty()
        .filter { it.isFile }
        .associate { file ->
            val text = file.readText()
            text.substringBefore(delimiter = '\n').trim() to text.substringAfter('\n')
        }
}
