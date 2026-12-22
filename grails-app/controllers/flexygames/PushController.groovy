package flexygames

import groovy.json.JsonOutput

class PushController {

    def webPushService

    static allowedMethods = [subscribe: 'POST', unsubscribe: 'POST']

    def publicKey() {
        try {
            String key = webPushService.serverPublicKey()
            if (!key) {
                render(status: 503, contentType: 'application/json', text: '{"error":"unavailable"}')
                return
            }
            render(contentType: 'application/json', text: JsonOutput.toJson([publicKey: key]))
        } catch (Exception e) {
            log.error("Web Push public key unavailable: ${e.message}", e)
            render(status: 503, contentType: 'application/json', text: '{"error":"unavailable"}')
        }
    }

    def subscribe() {
        if (!request.currentUser) {
            render(status: 401, contentType: 'application/json', text: '{"error":"login"}')
            return
        }
        def body = request.JSON
        def keys = body?.get('keys')
        String endpoint = body?.get('endpoint')?.toString()
        boolean saved = webPushService.subscribe(
                request.currentUser,
                endpoint,
                keys?.get('p256dh')?.toString(),
                keys?.get('auth')?.toString())
        if (!saved) {
            log.warn("Push subscribe rejected for ${request.currentUser.username}")
            render(status: 400, contentType: 'application/json', text: '{"error":"invalid"}')
            return
        }
        log.info("Push subscribe saved for ${request.currentUser.username}: ${endpoint}")
        render(status: 204, text: '')
    }

    def unsubscribe() {
        if (!request.currentUser) {
            render(status: 401, contentType: 'application/json', text: '{"error":"login"}')
            return
        }
        String endpoint = request.JSON?.get('endpoint')?.toString()
        webPushService.unsubscribe(request.currentUser, endpoint)
        log.info("Push unsubscribe for ${request.currentUser.username}: ${endpoint}")
        render(status: 204, text: '')
    }

    /** Script served with Service-Worker-Allowed so it can control the whole site from /push/serviceWorker. */
    def serviceWorker() {
        response.setHeader('Service-Worker-Allowed', '/')
        // The registration asks the browser to consult this cache. A day matches the browser's own stale delay.
        response.setHeader('Cache-Control', 'max-age=86400')
        String script = workerScript()
        if (!script) {
            render(status: 404, text: '')
            return
        }
        render(text: script, contentType: 'text/javascript', encoding: 'UTF-8')
    }

    def manifest() {
        String icon = g.resource(dir: 'img/logo', file: 'flexygames-icon-114x114.png')
        String icon32 = g.resource(dir: 'img/logo', file: 'flexygames-icon-32x32.png')
        def document = [
                id              : '/',
                name            : 'FlexyGames',
                short_name      : 'FlexyGames',
                start_url       : g.createLink(controller: 'site', action: 'home'),
                scope           : '/',
                display         : 'standalone',
                background_color: '#10285c',
                theme_color     : '#10285c',
                icons           : [
                        [src: icon32, sizes: '32x32', type: 'image/png', purpose: 'any'],
                        [src: icon, sizes: '114x114', type: 'image/png', purpose: 'any']
                ]
        ]
        // A day lets the browser reuse the manifest instead of asking again on every page.
        response.setHeader('Cache-Control', 'max-age=86400')
        render(contentType: 'application/manifest+json', text: JsonOutput.toJson(document), encoding: 'UTF-8')
    }

    private String workerScript() {
        URL resource = servletContext.getResource('/js/push-sw.js')
        resource?.openStream()?.getText('UTF-8')
    }
}
