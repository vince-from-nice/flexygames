package flexygames

import grails.testing.mixin.integration.Integration
import spock.lang.Specification

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Integration
class CompositionHoleSpec extends Specification {

    LineupService lineupService

    void "a session page still renders when a composition list has a hole in items_idx"() {
        given:
        Map ids = createCompositionWithHole()

        when:
        HttpResponse<String> response = get("/session/show/${ids.session}")

        then:
        response.statusCode() == 200
        response.body().contains("compo-${ids.composition}")
        response.body().contains('user1')
        response.body().contains('user2')

        cleanup:
        deleteComposition(ids.composition)
    }

    private Map createCompositionWithHole() {
        Composition.withNewTransaction {
            Session session = Session.findByGroup(SessionGroup.findByName("Matchs à 8 contre 8 d'ASAS"))
            User first = User.findByUsername('user1')
            User hole = User.findByUsername('user3')
            User last = User.findByUsername('user2')
            [first, hole, last].each { User player ->
                if (!Participation.findBySessionAndPlayer(session, player)) {
                    new Participation(player: player, session: session, statusCode: Participation.Status.APPROVED.code,
                            lastUpdate: new Date()).save(failOnError: true)
                }
            }
            Composition composition = new Composition(session: session, description: 'Hole lineup',
                    lastUpdate: new Date(), lastUpdater: first, field: 1)
            composition.addToItems(new CompositionItem(player: first, x: 400, y: 700))
            composition.addToItems(new CompositionItem(player: hole, x: 500, y: 700))
            composition.addToItems(new CompositionItem(player: last, x: 600, y: 700))
            session.addToCompositions(composition)
            composition.save(failOnError: true, flush: true)

            Long holeId = CompositionItem.findByCompositionAndPlayer(composition, hole).id
            Composition.withSession { hibernate ->
                hibernate.createNativeQuery('delete from composition_item where id = :id')
                        .setParameter('id', holeId)
                        .executeUpdate()
                hibernate.flush()
                hibernate.clear()
            }
            [session: session.id, composition: composition.id]
        }
    }

    private void deleteComposition(Long compositionId) {
        Composition.withNewTransaction {
            Composition composition = Composition.get(compositionId)
            if (!composition) return
            composition.session.removeFromCompositions(composition)
            lineupService.discardItems(composition)
            composition.delete(flush: true)
        }
    }

    private HttpResponse<String> get(String path) {
        HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:${serverPort}${path}")).build(),
                HttpResponse.BodyHandlers.ofString())
    }
}
