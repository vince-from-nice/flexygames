package flexygames

import spock.lang.Specification

class StatusAutoUpdateJobSpec extends Specification {

    StatusAutoUpdateJob job = new StatusAutoUpdateJob()

    void "a session that reached its minimum and was not cancelled is treated as played"() {
        expect:
        job.played(false, 8, 8)
        job.played(null, 9, 8)
        !job.played(true, 12, 8)
        !job.played(false, 7, 8)
    }

    void "the delay is 24 hours"() {
        given:
        Date now = new Date(1_700_000_000_000L)

        expect:
        job.cutoff(now).time == now.time - 24L * 60L * 60L * 1000L
    }

    void "an empty note becomes the automatic sentence, and an existing note is kept beside it"() {
        expect:
        job.mergeLog(null, 'Passé automatiquement') == 'Passé automatiquement'
        job.mergeLog('   ', 'Passé automatiquement') == 'Passé automatiquement'
        job.mergeLog("J'arrive vers 21h", 'Passé automatiquement') == "J'arrive vers 21h — Passé automatiquement"
    }

    void "a note that would exceed the limit stays as the player wrote it"() {
        given:
        String existing = 'x' * Participation.USER_LOG_MAX_SIZE

        expect:
        job.mergeLog(existing, 'Passé automatiquement') == existing
    }

    void "applying the automatic present does not drop a note and names flexygames"() {
        given:
        Date when = new Date(1_700_000_000_000L)
        Participation participation = new Participation(statusCode: Participation.Status.APPROVED.code, userLog: 'En retard de 10 min')

        when:
        job.apply(participation, 'Passé automatiquement', when)

        then:
        participation.statusCode == Participation.Status.DONE_GOOD.code
        participation.lastUpdater == 'flexygames'
        participation.lastUpdate == when
        participation.userLog == 'En retard de 10 min — Passé automatiquement'
    }
}
