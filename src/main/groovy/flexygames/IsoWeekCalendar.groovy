package flexygames

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields

/**
 * ISO-8601 weeks (Monday to Sunday) for the My sessions page.
 * Calendar.WEEK_OF_YEAR follows the JVM locale: with the English default used at boot,
 * the last days of December can already be week 1 of the next year while Calendar.YEAR
 * is still the current year, and the page then jumps back to the first week of January.
 */
class IsoWeekCalendar {

	static final ZoneId ZONE = ZoneId.of('Europe/Paris')
	private static final WeekFields ISO = WeekFields.ISO

	static LocalDate today() {
		LocalDate.now(ZONE)
	}

	static Map of(LocalDate date) {
		[
			year  : date.get(ISO.weekBasedYear()),
			week  : date.get(ISO.weekOfWeekBasedYear()),
			monday: date.with(DayOfWeek.MONDAY)
		]
	}

	static Map current() {
		of(today())
	}

	static int weeksInYear(int weekBasedYear) {
		// 28 December is always in the last ISO week of its week-based year
		LocalDate.of(weekBasedYear, 12, 28).get(ISO.weekOfWeekBasedYear())
	}

	/** Monday of the given ISO week. A week outside 1..weeksInYear rolls into the neighbouring year. */
	static LocalDate mondayOf(int weekBasedYear, int week) {
		LocalDate.of(weekBasedYear, 1, 4).with(DayOfWeek.MONDAY).plusWeeks(week - 1)
	}

	static Map resolve(int weekBasedYear, int week) {
		of(mondayOf(weekBasedYear, week))
	}

	static Map plusWeeks(int weekBasedYear, int week, int delta) {
		of(mondayOf(weekBasedYear, week).plusWeeks(delta))
	}

	static Date startOfDay(LocalDate date) {
		Date.from(date.atStartOfDay(ZONE).toInstant())
	}
}
