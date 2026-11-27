package gr.apolytikia.data

import gr.apolytikia.domain.Hymn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

/** Read access to the imported hymns. */
class HymnRepository(private val dao: HymnDao) {

    /** Years that have bundled data, ascending. Empty until the first import finishes. */
    val availableYears: Flow<List<Int>> = dao.years()

    /** Years whose data is provisional (built from an earlier year). */
    val provisionalYears: Flow<Set<Int>> = dao.provisionalYears().map { it.toSet() }

    /** The great feasts of [month] (dates only). */
    fun feastDays(month: YearMonth): Flow<Set<LocalDate>> =
        dao.feastsIn(month.year, month.monthValue).map { rows -> rows.map { LocalDate.of(it.year, it.month, it.day) }.toSet() }

    /** The great feast on [date], if any (its name). */
    fun feastOn(date: LocalDate): Flow<String?> = dao.feastNameOn(date.year, date.monthValue, date.dayOfMonth)

    fun hymnsOn(date: LocalDate): Flow<List<Hymn>> =
        dao.hymnsOn(date.year, date.monthValue, date.dayOfMonth).map { rows ->
            rows.map { Hymn(it.position, it.name, it.toneLine, it.text) }
        }
}
