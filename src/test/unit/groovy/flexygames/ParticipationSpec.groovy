package flexygames

import spock.lang.Specification
import spock.lang.Unroll

class ParticipationSpec extends Specification {

    @Unroll
    void "#status is effective=#effective approved=#approved available=#available"() {
        given:
        Participation participation = new Participation(statusCode: status)

        expect:
        participation.isEffective() == effective
        participation.isApproved() == approved
        participation.isAvailable() == available

        where:
        status                                         || effective | approved | available
        Participation.Status.DONE_GOOD.code            || true      | true     | true
        Participation.Status.DONE_LATE.code            || true      | true     | true
        Participation.Status.DONE_BAD.code             || true      | true     | true
        Participation.Status.APPROVED.code             || false     | true     | true
        Participation.Status.APPROVED_EXTRA.code       || false     | true     | true
        Participation.Status.AVAILABLE.code            || false     | false    | true
        Participation.Status.WAITING_LIST.code         || false     | false    | true
        Participation.Status.REQUESTED.code            || false     | false    | false
        Participation.Status.DECLINED.code             || false     | false    | false
        Participation.Status.UNDONE.code               || false     | false    | false
        Participation.Status.REMOVED.code              || false     | false    | false
    }

    void "the extra pitch is approved only when extra-field players are included"() {
        given:
        Participation extra = new Participation(statusCode: Participation.Status.APPROVED_EXTRA.code)
        Participation main = new Participation(statusCode: Participation.Status.APPROVED.code)

        expect:
        extra.isApproved(true)
        !extra.isApproved(false)
        main.isApproved(false)
    }
}
