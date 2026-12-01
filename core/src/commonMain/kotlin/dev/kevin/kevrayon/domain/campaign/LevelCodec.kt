package dev.kevin.kevrayon.domain.campaign

import dev.kevin.kevrayon.domain.model.Good
import dev.kevin.kevrayon.domain.model.Level
import dev.kevin.kevrayon.domain.model.Shelf

/**
 * Un niveau en une ligne de texte, pour figer la route dans le code :
 * `C|ab./c.a|2:bbc/a..` — `C` (fond caché) ou `V` (fond visible), puis une étagère par champ :
 * un éventuel nombre de paniers avant ouverture suivi de `:`, puis ses rangées de l'avant vers le fond,
 * séparées par `/`, trois caractères chacune (`.` pour une place vide).
 */
object LevelCodec {
    fun encode(level: Level): String =
        (if (level.hidden) "C" else "V") + "|" +
            level.shelves.joinToString("|") { shelf ->
                val lock = if (shelf.lock > 0) "${shelf.lock}:" else ""
                lock + shelf.layers.joinToString("/") { row -> row.joinToString("") { (it?.code ?: EMPTY).toString() } }
            }

    /** Relit un niveau ; `null` si le texte est abîmé. */
    fun decode(text: String): Level? {
        val fields = text.split("|")
        if (fields.size < 2 || fields[0] !in setOf("C", "V")) return null
        val shelves =
            fields.drop(1).map { field ->
                val colon = field.indexOf(':')
                val lock = if (colon >= 0) field.substring(0, colon).toIntOrNull() ?: return null else 0
                val rows =
                    field.substring(colon + 1).split("/").map { row ->
                        if (row.length != Level.WIDTH) return null
                        row.map { c -> if (c == EMPTY) null else Good.of(c) ?: return null }
                    }
                Shelf(rows, lock)
            }
        return Level(shelves, fields[0] == "C")
    }

    private const val EMPTY = '.'
}
