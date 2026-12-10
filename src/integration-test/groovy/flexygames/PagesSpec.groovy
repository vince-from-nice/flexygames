package flexygames

import grails.testing.mixin.integration.Integration
import org.jsoup.Jsoup
import spock.lang.Specification

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets

@Integration
class PagesSpec extends Specification {

    void "the public page #path renders for a visitor"() {
        when:
        def response = get(newClient(), path)

        then:
        response.statusCode() == 200
        response.body().contains('id="mainNav"')
        response.body().contains('flexygames-modern.css')
        response.body().contains('content="width=device-width, initial-scale=1"')

        where:
        path << ['/', '/teams/list', '/sessions/list', '/player/list', '/playgrounds/list', '/site/stats', '/site/about',
                 '/auth/login']
    }

    void "a phone gets the responsive page #path, not a separate mobile page"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        String resolved = path
                .replace('{session}', "${Session.withNewTransaction { Session.list(max: 1)[0].id }}")
                .replace('{player}', "${User.withNewTransaction { User.findByUsername('turman').id }}")

        when:
        def response = get(client, resolved, IPHONE)

        then:
        response.statusCode() == 200
        response.body().contains('flexygames-modern.css')
        !response.body().contains('mobilemenu')

        where:
        path << ['/', '/sessions/show/{session}', '/player/show/{player}', '/myself/myAccount']
    }

    void "an administrator removes a role from a user through the admin form"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        when:
        Long userId = User.withNewTransaction {
            User user = User.findByUsername('user1')
            user.addToRoles(Role.findByName('Administrator'))
            user.save(flush: true, failOnError: true).id
        }

        then:
        rolesOf(userId) == ['Administrator', 'Player'] as Set

        when:
        String playerRoleId = Role.withNewTransaction { Role.findByName('Player').id as String }
        def form = Jsoup.parse(get(client, "/user/edit/${userId}").body()).selectFirst('form:has(select[name=roles])')
        def fields = form.formData().findAll { it.key() != 'roles' }.collect { [it.key(), it.value()] } + [['roles', playerRoleId]]
        def response = post(client, form.attr('action'), fields)

        then:
        response.statusCode() == 302
        rolesOf(userId) == ['Player'] as Set

        cleanup:
        User.withNewTransaction {
            User user = User.findByUsername('user1')
            user.roles.findAll { it.name != 'Player' }.each { user.removeFromRoles(it) }
            if (!user.roles*.name.contains('Player')) {
                user.addToRoles(Role.findByName('Player'))
            }
            user.save(flush: true, failOnError: true)
        }
    }

    void "a player votes for a teammate who has not received any point yet"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Map ids = Session.withNewTransaction {
            Session session = Session.findAll { date < new Date() }.min { it.date }
            User voter = User.findByUsername('turman')
            User player = User.findByUsername('user1')
            player.votingScoreCounter = null
            player.save(flush: true, failOnError: true)
            [voter, player].each {
                new Participation(player: it, session: session, statusCode: Participation.Status.DONE_GOOD.code(),
                        lastUpdate: new Date(), lastUpdater: 'turman').save(flush: true, failOnError: true)
            }
            [session: session.id, player: player.id]
        }

        when:
        def response = post(client, '/sessions/vote', [['id', ids.session as String], ['firstChoiceBestPlayer', 'user1'], ['_action_vote', 'vote']])

        then:
        response.statusCode() == 302
        User.withNewTransaction { User.get(ids.player).votingScoreCounter } == 3

        cleanup:
        Session.withNewTransaction {
            Vote.findAllBySession(Session.get(ids.session))*.delete(flush: true)
            Participation.findAllBySession(Session.get(ids.session))*.delete(flush: true)
            User.get(ids.player).votingScoreCounter = null
        }
    }

    void "a player posts a comment on a team blog entry"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Long entryId = BlogEntry.withNewTransaction {
            new BlogEntry(team: Team.list(max: 1)[0], user: User.findByUsername('turman'), date: new Date(),
                    title: 'Season start', body: '<p>Welcome</p>').save(flush: true, failOnError: true).id
        }
        Integer commentsBefore = User.withNewTransaction { User.findByUsername('turman').commentCounter }

        when:
        def response = post(client, '/teams/teams', [['id', entryId as String], ['comment', 'See you there'], ['_action_postBlogComment', 'Post']])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/teams\/displayBlogEntry\/${entryId}#comment\d+/
        BlogComment.withNewTransaction { BlogComment.countByBlogEntry(BlogEntry.get(entryId)) } == 1

        cleanup:
        BlogEntry.withNewTransaction {
            BlogEntry entry = BlogEntry.get(entryId)
            BlogComment.findAllByBlogEntry(entry)*.delete(flush: true)
            entry.delete(flush: true)
            User.findByUsername('turman').commentCounter = commentsBefore
        }
    }

    void "the login and access denied pages show request values as text"() {
        when:
        def login = get(newClient(), '/auth/login?targetUri=%22%3E%3Cb%3Ex%3C%2Fb%3E&username=%3Cb%3Ey%3C%2Fb%3E')
        def denied = get(newClient(), '/auth/unauthorized?targetUri=%3Cb%3Ex%3C%2Fb%3E')

        then:
        !login.body().contains('<b>x</b>')
        !login.body().contains('<b>y</b>')
        login.body().contains('&quot;&gt;&lt;b&gt;x&lt;/b&gt;')
        !denied.body().contains('<b>x</b>')
    }

    void "a player is sent away from the admin page #path"() {
        given:
        def client = newClient()
        signIn(client, 'user1')

        when:
        def response = get(client, path)

        then:
        response.statusCode() == 302
        location(response).contains('/auth/unauthorized')

        where:
        path << ['/admin/index', '/user/index', '/role/edit/1']
    }

    void "a visitor who is not signed in is asked to sign in before posting a blog comment"() {
        given:
        def client = newClient()
        Long entryId = BlogEntry.withNewTransaction {
            new BlogEntry(team: Team.list(max: 1)[0], user: User.findByUsername('turman'), date: new Date(),
                    title: 'Season start', body: '<p>Welcome</p>').save(flush: true, failOnError: true).id
        }

        when:
        post(client, '/teams/teams', [['id', entryId as String], ['comment', 'Hello'], ['_action_postBlogComment', 'Post']])
        def page = get(client, "/teams/displayBlogEntry/${entryId}")

        then:
        page.body().contains('You need to be authenticated in order to post')
        !page.body().contains('{0}')
        BlogComment.withNewTransaction { BlogComment.countByBlogEntry(BlogEntry.get(entryId)) } == 0

        cleanup:
        BlogEntry.withNewTransaction { BlogEntry.get(entryId).delete(flush: true) }
    }

    void "a private page sends a visitor to the login page"() {
        when:
        def response = get(newClient(), '/myself/myAccount')

        then:
        response.statusCode() == 302
        location(response).contains('/auth/login')
    }

    void "a seed user signs in and opens a private page"() {
        given:
        def client = newClient()

        when:
        def signIn = signIn(client, 'turman')
        def account = get(client, '/myself/myAccount')

        then:
        signIn.statusCode() == 302
        location(signIn).endsWith('/home')
        account.statusCode() == 200
    }

    void "a missing session sends the visitor back to the session list"() {
        when:
        def response = get(newClient(), '/sessions/show/999999')

        then:
        response.statusCode() == 302
        location(response).endsWith('/sessions/list')
    }

    void "the admin list #path opens for an administrator"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        expect:
        get(client, path).statusCode() == 200

        where:
        path << ['/admin/index'] + ADMIN_CONTROLLERS.collect { "/${it}/index" }
    }

    void "a player who does not manage the team is sent back from its blog form"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long teamId = Team.withNewSession { Team.findByName(TEAM).id }

        when:
        def response = get(client, "/manager/editBlogEntry?teamId=${teamId}")

        then:
        response.statusCode() == 302
        location(response).endsWith("/teams/show/${teamId}")
    }

    void "a player who does not manage the team cannot remove a member"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        def (Long teamId, Long membershipId) = Membership.withNewSession {
            Team team = Team.findByName(TEAM)
            [team.id, Membership.findByUserAndTeam(User.findByUsername('user2'), team).id]
        }

        when:
        def response = get(client, "/manager/removeMembership/${membershipId}")

        then:
        response.statusCode() == 302
        location(response).endsWith("/teams/show/${teamId}")
        Membership.withNewSession { Membership.get(membershipId) } != null
    }

    void "every stylesheet, script and image of #page loads"() {
        given:
        def client = newClient()
        String path = page == 'a session page'
                ? "/sessions/show/${Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }}"
                : '/'
        List<String> assets = linkedFiles(client, path)

        expect:
        assets.size() >= 5
        assets.findAll { get(client, it).statusCode() != 200 } == []

        where:
        page << ['the home page', 'a session page']
    }

    void "every file of the account page loads for a signed-in player"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        List<String> assets = linkedFiles(client, '/myself/myAccount')

        expect:
        assets.size() >= 5
        assets.findAll { get(client, it).statusCode() != 200 } == []
    }

    void "a playground without position is left off the map and its page says so"() {
        given:
        Long id = Playground.withNewTransaction { new Playground(name: 'Field without position').save(flush: true, failOnError: true).id }

        when:
        def list = get(newClient(), '/playgrounds/list')
        def page = get(newClient(), "/playgrounds/show/${id}")

        then:
        list.statusCode() == 200
        list.body().contains('Field without position')
        !(list.body() =~ /lon: *,/)
        page.statusCode() == 200
        !page.body().contains('flexyPlaygroundMap(')
        page.body().contains('No coordinates are defined for this playground')

        cleanup:
        Playground.withNewTransaction { Playground.get(id)?.delete(flush: true) }
    }

    void "the statistics page draws its rankings as bars linked to the teams, without an external chart script"() {
        when:
        def page = get(newClient(), '/site/stats')

        then:
        page.statusCode() == 200
        !page.body().contains('google.com/jsapi')
        page.body().contains('class="bar-chart"')
        page.body() =~ /class="bar-label"><a href="\/teams\/show\/\d+"/
    }

    // Local stylesheets and src attributes of the page, resolved against the page path as a browser does.
    // A browser skips the markup inside HTML comments.
    private List<String> linkedFiles(HttpClient client, String path) {
        def html = get(client, path).body().replaceAll(/(?s)<!--.*?-->/, '')
        List<String> links = (html =~ /href="([^"]+\.css)"/).collect { it[1] } + (html =~ /src="([^"]+)"/).collect { it[1] }
        links.findAll { !(it ==~ /(?i)(https?:|data:|\/\/).*/) }
                .collect { url(path).resolve(it).path }
                .unique()
    }

    void "a seed player posts a comment on a session"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        Integer commentsBefore = User.withNewTransaction { User.findByUsername('user1').commentCounter }

        when:
        def response = client.send(
                HttpRequest.newBuilder(url('/sessions/post'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString("id=${sessionId}&comment=See+you+there"))
                        .build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/sessions\/show\/${sessionId}#comment\d+/

        cleanup:
        SessionComment.withNewTransaction {
            User user = User.findByUsername('user1')
            SessionComment.findAllBySessionAndUser(Session.get(sessionId), user)*.delete(flush: true)
            user.commentCounter = commentsBefore
        }
    }

    void "the author edits a session comment and it is shown as edited"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Map ids = createSessionComment('user1', 'First version')

        when:
        def response = post(client, '/sessions/editComment', [['id', ids.comment as String], ['comment', 'Line one\r\nLine & two']])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/sessions\/show\/${ids.session}#comment${ids.comment}/
        SessionComment.withNewTransaction {
            SessionComment comment = SessionComment.get(ids.comment)
            assert comment.text.contains('Line one')
            assert comment.text.contains('Line &amp; two')
            assert !comment.text.contains('First version')
            comment.lastEdit != null
        }

        and:
        def page = Jsoup.parse(get(client, "/sessions/show/${ids.session}").body())
        page.selectFirst("#comment${ids.comment} .comment-edited") != null
        page.selectFirst("#comment${ids.comment} textarea[name=comment]").wholeText() ==
                SessionComment.withNewTransaction { SessionComment.get(ids.comment).text }

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a player posts a formatted comment from the editor"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        String fromEditor = '<p>See <strong>you</strong></p>\n<ul><li>balls</li></ul><script>alert(1)</script>'

        when:
        def response = post(client, '/sessions/post', [['id', sessionId as String], ['comment', fromEditor], ['format', 'html']])

        then:
        response.statusCode() == 302
        SessionComment.withNewTransaction {
            String stored = SessionComment.findAllBySessionAndUser(Session.get(sessionId), User.findByUsername('user1'))*.text.join()
            assert stored.contains('<strong>you</strong>')
            assert stored.contains('<li>balls</li>')
            assert !stored.contains('<script')
            !stored.contains('<br>')
        }

        cleanup:
        deleteSessionComments(sessionId)
    }

    void "the author edits a comment with the editor and keeps its formatting"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Map ids = createSessionComment('user1', '<p>Old</p>')

        when:
        post(client, '/sessions/editComment', [['id', ids.comment as String], ['comment', '<p>New</p>\n<p><em>text</em></p>'], ['format', 'html']])

        then:
        SessionComment.withNewTransaction {
            String stored = SessionComment.get(ids.comment).text
            assert stored.contains('<em>text</em>')
            !stored.contains('<br>')
        }

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "the session page loads the comment editor only when a player writes"() {
        given:
        Map ids = createSessionComment('user1', '<p>Mine</p>')
        def client = newClient()
        signIn(client, 'user1')

        when:
        def page = Jsoup.parse(get(client, "/sessions/show/${ids.session}").body())

        then:
        page.select('script[src*=ckeditor]').isEmpty()
        page.selectFirst('script[src*=comment-editor]') != null
        page.selectFirst('form.comment-form textarea[data-rich-editor]') != null
        page.selectFirst("#comment${ids.comment} textarea[data-rich-editor]") != null
        page.selectFirst("#comment${ids.comment} input[name=format]").attr('value') == 'html'
        page.selectFirst('[data-ckeditor-script]').attr('data-ckeditor-script').contains('ckeditor5')

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a player cannot edit the comment of another player"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        Map ids = createSessionComment('user1', 'Not yours')

        when:
        def response = post(client, '/sessions/editComment', [['id', ids.comment as String], ['comment', 'Changed']])

        then:
        response.statusCode() == 302
        SessionComment.withNewTransaction {
            SessionComment comment = SessionComment.get(ids.comment)
            assert comment.text == 'Not yours'
            comment.lastEdit == null
        }

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "only the author sees the edit and delete forms of a comment"() {
        given:
        Map ids = createSessionComment('user1', 'Mine')
        def author = newClient()
        signIn(author, 'user1')
        def other = newClient()
        signIn(other, 'user2')

        expect:
        Jsoup.parse(get(author, "/sessions/show/${ids.session}").body())
                .select("#comment${ids.comment} form[action*=deleteComment], #comment${ids.comment} form[action*=editComment]").size() == 2
        Jsoup.parse(get(author, "/sessions/show/${ids.session}").body())
                .selectFirst("#comment${ids.comment} form[action*=deleteComment]").attr('data-fx-confirm') != ''
        Jsoup.parse(get(other, "/sessions/show/${ids.session}").body())
                .select("#comment${ids.comment} form").isEmpty()

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "the author deletes a session comment and loses its count"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Map ids = createSessionComment('user1', 'To delete')
        Integer commentsBefore = User.withNewTransaction {
            User user = User.findByUsername('user1')
            Integer before = user.commentCounter
            user.commentCounter = 5
            before
        }

        when:
        def response = post(client, '/sessions/deleteComment', [['id', ids.comment as String]])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/sessions\/show\/${ids.session}#comments/
        SessionComment.withNewTransaction { SessionComment.get(ids.comment) } == null
        User.withNewTransaction { User.findByUsername('user1').commentCounter } == 4

        cleanup:
        deleteSessionComments(ids.session)
        User.withNewTransaction { User.findByUsername('user1').commentCounter = commentsBefore }
    }

    void "a player cannot delete the comment of another player"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        Map ids = createSessionComment('user1', 'Still here')

        when:
        def response = post(client, '/sessions/deleteComment', [['id', ids.comment as String]])

        then:
        response.statusCode() == 302
        SessionComment.withNewTransaction { SessionComment.get(ids.comment) } != null

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a comment cannot be deleted with a GET request"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Map ids = createSessionComment('user1', 'Safe from links')

        when:
        def response = get(client, "/sessions/deleteComment/${ids.comment}")

        then:
        response.statusCode() == 405
        SessionComment.withNewTransaction { SessionComment.get(ids.comment) } != null

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a player of the session brings a guest who shows in the participant list"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = upcomingSessionDeclinedBy('user2')

        when:
        def response = post(client, '/sessions/addGuest', [['id', sessionId as String], ['name', '  Karim <b>B</b>  ']])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/sessions\/show\/${sessionId}#fx-participants/
        SessionGuest.withNewTransaction {
            def guests = SessionGuest.findAllBySession(Session.get(sessionId))
            assert guests*.name == ['Karim <b>B</b>']
            guests.first().invitedBy.username == 'user1'
        }

        and:
        def page = get(client, "/sessions/show/${sessionId}").body()
        def guestRow = Jsoup.parse(page).selectFirst('.fx-guest')
        guestRow.selectFirst('.fx-guest-name').text().startsWith('Karim <b>B</b>')
        guestRow.selectFirst('.fx-guest-name b') == null
        guestRow.selectFirst('.fx-guest-by').text().contains('user1')
        guestRow.selectFirst('form.fx-guest-remove') != null
        Jsoup.parse(page).selectFirst('.fx-tab[data-filter=GUEST] .fx-tab-count').text() == '1'

        cleanup:
        deleteGuests(sessionId)
    }

    void "a player who declined the session cannot bring a guest"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        Long sessionId = upcomingSessionDeclinedBy('user2')

        when:
        def response = post(client, '/sessions/addGuest', [['id', sessionId as String], ['name', 'Karim']])

        then:
        response.statusCode() == 302
        SessionGuest.withNewTransaction { SessionGuest.countBySession(Session.get(sessionId)) } == 0
        Jsoup.parse(get(client, "/sessions/show/${sessionId}").body()).selectFirst('form.fx-guest-add') == null
    }

    void "a guest cannot be added to a session that has already started"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = Session.withNewTransaction {
            Participation.findAllByPlayer(User.findByUsername('user1')).collect { it.session }
                    .findAll { it.date < new Date() }.max { it.date }.id
        }

        when:
        post(client, '/sessions/addGuest', [['id', sessionId as String], ['name', 'Karim']])

        then:
        SessionGuest.withNewTransaction { SessionGuest.countBySession(Session.get(sessionId)) } == 0
    }

    void "a guest needs a name"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = upcomingSessionDeclinedBy('user2')

        when:
        post(client, '/sessions/addGuest', [['id', sessionId as String], ['name', '   ']])

        then:
        SessionGuest.withNewTransaction { SessionGuest.countBySession(Session.get(sessionId)) } == 0
    }

    void "only the player who brought a guest removes the guest"() {
        given:
        Long sessionId = upcomingSessionDeclinedBy('user2')
        Long guestId = createGuest(sessionId, 'user1', 'Karim')
        def other = newClient()
        signIn(other, 'user3')
        def host = newClient()
        signIn(host, 'user1')

        when:
        post(other, '/sessions/removeGuest', [['id', guestId as String]])

        then:
        SessionGuest.withNewTransaction { SessionGuest.get(guestId) } != null
        Jsoup.parse(get(other, "/sessions/show/${sessionId}").body()).selectFirst('form.fx-guest-remove') == null

        when:
        def response = post(host, '/sessions/removeGuest', [['id', guestId as String]])

        then:
        response.statusCode() == 302
        SessionGuest.withNewTransaction { SessionGuest.get(guestId) } == null

        cleanup:
        deleteGuests(sessionId)
    }

    void "a new guest is available and does not take a place yet"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = upcomingSessionDeclinedBy('user2')
        String placesBefore = acceptedTabCount(get(client, "/sessions/show/${sessionId}").body())

        when:
        post(client, '/sessions/addGuest', [['id', sessionId as String], ['name', 'Karim']])
        def page = Jsoup.parse(get(client, "/sessions/show/${sessionId}").body())

        then:
        SessionGuest.withNewTransaction { SessionGuest.findBySession(Session.get(sessionId)).statusCode } == 'AVAILABLE'
        page.selectFirst('.fx-guest').attr('data-status') == 'GUEST AVAILABLE'
        page.selectFirst('.fx-guest .fx-chip.fx-st-AVAILABLE') != null
        page.selectFirst('.fx-guest select[name=statusCode]') == null
        acceptedTabCount(page.outerHtml()) == placesBefore

        cleanup:
        deleteGuests(sessionId)
    }

    void "a manager accepts a guest, who then takes a place"() {
        given:
        Long sessionId = upcomingSessionDeclinedBy('user2')
        Long guestId = createGuest(sessionId, 'user1', 'Karim')
        def manager = newClient()
        signIn(manager, 'turman')
        String placesBefore = acceptedTabCount(get(manager, "/sessions/show/${sessionId}").body())

        when:
        def response = post(manager, '/sessions/updateGuestStatus', [['id', guestId as String], ['statusCode', 'APPROVED']])
        def page = Jsoup.parse(get(manager, "/sessions/show/${sessionId}").body())

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/sessions\/show\/${sessionId}#fx-participants/
        SessionGuest.withNewTransaction { SessionGuest.get(guestId).statusCode } == 'APPROVED'
        page.selectFirst("#guest${guestId}").attr('data-status') == 'GUEST APPROVED'
        page.selectFirst("#guest${guestId} select[name=statusCode] option[selected]").val() == 'APPROVED'
        acceptedTabCount(page.outerHtml()) == ((placesBefore.tokenize('/')[0] as int) + 1) + '/' + placesBefore.tokenize('/')[1]

        cleanup:
        deleteGuests(sessionId)
    }

    void "a player cannot change the status of a guest"() {
        given:
        Long sessionId = upcomingSessionDeclinedBy('user2')
        Long guestId = createGuest(sessionId, 'user1', 'Karim')
        def client = newClient()
        signIn(client, 'user1')

        when:
        post(client, '/sessions/updateGuestStatus', [['id', guestId as String], ['statusCode', 'APPROVED']])

        then:
        SessionGuest.withNewTransaction { SessionGuest.get(guestId).statusCode } == 'AVAILABLE'

        cleanup:
        deleteGuests(sessionId)
    }

    void "a manager cannot give a guest a status that only players have"() {
        given:
        Long sessionId = upcomingSessionDeclinedBy('user2')
        Long guestId = createGuest(sessionId, 'user1', 'Karim')
        def manager = newClient()
        signIn(manager, 'turman')

        when:
        post(manager, '/sessions/updateGuestStatus', [['id', guestId as String], ['statusCode', 'DONE_GOOD']])

        then:
        SessionGuest.withNewTransaction { SessionGuest.get(guestId).statusCode } == 'AVAILABLE'

        cleanup:
        deleteGuests(sessionId)
    }

    private static String acceptedTabCount(String html) {
        Jsoup.parse(html).selectFirst('.fx-tab[data-filter=APPROVED] .fx-tab-count').text()
    }

    void "a guest cannot be removed with a GET request"() {
        given:
        Long sessionId = upcomingSessionDeclinedBy('user2')
        Long guestId = createGuest(sessionId, 'user1', 'Karim')
        def client = newClient()
        signIn(client, 'user1')

        when:
        def response = get(client, "/sessions/removeGuest/${guestId}")

        then:
        response.statusCode() == 405
        SessionGuest.withNewTransaction { SessionGuest.get(guestId) } != null

        cleanup:
        deleteGuests(sessionId)
    }

    // The seed's next session: user1 and user3 are approved there, user2 declined it.
    private static Long upcomingSessionDeclinedBy(String username) {
        Session.withNewTransaction {
            Participation.findAllByPlayerAndStatusCode(User.findByUsername(username), Participation.Status.DECLINED.code)
                    .collect { it.session }.findAll { it.date > new Date() }.min { it.date }.id
        }
    }

    private static Long createGuest(Long sessionId, String username, String name) {
        SessionGuest.withNewTransaction {
            Session session = Session.get(sessionId)
            SessionGuest guest = new SessionGuest(name: name, session: session, invitedBy: User.findByUsername(username), creation: new Date())
            session.addToGuests(guest)
            guest.save(flush: true, failOnError: true).id
        }
    }

    private static void deleteGuests(Long sessionId) {
        SessionGuest.withNewTransaction {
            Session session = Session.get(sessionId)
            SessionGuest.findAllBySession(session).each { session.removeFromGuests(it); it.delete(flush: true) }
        }
    }

    private static Map createSessionComment(String username, String text) {
        SessionComment.withNewTransaction {
            Session session = Session.list(max: 1, sort: 'id').first()
            SessionComment comment = new SessionComment(user: User.findByUsername(username), session: session,
                    date: new Date(), text: text).save(flush: true, failOnError: true)
            [session: session.id, comment: comment.id]
        }
    }

    private static void deleteSessionComments(Long sessionId) {
        SessionComment.withNewTransaction {
            SessionComment.findAllBySession(Session.get(sessionId))*.delete(flush: true)
        }
    }

    static final String TEAM = 'ASAS UrbanFoot Team'

    static final List<String> ADMIN_CONTROLLERS = ['blogComment', 'blogEntry', 'carpoolProposal', 'carpoolRequest',
            'gameAction', 'gameSkill', 'gameType', 'membership', 'participation', 'playground', 'reminder', 'role',
            'session', 'sessionComment', 'sessionGroup', 'sessionRound', 'sessionWatcher', 'subscription', 'task',
            'taskType', 'team', 'user', 'vote']

    // Seed users from BootStrap share the same password.
    private HttpResponse<String> signIn(HttpClient client, String username) {
        client.send(
                HttpRequest.newBuilder(url('/auth/signIn'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString("username=${username}&password=gluar"))
                        .build(),
                HttpResponse.BodyHandlers.ofString())
    }

    private static String location(HttpResponse<String> response) {
        response.headers().firstValue('Location').orElse('')
    }

    private static HttpClient newClient() {
        HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()
    }

    private HttpResponse<String> get(HttpClient client, String path) {
        client.send(HttpRequest.newBuilder(url(path)).build(), HttpResponse.BodyHandlers.ofString())
    }

    private static Set<String> rolesOf(Long userId) {
        User.withNewTransaction { User.get(userId).roles*.name as Set }
    }

    private HttpResponse<String> post(HttpClient client, String path, List<List<String>> fields) {
        String body = fields.collect { URLEncoder.encode(it[0], StandardCharsets.UTF_8) + '=' + URLEncoder.encode(it[1], StandardCharsets.UTF_8) }.join('&')
        client.send(
                HttpRequest.newBuilder(url(path))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString())
    }

    private static final String IPHONE =
            'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Mobile/15E148'

    private HttpResponse<String> get(HttpClient client, String path, String userAgent) {
        client.send(HttpRequest.newBuilder(url(path)).header('User-Agent', userAgent).build(), HttpResponse.BodyHandlers.ofString())
    }

    private URI url(String path) {
        URI.create("http://localhost:${serverPort}${path}")
    }
}
