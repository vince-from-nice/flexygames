package flexygames

import grails.gorm.transactions.Transactional
import groovy.json.JsonOutput
import nl.martijndwars.webpush.Encoding
import nl.martijndwars.webpush.Notification
import nl.martijndwars.webpush.PushService
import nl.martijndwars.webpush.Urgency
import org.apache.http.util.EntityUtils
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.jsoup.Jsoup
import org.springframework.beans.factory.DisposableBean
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.Security
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory

/**
 * Stores browser subscriptions and sends them a Web Push message after the current transaction commits,
 * so a rolled-back comment or status change never reaches a phone. The message is encrypted with
 * aes128gcm: current Chrome and Safari refuse the older aesgcm encoding.
 */
@Transactional
class WebPushService implements DisposableBean {

    static final String ICON = '/static/img/logo/flexygames-icon-114x114.png'
    static final int TTL_SECONDS = 7 * 24 * 60 * 60

    static {
        // web-push encrypts and signs with KeyPairGenerator.getInstance("ECDH", "BC").
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider())
        }
    }

    def grailsApplication

    private final ExecutorService executor = Executors.newFixedThreadPool(2, { Runnable runnable ->
        Thread thread = new Thread(runnable, 'flexygames-push')
        thread.daemon = true
        thread
    } as ThreadFactory)

    private volatile String publicKey
    private volatile PushService pushService

    void destroy() {
        executor.shutdownNow()
    }

    String serverPublicKey() {
        ready()
        publicKey
    }

    /** Accepts the JSON shape produced by PushSubscription.toJSON() in the browser. */
    boolean subscribe(User user, String endpoint, String p256dh, String auth) {
        if (!user || !acceptableEndpoint(endpoint) || !acceptableKey(p256dh) || !acceptableKey(auth)) {
            return false
        }
        PushSubscription existing = PushSubscription.findByEndpoint(endpoint)
        if (existing) {
            existing.user = user
            existing.p256dh = p256dh
            existing.auth = auth
            existing.lastSeen = new Date()
            return existing.save(flush: true)
        }
        new PushSubscription(user: user, endpoint: endpoint, p256dh: p256dh, auth: auth, lastSeen: new Date()).save(flush: true)
    }

    void unsubscribe(User user, String endpoint) {
        if (!user || !endpoint) return
        PushSubscription.findByEndpointAndUser(endpoint, user)?.delete(flush: true)
    }

    /**
     * @param url a site path such as /sessions/show/4, or an absolute URL
     * @param urgent asks the phone to show the notification sooner (a reminder, a cancellation)
     */
    void notifyUsers(Collection users, String title, String body, String url, boolean urgent = false) {
        try {
            List<Long> ids = (users ?: []).findAll { it?.id && !it.guest }.collect { it.id as Long }.unique()
            if (!ids) return
            String safeTitle = plainText(title, 80) ?: 'FlexyGames'
            String safeBody = plainText(body, 180)
            String safeUrl = absolute(url)
            String payload = JsonOutput.toJson([title: safeTitle, body: safeBody, url: safeUrl, icon: ICON])
            Runnable task = {
                try {
                    ready()
                    PushSubscription.withNewSession {
                        // getAll leaves a null where a user was deleted between the request and this session.
                        List<User> found = User.getAll(ids).findAll { it }
                        if (!found) return
                        PushSubscription.findAllByUserInList(found).each { PushSubscription subscription ->
                            try {
                                int status = post(pushService, subscription.endpoint, subscription.p256dh, subscription.auth, payload, urgent)
                                if (status == 404 || status == 410) {
                                    subscription.delete(flush: true)
                                    log.info("Removed expired push subscription ${subscription.id} (HTTP ${status})")
                                } else if (status < 200 || status >= 300) {
                                    log.warn("Push subscription ${subscription.id} rejected with HTTP ${status}")
                                } else {
                                    log.info("Push sent to subscription ${subscription.id}")
                                }
                            } catch (Exception e) {
                                log.warn("Push subscription ${subscription.id} failed: ${e.class.simpleName}: ${e.message}")
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Web Push dispatch failed: ${e.message}")
                }
            }
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    void afterCommit() {
                        executor.execute(task)
                    }
                })
            } else {
                executor.execute(task)
            }
        } catch (Exception e) {
            log.warn("Web Push skipped: ${e.message}")
        }
    }

    String absolute(String url) {
        if (!url) return '/'
        if (url.startsWith('http://') || url.startsWith('https://')) return url
        String path = url.startsWith('/') ? url : '/' + url
        def configured = grailsApplication?.config?.grails?.serverURL
        String base = configured instanceof CharSequence ? configured.toString().trim() : ''
        if (!base || base == 'null') return path
        (base.endsWith('/') ? base.substring(0, base.length() - 1) : base) + path
    }

    static Map<String, String> generateKeys() {
        KeyPairGenerator generator = KeyPairGenerator.getInstance('EC')
        generator.initialize(new ECGenParameterSpec('secp256r1'))
        def pair = generator.generateKeyPair()
        def point = ((ECPublicKey) pair.public).getW()
        byte[] publicBytes = new byte[65]
        publicBytes[0] = (byte) 0x04
        copyUnsigned(publicBytes, 1, point.getAffineX())
        copyUnsigned(publicBytes, 33, point.getAffineY())
        byte[] privateBytes = new byte[32]
        copyUnsigned(privateBytes, 0, ((ECPrivateKey) pair.private).getS())
        [
                publicKey : Base64.urlEncoder.withoutPadding().encodeToString(publicBytes),
                privateKey: Base64.urlEncoder.withoutPadding().encodeToString(privateBytes)
        ]
    }

    private static void copyUnsigned(byte[] target, int offset, BigInteger value) {
        byte[] raw = value.toByteArray()
        int length = Math.min(32, raw.length)
        System.arraycopy(raw, raw.length - length, target, offset + 32 - length, length)
    }

    static boolean acceptableEndpoint(String endpoint) {
        if (!endpoint || endpoint.length() > 2000) return false
        try {
            URI uri = new URI(endpoint)
            if (!uri.host || uri.userInfo) return false
            if (uri.scheme == 'https') return true
            return uri.scheme == 'http' && uri.host in ['localhost', '127.0.0.1']
        } catch (ignored) {
            return false
        }
    }

    static boolean acceptableKey(String value) {
        value && value.length() <= 200 && value ==~ /[A-Za-z0-9\-_]+={0,3}/
    }

    static String plainText(String value, int max = 180) {
        if (!value) return ''
        String text = Jsoup.parse(value).text().replaceAll(/\s+/, ' ').trim()
        if (text.length() <= max) return text
        text.substring(0, Math.max(0, max - 3)) + '...'
    }

    static int post(PushService pushService, String endpoint, String p256dh, String auth, String payload, boolean urgent) {
        def notification = Notification.builder()
                .endpoint(endpoint)
                .userPublicKey(p256dh)
                .userAuth(auth)
                .payload(payload)
                .ttl(TTL_SECONDS)
                .urgency(urgent ? Urgency.HIGH : Urgency.NORMAL)
                .build()
        def response = pushService.send(notification, Encoding.AES128GCM)
        try {
            response.statusLine.statusCode
        } finally {
            EntityUtils.consumeQuietly(response.entity)
        }
    }

    private void ready() {
        if (pushService) return
        synchronized (this) {
            if (pushService) return
            Map keys = Setting.withNewTransaction {
                Setting publicRow = Setting.findByName('push.publicKey') ?: new Setting(name: 'push.publicKey')
                Setting privateRow = Setting.findByName('push.privateKey') ?: new Setting(name: 'push.privateKey')
                if (!publicRow.value || !privateRow.value) {
                    Map generated = generateKeys()
                    publicRow.value = generated.publicKey
                    privateRow.value = generated.privateKey
                    publicRow.save(failOnError: true, flush: true)
                    privateRow.save(failOnError: true, flush: true)
                    log.info('Web Push signing keys generated and stored')
                }
                [publicKey: publicRow.value, privateKey: privateRow.value]
            }
            publicKey = keys.publicKey
            def webmaster = grailsApplication?.config?.flexygames?.mailing?.webmaster
            String subject = webmaster ? "mailto:${webmaster}" : 'mailto:webmaster@flexygames.net'
            pushService = new PushService(publicKey, keys.privateKey, subject)
        }
    }
}
