package flexygames

import spock.lang.Specification
import spock.lang.Unroll

import java.time.LocalDate

class IsoWeekSpec extends Specification {

    @Unroll
    void "the ISO week of #date is week #week of #year, starting Monday #monday"() {
        expect:
        IsoWeek.of(LocalDate.parse(date)).year == year
        IsoWeek.of(LocalDate.parse(date)).week == week
        IsoWeek.of(LocalDate.parse(date)).monday == LocalDate.parse(monday)

        where:
        date         | year | week | monday
        '2026-12-21' | 2026 | 52   | '2026-12-21'
        '2026-12-27' | 2026 | 52   | '2026-12-21'
        '2026-12-28' | 2026 | 53   | '2026-12-28'
        '2026-12-31' | 2026 | 53   | '2026-12-28'
        '2027-01-01' | 2026 | 53   | '2026-12-28'
        '2027-01-03' | 2026 | 53   | '2026-12-28'
        '2027-01-04' | 2027 | 1    | '2027-01-04'
        '2026-01-01' | 2026 | 1    | '2025-12-29'
        '2025-12-28' | 2025 | 52   | '2025-12-22'
        '2025-12-29' | 2026 | 1    | '2025-12-29'
        '2020-12-31' | 2020 | 53   | '2020-12-28'
    }

    void "2026 has 53 ISO weeks and 2025 has 52"() {
        expect:
        IsoWeek.weeksInYear(2026) == 53
        IsoWeek.weeksInYear(2025) == 52
        IsoWeek.weeksInYear(2020) == 53
    }

    void "the four weeks shown on 27 December 2026 run from week 52 of 2026 into January 2027"() {
        given:
        Map first = IsoWeek.of(LocalDate.parse('2026-12-27'))

        expect:
        (0..3).collect { IsoWeek.plusWeeks(first.year as int, first.week as int, it) }.collect { [it.year, it.week] } == [
                [2026, 52], [2026, 53], [2027, 1], [2027, 2]
        ]
    }

    void "next and previous weeks cross the year boundary, including years with 53 weeks"() {
        expect:
        IsoWeek.plusWeeks(2026, 52, 1).with { [year, week] } == [2026, 53]
        IsoWeek.plusWeeks(2026, 53, 1).with { [year, week] } == [2027, 1]
        IsoWeek.plusWeeks(2027, 1, -1).with { [year, week] } == [2026, 53]
        IsoWeek.plusWeeks(2026, 1, -1).with { [year, week] } == [2025, 52]
        IsoWeek.plusWeeks(2021, 1, -1).with { [year, week] } == [2020, 53]
    }

    void "resolve keeps a valid week and rolls an out-of-range week into the neighbouring year"() {
        expect:
        IsoWeek.resolve(2026, 52).with { [year, week] } == [2026, 52]
        IsoWeek.resolve(2026, 53).monday == LocalDate.parse('2026-12-28')
        IsoWeek.resolve(2025, 53).with { [year, week] } == [2026, 1]
    }
}
