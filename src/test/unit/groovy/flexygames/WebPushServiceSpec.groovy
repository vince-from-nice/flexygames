package flexygames

import com.sun.net.httpserver.HttpServer
import nl.martijndwars.webpush.PushService
import spock.lang.Specification

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64

class WebPushServiceSpec extends Specification {

    void "a comment keeps its words and loses its tags"() {
        expect:
        WebPushService.plainText('<p>See <b>you</b>   soon</p>') == 'See you soon'
        !WebPushService.plainText('<p>Hello <script>alert(1)</script></p>').contains('<')
        WebPushService.plainText('  line\n\nbreak  ') == 'line break'
        WebPushService.plainText('abcdef', 5) == 'ab...'
    }

    void "only a real push service address is stored"() {
        expect:
        WebPushService.acceptableEndpoint('https://fcm.googleapis.com/fcm/send/abc')
        WebPushService.acceptableEndpoint('http://127.0.0.1:9/push')
        !WebPushService.acceptableEndpoint('http://example.com/push')
        !WebPushService.acceptableEndpoint('javascript:alert(1)')
        !WebPushService.acceptableEndpoint('https://user:secret@fcm.googleapis.com/x')
        WebPushService.acceptableKey('abc-DEF_09')
        !WebPushService.acceptableKey('not a key')
    }

    void "a message is signed and encrypted for the subscription"() {
        given:
        Map keys = WebPushService.generateKeys()
        Map subscription = WebPushService.generateKeys()
        byte[] auth = new byte[16]
        new SecureRandom().nextBytes(auth)
        subscription.auth = Base64.urlEncoder.withoutPadding().encodeToString(auth)
        List<Map> received = []
        HttpServer server = HttpServer.create(new InetSocketAddress('127.0.0.1', 0), 0)
        server.createContext('/push') { exchange ->
            received << [
                    encoding     : exchange.requestHeaders.getFirst('Content-Encoding'),
                    authorization: exchange.requestHeaders.getFirst('Authorization'),
                    ttl          : exchange.requestHeaders.getFirst('TTL'),
                    body         : exchange.requestBody.readAllBytes()
            ]
            exchange.sendResponseHeaders(201, -1)
            exchange.close()
        }
        server.start()

        when:
        int status = WebPushService.post(
                new PushService(keys.publicKey, keys.privateKey, 'mailto:push@flexygames.test'),
                "http://127.0.0.1:${server.address.port}/push",
                subscription.publicKey, subscription.auth, '{"title":"Hello"}', false)

        then:
        status == 201
        received.size() == 1
        received[0].encoding == 'aes128gcm'
        received[0].authorization.startsWith('vapid t=')
        received[0].authorization.contains(', k=' + keys.publicKey)
        received[0].ttl == WebPushService.TTL_SECONDS.toString()
        received[0].body.length > 0
        new String(received[0].body, StandardCharsets.UTF_8) != '{"title":"Hello"}'

        cleanup:
        server.stop(0)
    }
}
