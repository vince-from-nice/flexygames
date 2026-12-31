package flexygames

import grails.testing.mixin.integration.Integration
import org.apache.shiro.web.mgt.CookieRememberMeManager
import spock.lang.Specification

import java.net.CookieManager
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Integration
class RememberMeServiceSpec extends Specification {

    AuthentificationService authentificationService
    CookieRememberMeManager shiroRememberMeManager

    void "the remember-me cipher key is stored and reused"() {
        given:
        byte[] applied = shiroRememberMeManager.cipherKey
        String stored = Setting.withNewTransaction {
            Setting.findByName(RememberMeKey.SETTING_NAME)?.value
        }

        expect:
        applied.length in [16, 24, 32]
        stored
        RememberMeKey.decodeStoredKey(stored) == applied

        when:
        authentificationService.applyRememberMeKey()

        then:
        shiroRememberMeManager.cipherKey == applied
        Setting.withNewTransaction { Setting.findByName(RememberMeKey.SETTING_NAME).value } == stored
    }

    void "signing in with remember me opens a private page from the cookie alone"() {
        given:
        def client = newClient()

        when:
        def signIn = client.send(
                HttpRequest.newBuilder(url('/authentification/signIn'))
                        .header('Content-Type', 'application/x-www-form-urlencoded')
                        .POST(HttpRequest.BodyPublishers.ofString('username=turman&password=gluar&rememberMe=on'))
                        .build(),
                HttpResponse.BodyHandlers.ofString())
        String rememberMe = cookieValue(signIn, 'rememberMe')
        def remembered = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build()
        def account = remembered.send(
                HttpRequest.newBuilder(url('/myself/myAccount'))
                        .header('Cookie', "rememberMe=${rememberMe}")
                        .build(),
                HttpResponse.BodyHandlers.ofString())

        then:
        signIn.statusCode() == 302
        rememberMe
        rememberMe != 'deleteMe'
        account.statusCode() == 200
        account.body().contains('turman')
    }

    private static String cookieValue(HttpResponse<String> response, String name) {
        // Shiro first clears the previous cookie (deleteMe), then writes the new one.
        response.headers().allValues('Set-Cookie')
                .collect { it.split(';', 2)[0] }
                .findAll { it.startsWith("${name}=") }
                .collect { it.substring(name.length() + 1) }
                .findAll { it && it != 'deleteMe' }
                .last()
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
