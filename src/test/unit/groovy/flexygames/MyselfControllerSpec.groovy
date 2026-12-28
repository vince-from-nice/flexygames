package flexygames

import grails.testing.gorm.DomainUnitTest
import grails.testing.web.controllers.ControllerUnitTest
import spock.lang.Specification

class MyselfControllerSpec extends Specification implements ControllerUnitTest<MyselfController>, DomainUnitTest<User> {

    void "my sessions starting at week 52 of 2026 continues through week 53 into January 2027"() {
        given:
        request.currentUser = Stub(User) {
            getAllSubscribedSessions(_, _) >> []
        }
        params.year = '2026'
        params.week = '52'

        when:
        controller.mySessions()

        then:
        view == '/myself/mySessions'
        model.year == 2026
        model.week == 52
        model.weeks.collect { [it.year, it.week] } == [[2026, 52], [2026, 53], [2027, 1], [2027, 2]]
        model.previousWeek.year == 2026
        model.previousWeek.week == 51
        model.nextWeek.year == 2026
        model.nextWeek.week == 53
    }

    void "my sessions starting at week 53 of 2026 moves next to week 1 of 2027"() {
        given:
        request.currentUser = Stub(User) {
            getAllSubscribedSessions(_, _) >> []
        }
        params.year = '2026'
        params.week = '53'

        when:
        controller.mySessions()

        then:
        model.weeks.collect { [it.year, it.week] } == [[2026, 53], [2027, 1], [2027, 2], [2027, 3]]
        model.nextWeek.year == 2027
        model.nextWeek.week == 1
        model.previousWeek.year == 2026
        model.previousWeek.week == 52
    }
}
