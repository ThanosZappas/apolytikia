package gr.apolytikia.data

import org.json.JSONObject
import java.time.LocalDate

data class ParsedDataset(
    val year: Int,
    val dayCount: Int,
    val hymns: List<HymnEntity>,
    val feasts: List<FeastEntity> = emptyList(),
    /** Built from an earlier year until saint.gr serves this one (scraper/provisional_year.py). */
    val provisional: Boolean = false,
)

/** Parses one year file written by scraper/build.py (schemaVersion 1). */
object DatasetParser {
    private const val SCHEMA_VERSION = 1

    fun parse(json: String): ParsedDataset {
        val root = JSONObject(json)
        val schema = root.getInt("schemaVersion")
        require(schema == SCHEMA_VERSION) { "unsupported schemaVersion $schema" }
        val year = root.getInt("year")
        val days = root.getJSONArray("days")
        val hymns = ArrayList<HymnEntity>()
        for (i in 0 until days.length()) {
            val day = days.getJSONObject(i)
            val date = LocalDate.of(year, day.getInt("month"), day.getInt("day"))
            val list = day.getJSONArray("hymns")
            for (j in 0 until list.length()) {
                val hymn = list.getJSONObject(j)
                val position = hymn.getInt("order")
                require(position == j) { "$date: hymn order $position at index $j" }
                hymns += HymnEntity(
                    year = year,
                    month = date.monthValue,
                    day = date.dayOfMonth,
                    position = position,
                    name = hymn.getString("name"),
                    toneLine = hymn.getString("toneLine"),
                    text = hymn.getString("text"),
                )
            }
        }
        // Optional: files written before the feast list was added have none.
        val feastArray = root.optJSONArray("feasts")
        val feasts = (0 until (feastArray?.length() ?: 0)).map { i ->
            val feast = feastArray!!.getJSONObject(i)
            val date = LocalDate.of(year, feast.getInt("month"), feast.getInt("day"))
            FeastEntity(year, date.monthValue, date.dayOfMonth, feast.getString("name"))
        }
        return ParsedDataset(year, days.length(), hymns, feasts, root.optBoolean("provisional", false))
    }
}
