package gr.apolytikia.data

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.CRC32

/**
 * Loads the bundled assets/data/<year>.json files into Room. A year is re-imported only
 * when its file changed (new app version with new data); years no longer bundled are removed.
 */
class HymnImporter(private val assets: AssetManager, private val dao: HymnDao) {

    suspend fun importIfChanged() = withContext(Dispatchers.IO) {
        val imported = dao.datasets().associateBy { it.year }
        val bundledYears = mutableListOf<Int>()
        for (name in assets.list(ASSET_DIR).orEmpty().filter { YEAR_FILE.matches(it) }.sorted()) {
            val year = name.removeSuffix(".json").toInt()
            bundledYears += year
            val bytes = assets.open("$ASSET_DIR/$name").use { it.readBytes() }
            val checksum = CRC32().apply { update(bytes) }.value
            if (imported[year]?.checksum == checksum) continue
            val parsed = DatasetParser.parse(bytes.decodeToString())
            check(parsed.year == year) { "$name contains year ${parsed.year}" }
            dao.replaceYear(DatasetEntity(year, checksum, parsed.hymns.size, parsed.provisional), parsed.hymns, parsed.feasts)
        }
        dao.keepOnlyYears(bundledYears)
    }

    private companion object {
        const val ASSET_DIR = "data"
        val YEAR_FILE = Regex("""\d{4}\.json""")
    }
}
