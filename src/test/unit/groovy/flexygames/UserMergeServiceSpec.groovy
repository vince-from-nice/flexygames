package flexygames

import spock.lang.Specification
import spock.lang.Unroll

class UserMergeServiceSpec extends Specification {

    @Unroll
    void "the stronger status wins: #absorb over #keep is #wins"() {
        expect:
        UserMergeService.absorbStatusWins(keep, absorb) == wins

        where:
        keep                                         | absorb                                       | wins
        Participation.Status.REQUESTED.code          | Participation.Status.DONE_GOOD.code          | true
        Participation.Status.AVAILABLE.code          | Participation.Status.APPROVED.code           | true
        Participation.Status.DONE_GOOD.code          | Participation.Status.REQUESTED.code          | false
        Participation.Status.DONE_GOOD.code          | Participation.Status.DONE_LATE.code          | false
        Participation.Status.APPROVED.code           | Participation.Status.APPROVED.code           | false
        Participation.Status.UNDONE.code             | Participation.Status.DONE_BAD.code           | true
    }
}
