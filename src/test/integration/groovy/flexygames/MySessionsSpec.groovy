package flexygames

import grails.testing.mixin.integration.Integration
import org.jsoup.Jsoup
import spock.lang.Specification

import java.net.CookieManager
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Integration
class MySessionsSpec extends Specification {

    void "my sessions starts on the current ISO week, including at the end of the year"() {
        given:
        def client = newClient()
        signIn(client, 'turman')
        Map current = IsoWeekCalendar.current()
        Map second = IsoWeekCalendar.plusWeeks(current.year as int, current.week as int, 1)

        when:
        def response = get(client, '/myself/mySessions')
        def page = Jsoup.parse(response.body())
        def titles = page.select('.fx-week-title')*.text()
        def nextHref = page.select('.fx-week-nav a').last()?.attr('href')

        then:
        response.statusCode() == 200
        titles.size() == 4
        titles[0] == "Week #${current.week} ${current.year}"
        titles[1] == "Week #${second.week} ${second.year}"
        nextHref.contains("year=${second.year}")
        nextHref.contains("week=${second.week}")
    }

    void "week 52 of 2026 is followed by week 53 of 2026 then week 1 of 2027"() {
        given:
        def client = newClient()
        signIn(client, 'turman')

        when:
        def response = get(client, '/myself/mySessions?year=2026&week=52')
        def page = Jsoup.parse(response.body())
        def titles = page.select('.fx-week-title')*.text()
        def nextHref = page.select('.fx-week-nav a').last()?.attr('href')

        then:
        response.statusCode() == 200
        titles == ['Week #52 2026', 'Week #53 2026', 'Week #1 2027', 'Week #2 2027']
        nextHref.contains('year=2026')
        nextHref.contains('week=53')
    }

    private HttpResponse<String> signIn(HttpClient client, String username) {
        client.send(
                HttpRequest.newBuilder(url('/authentification/signIn'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString("username=${username}&password=gluar"))
                        .build(),
                HttpResponse.BodyHandlers.ofString())
    }

    private HttpResponse<String> get(HttpClient client, String path) {
        client.send(HttpRequest.newBuilder(url(path)).build(), HttpResponse.BodyHandlers.ofString())
    }

    private static HttpClient newClient() {
        HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()
    }

    private URI url(String path) {
        URI.create("http://localhost:${serverPort}${path}")
    }
}
