package flexygames

import spock.lang.Specification
import spock.lang.Unroll

class UserCleanupServiceSpec extends Specification {

    UserCleanupService service = new UserCleanupService()

    void "a missing months value falls back to the default"() {
        expect:
        service.parseMonths(null) == UserCleanupService.DEFAULT_MONTHS
        service.parseMonths('') == UserCleanupService.DEFAULT_MONTHS
        service.parseMonths('  ') == UserCleanupService.DEFAULT_MONTHS
    }

    @Unroll
    void "parseMonths accepts #raw as #expected"() {
        expect:
        service.parseMonths(raw) == expected

        where:
        raw     | expected
        '1'     | 1
        '12'    | 12
        '1200'  | 1200
        '0'     | null
        '-3'    | null
        '1201'  | null
        'abc'   | null
        '1.5'   | null
    }
}
