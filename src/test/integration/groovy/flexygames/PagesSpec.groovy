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
        response.body().contains('flexygames.css')
        response.body().contains('content="width=device-width, initial-scale=1"')

        where:
        path << ['/', '/team/list', '/session/list', '/player/list', '/playground/list', '/site/stats', '/site/about',
                 '/authentification/login']
    }

    void "a former public URL redirects to the renamed controller #path"() {
        when:
        def response = get(newClient(), path)

        then:
        response.statusCode() == 308
        location(response).endsWith(target)

        where:
        path               | target
        '/sessions/list'   | '/session/list'
        '/teams/list'      | '/team/list'
        '/playgrounds/list'| '/playground/list'
        '/auth/login'      | '/authentification/login'
    }

    void "robots.txt is served at the site root and lets search engines in"() {
        when:
        def response = get(newClient(), '/robots.txt')

        then:
        response.statusCode() == 200
        response.body().contains('User-agent: Googlebot')
        response.body().contains('User-agent: DuckDuckBot')
        response.body().contains('User-agent: *')
        response.body().contains('Disallow: /')
    }

    void "a visitor can load a static stylesheet without signing in"() {
        when:
        def response = get(newClient(), '/static/css/flexygames.css')

        then:
        response.statusCode() == 200
        response.body().contains('site-header')
    }

    void "favicon.ico is served at the site root"() {
        when:
        def response = get(newClient(), '/favicon.ico')

        then:
        response.statusCode() == 200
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
        response.body().contains('flexygames.css')
        !response.body().contains('mobilemenu')

        where:
        path << ['/', '/session/show/{session}', '/player/show/{player}', '/myself/myAccount']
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
        def form = Jsoup.parse(get(client, "/admin/user/edit/${userId}").body()).selectFirst('form:has(select[name=roles])')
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

    void "the admin user form keeps raw counters above 999 and does not wipe them on save"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Map before = User.withNewTransaction {
            User user = User.findByUsername('user1')
            [id: user.id, participation: user.participationCounter, comments: user.commentCounter]
        }
        User.withNewTransaction {
            User user = User.get(before.id)
            user.participationCounter = 1240
            user.commentCounter = 3610
            user.save(flush: true, failOnError: true)
        }

        when:
        def page = Jsoup.parse(get(client, "/admin/user/edit/${before.id}").body())
        def participation = page.selectFirst('input[name=participationCounter]')
        def comments = page.selectFirst('input[name=commentCounter]')
        def form = page.selectFirst('form:has(select[name=roles])')
        def fields = form.formData().collect { [it.key(), it.value()] }
        def response = post(client, form.attr('action'), fields)

        then:
        participation.attr('value') == '1240'
        comments.attr('value') == '3610'
        response.statusCode() == 302
        User.withNewTransaction {
            User user = User.get(before.id)
            assert user.participationCounter == 1240
            assert user.commentCounter == 3610
            true
        }

        cleanup:
        User.withNewTransaction {
            User user = User.get(before.id)
            user.participationCounter = before.participation
            user.commentCounter = before.comments
            user.save(flush: true, failOnError: true)
        }
    }

    void "a logged-in player stays signed in after an administrator renames the account"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        Long userId = User.withNewTransaction { User.findByUsername('user2').id }

        when:
        User.withNewTransaction {
            User user = User.get(userId)
            user.username = 'user2renamed'
            user.save(flush: true, failOnError: true)
        }
        def account = get(client, '/myself/myAccount')

        then:
        account.statusCode() == 200
        account.body().contains('user2renamed')

        cleanup:
        User.withNewTransaction {
            User user = User.get(userId)
            user.username = 'user2'
            user.save(flush: true, failOnError: true)
        }
    }

    void "saving a profile trims spaces around the email address"() {
        given:
        def client = newClient()
        signIn(client, 'user3')
        String previousEmail = User.withNewTransaction { User.findByUsername('user3').email }

        when:
        def page = Jsoup.parse(get(client, '/myself/editMyProfile').body())
        def form = page.selectFirst('form')
        def fields = form.formData().collect { [it.key(), it.value()] }
        fields = fields.collect { it[0] == 'email' ? ['email', "  ${previousEmail}  "] : it }
        def saved = post(client, '/myself/updateMyProfile', fields)

        then:
        saved.statusCode() == 302
        User.withNewTransaction { User.findByUsername('user3').email } == previousEmail

        cleanup:
        User.withNewTransaction {
            User user = User.findByUsername('user3')
            user.email = previousEmail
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
        def response = post(client, '/session/vote', [['id', ids.session as String], ['firstChoiceBestPlayer', 'user1'], ['_action_vote', 'vote']])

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
        def response = post(client, '/team/team', [['id', entryId as String], ['comment', 'See you there'], ['_action_postBlogComment', 'Post']])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/team\/displayBlogEntry\/${entryId}#comment\d+/
        BlogComment.withNewTransaction { BlogComment.countByBlogEntry(BlogEntry.get(entryId)) } == 1

        cleanup:
        BlogEntry.withNewTransaction {
            BlogEntry entry = BlogEntry.get(entryId)
            BlogComment.findAllByBlogEntry(entry)*.delete(flush: true)
            entry.delete(flush: true)
            User.findByUsername('turman').commentCounter = commentsBefore
        }
    }

    void "a missing public page returns 404"() {
        when:
        def response = get(newClient(), '/site/does-not-exist-xyz')

        then:
        response.statusCode() == 404
        response.body().contains('Page not found')
        response.body().contains('flexygames.css')
        response.body().contains('status-card')
        !response.body().contains('id="mainNav"')
    }

    void "an admin controller is not reachable without the admin namespace #path"() {
        when:
        def response = get(newClient(), path)

        then:
        response.statusCode() == 404
        response.body().contains('Page not found')

        where:
        path << ['/user/index', '/setting/index', '/pushSubscription/index', '/role/index']
    }

    void "the login and access denied pages show request values as text"() {
        when:
        def login = get(newClient(), '/authentification/login?targetUri=%22%3E%3Cb%3Ex%3C%2Fb%3E&username=%3Cb%3Ey%3C%2Fb%3E')
        def denied = get(newClient(), '/authentification/unauthorized?targetUri=%3Cb%3Ex%3C%2Fb%3E')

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
        location(response).contains('/authentification/unauthorized')

        where:
        path << ['/admin/index', '/admin/user/index', '/admin/role/edit/1', '/admin/setting/index', '/admin/pushSubscription/index',
                 '/admin/previewInactiveUsers?months=12', '/admin/previewMergePlayers?keepToken=turman&absorbToken=user1']
    }

    void "a visitor who is not signed in is asked to sign in before posting a blog comment"() {
        given:
        def client = newClient()
        Long entryId = BlogEntry.withNewTransaction {
            new BlogEntry(team: Team.list(max: 1)[0], user: User.findByUsername('turman'), date: new Date(),
                    title: 'Season start', body: '<p>Welcome</p>').save(flush: true, failOnError: true).id
        }

        when:
        post(client, '/team/team', [['id', entryId as String], ['comment', 'Hello'], ['_action_postBlogComment', 'Post']])
        def page = get(client, "/team/displayBlogEntry/${entryId}")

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
        location(response).contains('/authentification/login')
    }

    void "the profile form leaves the birth year empty until the player chooses one"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Integer previousYear = User.withNewTransaction { User.findByUsername('turman').yearBirthDate }
        User.withNewTransaction {
            User user = User.findByUsername('turman')
            user.yearBirthDate = null
            user.save(flush: true, failOnError: true)
        }

        when:
        def page = Jsoup.parse(get(client, '/myself/editMyProfile').body())
        def select = page.selectFirst('select[name=yearBirthDate]')
        def selected = select.select('option[selected]')
        def form = page.selectFirst('form')
        def fields = form.formData().collect { [it.key(), it.value()] }
        def saved = post(client, '/myself/updateMyProfile', fields)
        def account = Jsoup.parse(get(client, '/myself/myAccount').body())

        then:
        select != null
        select.selectFirst('option')?.attr('value') == ''
        selected.size() <= 1
        (selected ? selected.first().attr('value') : select.selectFirst('option').attr('value')) == ''
        select.select('option').last().attr('value') == String.valueOf(Calendar.instance.get(Calendar.YEAR))
        saved.statusCode() == 302
        User.withNewTransaction { User.findByUsername('turman').yearBirthDate } == null
        account.select('td.name').find { it.text() in ['Birth year', 'Année de naissance'] }?.nextElementSibling()?.text() == '–'

        cleanup:
        User.withNewTransaction {
            User user = User.findByUsername('turman')
            user.yearBirthDate = previousYear
            user.save(flush: true, failOnError: true)
        }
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
        def response = get(newClient(), '/session/show/999999')

        then:
        response.statusCode() == 302
        location(response).endsWith('/session/list')
    }

    void "the admin list #path opens for an administrator"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        expect:
        get(client, path).statusCode() == 200

        where:
        path << ['/admin/index'] + ADMIN_CONTROLLERS.collect { "/admin/${it}/index" }
    }

    void "the admin dashboard links every domain screen, including team, session and playground"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        when:
        def page = get(client, '/admin/index')
        def links = Jsoup.parse(page.body()).select('a.fx-admin-controller').collect { it.attr('href') }

        then:
        page.statusCode() == 200
        links.size() == ADMIN_CONTROLLERS.size()
        ADMIN_CONTROLLERS.every { name ->
            links.any { it == "/admin/${name}" || it == "/admin/${name}/index" }
        }
    }

    void "the admin dashboard offers a preview of inactive accounts before any deletion"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        when:
        def dashboard = get(client, '/admin/index')
        def preview = get(client, '/admin/previewInactiveUsers?months=12')
        def invalid = get(client, '/admin/previewInactiveUsers?months=0')

        then:
        dashboard.statusCode() == 200
        dashboard.body().contains('previewInactiveUsers')
        preview.statusCode() == 200
        preview.body().contains('/admin/index') || preview.body().contains('deleteInactiveUsers')
        invalid.statusCode() == 302
        location(invalid).contains('/admin/index')
    }

    void "the admin dashboard offers a preview before merging two players"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        when:
        def dashboard = get(client, '/admin/index')
        def preview = get(client, '/admin/previewMergePlayers?keepToken=user1&absorbToken=user2')
        def same = get(client, '/admin/previewMergePlayers?keepToken=user1&absorbToken=user1')
        def missing = get(client, '/admin/previewMergePlayers?keepToken=user1&absorbToken=nobody-merge')

        then:
        dashboard.statusCode() == 200
        dashboard.body().contains('previewMergePlayers')
        dashboard.body().contains('fx-admin-tool-wip')
        dashboard.body().contains('WIP')
        preview.statusCode() == 200
        preview.body().contains('mergePlayers')
        preview.body().contains('user1')
        preview.body().contains('user2')
        same.statusCode() == 302
        location(same).contains('/admin/index')
        missing.statusCode() == 302
        location(missing).contains('/admin/index')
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
        location(response).endsWith("/team/show/${teamId}")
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
        location(response).endsWith("/team/show/${teamId}")
        Membership.withNewSession { Membership.get(membershipId) } != null
    }

    void "every stylesheet, script and image of #page loads"() {
        given:
        def client = newClient()
        String path = page == 'a session page'
                ? "/session/show/${Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }}"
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

    void "the text editor of the comments and of the blog has its #lang texts"() {
        given:
        Map ids = createSessionComment('turman', '<p>Mine</p>')
        def client = newClient()
        signIn(client, 'turman')
        String previousLanguage = User.withNewTransaction { User.findByUsername('turman').language }
        Long teamId = Team.withNewTransaction { Team.list(max: 1)[0].id }

        when:
        get(client, "/site/language?lang=${lang}")
        def sessionPage = Jsoup.parse(get(client, "/session/show/${ids.session}").body())
        def blogPage = Jsoup.parse(get(client, "/manager/editBlogEntry?teamId=${teamId}").body())

        then:
        sessionPage.selectFirst('html').attr('lang') == lang
        sessionPage.select('[data-ckeditor-translation$=/translations/fr.umd.js]').size() == translations
        blogPage.selectFirst('textarea#body') != null
        blogPage.select('script[src$=/translations/fr.umd.js]').size() == translations

        cleanup:
        User.withNewTransaction { User.findByUsername('turman').language = previousLanguage }
        deleteSessionComments(ids.session)

        where:
        lang | translations
        'fr' | 1
        'en' | 0
    }

    void "the admin playground form saves latitude and longitude written with a #separator in #lang"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Map before = Playground.withNewTransaction {
            Playground playground = Playground.list(max: 1, sort: 'id').first()
            [id: playground.id, latitude: playground.latitude, longitude: playground.longitude]
        }
        String previousLanguage = User.withNewTransaction { User.findByUsername('turman').language }

        when:
        get(client, "/site/language?lang=${lang}")
        def page = Jsoup.parse(get(client, "/admin/playground/edit/${before.id}").body())
        def form = page.selectFirst('form:has(input[name=latitude])')
        def fields = form.formData().collect { [it.key(), it.value()] }
        fields = fields.collect {
            if (it[0] == 'latitude') {
                ['latitude', latitude]
            } else if (it[0] == 'longitude') {
                ['longitude', longitude]
            } else {
                it
            }
        }
        def response = post(client, form.attr('action'), fields)

        then:
        response.statusCode() == 302
        Playground.withNewTransaction {
            Playground playground = Playground.get(before.id)
            assert playground.latitude == 48.2222f
            assert playground.longitude == 2.3333f
            true
        }

        cleanup:
        Playground.withNewTransaction {
            Playground playground = Playground.get(before.id)
            playground.latitude = before.latitude
            playground.longitude = before.longitude
            playground.save(flush: true, failOnError: true)
        }
        User.withNewTransaction {
            User user = User.findByUsername('turman')
            user.language = previousLanguage
            user.save(flush: true, failOnError: true)
        }

        where:
        lang | separator | latitude  | longitude
        'fr' | 'comma'   | '48,2222' | '2,3333'
        'fr' | 'point'   | '48.2222' | '2.3333'
        'en' | 'comma'   | '48,2222' | '2,3333'
        'en' | 'point'   | '48.2222' | '2.3333'
    }

    void "a playground without position is left off the map and its page says so"() {
        given:
        Long id = Playground.withNewTransaction { new Playground(name: 'Field without position').save(flush: true, failOnError: true).id }

        when:
        def list = get(newClient(), '/playground/list')
        def page = get(newClient(), "/playground/show/${id}")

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
        page.body() =~ /class="bar-label"><a href="\/team\/show\/\d+"/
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
                HttpRequest.newBuilder(url('/session/post'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString("id=${sessionId}&comment=See+you+there"))
                        .build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/session\/show\/${sessionId}#comment\d+/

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
        def response = post(client, '/session/editComment', [['id', ids.comment as String], ['comment', 'Line one\r\nLine & two']])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/session\/show\/${ids.session}#comment${ids.comment}/
        SessionComment.withNewTransaction {
            SessionComment comment = SessionComment.get(ids.comment)
            assert comment.text.contains('Line one')
            assert comment.text.contains('Line &amp; two')
            assert !comment.text.contains('First version')
            comment.lastEdit != null
        }

        and:
        def page = Jsoup.parse(get(client, "/session/show/${ids.session}").body())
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
        def response = post(client, '/session/post', [['id', sessionId as String], ['comment', fromEditor], ['format', 'html']])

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
        post(client, '/session/editComment', [['id', ids.comment as String], ['comment', '<p>New</p>\n<p><em>text</em></p>'], ['format', 'html']])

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
        def page = Jsoup.parse(get(client, "/session/show/${ids.session}").body())

        then:
        page.select('script[src*=ckeditor]').isEmpty()
        page.selectFirst('script[src*=comment.js]') != null
        page.selectFirst('form.comment-form textarea[data-rich-editor]') != null
        page.selectFirst("#comment${ids.comment} textarea[data-rich-editor]") != null
        page.selectFirst("#comment${ids.comment} input[name=format]").attr('value') == 'html'
        page.selectFirst('[data-ckeditor-script]').attr('data-ckeditor-script').contains('ckeditor5')

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "the comment, composition and match sheet zones of a past session are sent without reloading the page"() {
        given:
        def client = newClient()
        signIn(client, 'user1')
        Long sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }

        when:
        def page = Jsoup.parse(get(client, "/session/show/${sessionId}").body())

        then:
        page.selectFirst('script[src*=ajax-forms.js]') != null
        page.selectFirst('#fx-comments[data-fx-ajax]').attr('data-fx-ajax') == 'nav.fx-jump'
        page.select('#fx-comments form').size() >= 2
        page.selectFirst('#fx-compositions[data-fx-ajax]').attr('data-fx-ajax') == 'nav.fx-jump'
        page.selectFirst('#fx-scoresheet[data-fx-ajax]').attr('data-fx-ajax') == 'nav.fx-jump'
    }

    void "the carpool zone is sent without reloading the page, and gives each accepted request its car and pickup time"() {
        given:
        def driver = newClient()
        signIn(driver, 'user1')
        def enquirer = newClient()
        signIn(enquirer, 'user2')
        String sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        post(driver, '/session/addCarpoolProposal', [['id', sessionId], ['freePlaceNbr', '3'], ['carDescription', 'Blue car']])
        post(enquirer, '/session/addCarpoolRequest', [['id', sessionId], ['pickupLocation', 'Station']])
        String proposalId = CarpoolProposal.withNewSession { CarpoolProposal.findByCarDescription('Blue car').id }
        String requestId = CarpoolRequest.withNewSession { CarpoolRequest.findByPickupLocation('Station').id }

        when:
        post(driver, '/session/updateCarpoolProposal', [['id', proposalId], ['approvedRequestIds', "${requestId},"], ['seatIndexes', '1,'],
                                                        ["pickupTimeForProposal${proposalId}Seat1".toString(), "18h'30\""]])
        def zone = Jsoup.parse(get(driver, "/session/show/${sessionId}").body()).selectFirst('#fx-carpool')
        def card = zone.selectFirst("#carpoolRequestOf${requestId}")

        then:
        zone.attr('data-fx-ajax') == 'nav.fx-jump'
        zone.select('script').empty
        card.attr('data-proposal') == proposalId
        card.attr('data-pickup-time') == "18h'30\""

        cleanup:
        deleteCarpools()
    }

    void "a driver accepts a carpool request with its button, until the car is full"() {
        given:
        def driver = newClient()
        signIn(driver, 'user1')
        String sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        post(driver, '/session/addCarpoolProposal', [['id', sessionId], ['freePlaceNbr', '1'], ['carDescription', 'Blue car']])
        def others = ['user2', 'user3'].collect { String username ->
            def client = newClient()
            signIn(client, username)
            post(client, '/session/addCarpoolRequest', [['id', sessionId], ['pickupLocation', "Station of ${username}".toString()]])
            client
        }
        Long first = CarpoolRequest.withNewSession { CarpoolRequest.findByPickupLocation('Station of user2').id }
        Long second = CarpoolRequest.withNewSession { CarpoolRequest.findByPickupLocation('Station of user3').id }
        def acceptForms = { client ->
            Jsoup.parse(get(client, "/session/show/${sessionId}").body()).select('form.carpool-request-accept')*.attr('action')
        }

        expect: 'only a driver has the buttons'
        acceptForms(driver) == ["/session/acceptCarpoolRequest/${first}", "/session/acceptCarpoolRequest/${second}"]*.toString()
        acceptForms(others[0]).empty

        when: 'a player without a car tries'
        post(others[0], "/session/acceptCarpoolRequest/${second}", [])

        then:
        CarpoolRequest.withNewSession { CarpoolRequest.get(second).driver } == null

        when:
        def response = post(driver, "/session/acceptCarpoolRequest/${first}", [])

        then:
        response.statusCode() == 302
        location(response).endsWith("/session/show/${sessionId}")
        CarpoolRequest.withNewSession { CarpoolRequest.get(first).driver.driver.username } == 'user1'
        acceptForms(driver).empty

        when: 'the only seat is taken'
        post(driver, "/session/acceptCarpoolRequest/${second}", [])

        then:
        CarpoolRequest.withNewSession { CarpoolRequest.get(second).driver } == null

        cleanup:
        deleteCarpools()
    }

    void "a driver cannot accept a request already accepted by another driver"() {
        given:
        def clients = ['user1', 'user2', 'user3'].collect { String username ->
            def client = newClient()
            signIn(client, username)
            client
        }
        String sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        clients[0..1].each {
            post(it, '/session/addCarpoolProposal', [['id', sessionId], ['freePlaceNbr', '3'], ['carDescription', 'Blue car']])
        }
        post(clients[2], '/session/addCarpoolRequest', [['id', sessionId], ['pickupLocation', 'Station']])
        Long requestId = CarpoolRequest.withNewSession { CarpoolRequest.findByPickupLocation('Station').id }

        when:
        post(clients[0], "/session/acceptCarpoolRequest/${requestId}", [])
        post(clients[1], "/session/acceptCarpoolRequest/${requestId}", [])

        then:
        CarpoolRequest.withNewSession { CarpoolRequest.get(requestId).driver.driver.username } == 'user1'

        cleanup:
        deleteCarpools()
    }

    void "#username deletes the carpool request of user2: #deleted"() {
        given:
        def enquirer = newClient()
        signIn(enquirer, 'user2')
        String sessionId = Session.withNewSession { Session.list(max: 1, sort: 'id').first().id }
        post(enquirer, '/session/addCarpoolRequest', [['id', sessionId], ['pickupLocation', 'Station']])
        Long requestId = CarpoolRequest.withNewSession { CarpoolRequest.findByPickupLocation('Station').id }
        def client = newClient()
        signIn(client, username)

        when:
        def form = Jsoup.parse(get(client, "/session/show/${sessionId}").body()).selectFirst("#carpoolRequestOf${requestId} form")
        def response = post(client, "/session/removeCarpoolRequest/${requestId}", [])

        then:
        (form != null) == deleted
        response.statusCode() == 302
        location(response).endsWith("/session/show/${sessionId}")
        CarpoolRequest.withNewSession { CarpoolRequest.exists(requestId) } == !deleted

        cleanup:
        deleteCarpools()

        where:
        username | deleted
        'user2'  | true
        'turman' | true
        'user3'  | false
    }

    void "a player cannot edit the comment of another player"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        Map ids = createSessionComment('user1', 'Not yours')

        when:
        def response = post(client, '/session/editComment', [['id', ids.comment as String], ['comment', 'Changed']])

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
        Jsoup.parse(get(author, "/session/show/${ids.session}").body())
                .select("#comment${ids.comment} form[action*=deleteComment], #comment${ids.comment} form[action*=editComment]").size() == 2
        Jsoup.parse(get(author, "/session/show/${ids.session}").body())
                .selectFirst("#comment${ids.comment} form[action*=deleteComment]").attr('data-fx-confirm') != ''
        Jsoup.parse(get(other, "/session/show/${ids.session}").body())
                .select("#comment${ids.comment} form[action*=deleteComment], #comment${ids.comment} form[action*=editComment]").isEmpty()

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
        def response = post(client, '/session/deleteComment', [['id', ids.comment as String]])

        then:
        response.statusCode() == 302
        location(response) ==~ /.*\/session\/show\/${ids.session}#comments/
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
        def response = post(client, '/session/deleteComment', [['id', ids.comment as String]])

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
        def response = get(client, "/session/deleteComment/${ids.comment}")

        then:
        response.statusCode() == 405
        SessionComment.withNewTransaction { SessionComment.get(ids.comment) } != null

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a player reacts to a comment then takes the reaction back, and the page shows it to everyone"() {
        given:
        Map ids = createSessionComment('user1', 'Who is in?')
        def client = newClient()
        signIn(client, 'user2')
        Closure<List> buttons = { HttpClient reader ->
            Jsoup.parse(get(reader, "/session/show/${ids.session}").body()).select("#comment${ids.comment} .comment-reaction").toList()
        }

        when:
        def response = post(client, '/session/react', [['id', ids.comment as String], ['emoji', '👍']])
        def mine = buttons(client)
        def visitor = buttons(newClient())

        then:
        response.statusCode() == 302
        location(response).endsWith("/session/show/${ids.session}#comment${ids.comment}")
        mine*.val() == ['👍']
        mine[0].attr('aria-pressed') == 'true'
        mine[0].text() == '👍 1'
        visitor*.text() == ['👍 1']
        visitor[0].tagName() == 'span'

        when:
        post(client, '/session/react', [['id', ids.comment as String], ['emoji', '👍']])

        then:
        buttons(client).isEmpty()

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a script gets the reaction bar alone, and an error status for a wrong emoji"() {
        given:
        Map ids = createSessionComment('user1', 'Who is in?')
        def client = newClient()
        signIn(client, 'user2')

        when:
        def added = post(client, '/session/react', [['id', ids.comment as String], ['emoji', '⚽'], ['fragment', 'true']])
        def refused = post(client, '/session/react', [['id', ids.comment as String], ['emoji', 'nope'], ['fragment', 'true']])
        def missing = post(client, '/session/react', [['id', '<script>alert(1)</script>'], ['emoji', '⚽'], ['fragment', 'true']])

        then:
        added.statusCode() == 200
        !added.body().contains('id="mainNav"')
        Jsoup.parse(added.body()).select('.comment-reactions .comment-reaction').text() == '⚽ 1'
        Jsoup.parse(added.body()).select('.comment-reaction-names').text() == '⚽ user2'
        refused.statusCode() == 400
        refused.body() == 'Only an emoji can be used as a reaction.'
        missing.statusCode() == 404
        missing.headers().firstValue('Content-Type').get().startsWith('text/plain')

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "an unknown comment id is shown as text, never as HTML"() {
        given:
        def client = newClient()
        signIn(client, 'user2')

        when:
        def response = post(client, '/session/react', [['id', '<img src=x onerror=alert(1)>'], ['emoji', '⚽']])
        def page = Jsoup.parse(get(client, '/session/list').body())

        then:
        response.statusCode() == 302
        page.selectFirst('.errors').text().contains('<img src=x onerror=alert(1)>')
        page.select('.errors img').isEmpty()
    }

    void "any signed-in player can turn push on and off for a browser, a visitor cannot"() {
        given:
        def client = newClient()
        signIn(client, 'user2')
        String body = '{"endpoint":"https://push.example.org/pages","keys":{"p256dh":"abc","auth":"abc"}}'
        Closure<Integer> send = { HttpClient sender, String action ->
            sender.send(HttpRequest.newBuilder(url("/push/${action}")).header('Content-Type', 'application/json')
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).statusCode()
        }
        Closure<List<String>> owners = {
            PushSubscription.withNewTransaction { PushSubscription.findAllByEndpoint('https://push.example.org/pages')*.user*.username }
        }

        expect:
        send(newClient(), 'subscribe') == 302
        owners() == []
        send(client, 'subscribe') == 204
        owners() == ['user2']
        send(client, 'unsubscribe') == 204
        owners() == []
    }

    void "a mention is a link on the page, and the comment box knows where to search players"() {
        given:
        Map ids = createSessionComment('user1', '<p>Hi @user2</p>')
        def client = newClient()
        signIn(client, 'user3')

        when:
        def page = Jsoup.parse(get(client, "/session/show/${ids.session}").body())
        def visitor = Jsoup.parse(get(newClient(), "/session/show/${ids.session}").body())

        then:
        page.selectFirst("#comment${ids.comment} a.mention").text() == '@user2'
        page.selectFirst('#comments').attr('data-mention-url') == '/player/search'
        !visitor.selectFirst('#comments').hasAttr('data-mention-url')

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a visitor cannot react, and a GET request changes nothing"() {
        given:
        Map ids = createSessionComment('user1', 'Who is in?')
        def client = newClient()
        signIn(client, 'user2')

        when:
        def visitor = post(newClient(), '/session/react', [['id', ids.comment as String], ['emoji', '👍']])
        def link = get(client, "/session/react/${ids.comment}?emoji=${URLEncoder.encode('👍', StandardCharsets.UTF_8)}")

        then:
        visitor.statusCode() == 302
        location(visitor).contains('/authentification/')
        link.statusCode() == 405
        CommentReaction.withNewTransaction { CommentReaction.count() } == 0

        cleanup:
        deleteSessionComments(ids.session)
    }

    void "a social group has its own team tab and blog card, and its session hides compositions, scoresheet and min/max gauge"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Map ids = Session.withNewTransaction {
            Team team = Team.findByName(TEAM)
            Team volleyTeam = Team.findByName('ASAS Volleyball Team')
            Session social = Session.findByName("Apéro de fin d'année")
            [team: team.id, volleyTeam: volleyTeam.id, social: social.id]
        }

        when:
        def blog = get(client, "/team/show/${ids.team}?mode=blog")
        def volleyBlog = get(client, "/team/show/${ids.volleyTeam}?mode=blog")
        def socialTab = get(client, "/team/show/${ids.team}?mode=social")
        def trainingTab = get(client, "/team/show/${ids.team}?mode=training")
        def socialPage = get(client, "/session/show/${ids.social}")

        then:
        blog.statusCode() == 200
        blog.body().contains("Apéro de fin d&#39;année") || blog.body().contains("Apéro de fin d'année")
        blog.body().contains('Le Pub Saint-Michel, Paris')
        blog.body().contains('is-social')

        volleyBlog.statusCode() == 200
        !volleyBlog.body().contains('is-social')

        socialTab.statusCode() == 200
        socialTab.body().contains('Événements sociaux pour ASAS UrbanFoot Team')
        socialTab.body().contains("Apéro de fin d&#39;année") || socialTab.body().contains("Apéro de fin d'année")
        !socialTab.body().contains('name="sessionGroupForm"')

        trainingTab.statusCode() == 200
        !trainingTab.body().contains('Événements sociaux pour ASAS UrbanFoot Team')

        socialPage.statusCode() == 200
        socialPage.body().contains('Le Pub Saint-Michel, Paris')
        socialPage.body().contains('google.com/maps/search')
        socialPage.body().contains('fx-gauge--social')
        !socialPage.body().contains('fx-gauge-bar')
        !socialPage.body().contains('class="fx-free"')
        !socialPage.body().contains('id="fx-compositions"')
        !socialPage.body().contains('id="fx-scoresheet"')
        !socialPage.body().contains('fx-player-lasttime')
        socialPage.body().contains('id="fx-participants"')
        socialPage.body().contains('id="fx-tasks"')
        socialPage.body().contains('id="fx-comments"')
        socialPage.body().contains('id="fx-carpool"')
    }

    void "a manager creates the first social event of a team and its social group is created automatically"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Long teamId = Team.withNewTransaction { Team.findByName('ASAS Volleyball Team').id }

        when:
        def socialTab = get(client, "/team/show/${teamId}?mode=social")
        def formPage = get(client, "/manager/createSocialSession/${teamId}?create=1")
        def form = Jsoup.parse(formPage.body())
        String typeId = form.selectFirst('input[name="type.id"]').attr('value')
        String socialTeamId = form.selectFirst('input[name="socialTeamId"]').attr('value')
        def createResp = post(client, '/manager/addSession', [
                ['create', '1'],
                ['socialTeamId', socialTeamId],
                ['type.id', typeId],
                ['name', 'Resto de rentrée'],
                ['description', 'Menu pizza'],
                ['date', 'struct'],
                ['date_year', '2027'],
                ['date_month', '1'],
                ['date_day', '20'],
                ['date_hour', '20'],
                ['date_minute', '00'],
                ['duration', '120'],
                ['rdvBeforeStart', '0'],
                ['lockingTime', '0'],
                ['playground.id', ''],
                ['customLocation', 'Pizzeria Mario, Lyon']
        ])

        then:
        socialTab.statusCode() == 200
        socialTab.body().contains('_action_createSocialSession')
        formPage.statusCode() == 200
        formPage.body().contains('name="customLocation"')
        form.selectFirst('select[name="group.id"]') == null
        socialTeamId == teamId as String
        createResp.statusCode() == 302
        location(createResp) ==~ /.*\/session\/show\/\d+/

        and:
        Long createdId = (location(createResp) =~ /\/session\/show\/(\d+)/)[0][1] as Long
        Session.withNewTransaction {
            Session s = Session.get(createdId)
            assert s != null
            assert s.playground == null
            assert s.customLocation == 'Pizzeria Mario, Lyon'
            assert s.name == 'Resto de rentrée'
            assert s.group.social
            assert s.group.name == 'Événements sociaux pour ASAS Volleyball Team'
            true
        }

        cleanup:
        Session.withNewTransaction {
            Session s = Session.findByName('Resto de rentrée')
            SessionGroup g = s?.group
            if (s) {
                Reminder.findAllBySession(s)*.delete(flush: true)
                s.delete(flush: true)
            }
            if (g && g.name == 'Événements sociaux pour ASAS Volleyball Team') {
                Team team = Team.get(teamId)
                team.removeFromSessionGroups(g)
                team.save(flush: true)
                g.delete(flush: true)
            }
        }
    }

    void "a non-social session still requires a playground and a group cannot be both competition and social"() {
        expect:
        SessionGroup.withNewTransaction {
            GameType foot = GameType.findByName('Football')
            SessionGroup invalid = new SessionGroup(name: 'Invalid', competition: true, social: true, defaultType: foot,
                    defaultMinPlayerNbr: 5, defaultMaxPlayerNbr: 10, defaultPreferredPlayerNbr: 10,
                    defaultDuration: 60, defaultLockingTime: 0)
            assert !invalid.validate()
            assert invalid.errors.hasFieldErrors('social')

            SessionGroup trainingGroup = SessionGroup.findByCompetitionAndSocial(false, false) ?:
                    SessionGroup.list().find { !it.competition && !it.social }
            Session noPg = new Session(date: new Date() + 10, type: foot, group: trainingGroup, playground: null)
            assert !noPg.validate()
            assert noPg.errors.hasFieldErrors('playground')
            true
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
            'composition', 'compositionItem', 'gameAction', 'gameSkill', 'gameType', 'membership', 'participation',
            'playground', 'pushSubscription', 'reminder', 'role', 'session', 'sessionComment', 'sessionGroup',
            'sessionRound', 'sessionWatcher', 'setting', 'subscription', 'task', 'taskType', 'team', 'user', 'vote']

    // Seed users from BootStrap share the same password.
    private HttpResponse<String> signIn(HttpClient client, String username) {
        client.send(
                HttpRequest.newBuilder(url('/authentification/signIn'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString("username=${username}&password=gluar"))
                        .build(),
                HttpResponse.BodyHandlers.ofString())
    }

    private static void deleteCarpools() {
        CarpoolRequest.withNewTransaction {
            CarpoolRequest.findAllByPickupLocationLike('Station%')*.delete()
            CarpoolProposal.findAllByCarDescription('Blue car')*.delete()
        }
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
