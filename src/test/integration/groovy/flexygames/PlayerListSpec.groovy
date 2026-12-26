package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import org.apache.shiro.crypto.hash.Sha512Hash
import spock.lang.Specification

@Integration
@Rollback
class PlayerListSpec extends Specification {

    void "players with no participation counter sort as zero, behind those who played"() {
        given:
        player('sortNullCounter', null)
        player('sortZeroCounter', 0)
        player('sortHighCounter', 50)

        when:
        List<User> players = User.listRegistered(sort: 'participationCounter', order: 'desc', max: 1000)
        List<String> names = players*.username
        int lastPositive = players.findLastIndexOf { (it.participationCounter ?: 0) > 0 }
        int firstNull = players.findIndexOf { it.participationCounter == null }

        then:
        names.indexOf('sortHighCounter') < names.indexOf('sortNullCounter')
        names.indexOf('sortHighCounter') < names.indexOf('sortZeroCounter')
        firstNull == -1 || lastPositive < firstNull
    }

    void "pages of players sorted by participations do not overlap"() {
        given:
        (1..25).each { int n ->
            player(String.format('sortTie%02d', n), 0)
        }

        when:
        List<String> page1 = User.listRegistered(sort: 'participationCounter', order: 'asc', max: 20, offset: 0)*.username
        List<String> page2 = User.listRegistered(sort: 'participationCounter', order: 'asc', max: 20, offset: 20)*.username

        then:
        page1.size() == 20
        page2.size() == 20
        page1.intersect(page2).isEmpty()
        (page1 + page2) == (page1 + page2).unique()
    }

    private User player(String username, Integer participationCounter) {
        User created = new User(
                username: username,
                passwordHash: new Sha512Hash('gluar').toHex(),
                registrationDate: new Date(),
                email: "${username}@example.com",
                participationCounter: participationCounter)
        created.addToRoles(Role.findByName('Player'))
        created.save(failOnError: true, flush: true)
    }
}
