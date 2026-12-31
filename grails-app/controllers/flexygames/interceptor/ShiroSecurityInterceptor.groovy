package flexygames.interceptor

import java.text.SimpleDateFormat

import org.apache.shiro.SecurityUtils
import org.springframework.web.servlet.support.RequestContextUtils

import flexygames.User

class ShiroSecurityInterceptor {

    int order = HIGHEST_PRECEDENCE+100

    def messageSource

    ShiroSecurityInterceptor() {
        matchAll()
                .excludes(uri: '/static/**')
                .excludes(uri: '/favicon.ico')
                .excludes(uri: '/robots.txt')
    }

	boolean before() {
        // ErrorPageFilter forwards 404/500 after Shiro has left the request thread.
        if (request.getAttribute('jakarta.servlet.error.status_code') != null) {
            return true
        }

        // Ignore direct views (e.g. the default main index page).
        if (!controllerName) {
            return true
        }

        // The service worker, the manifest and the public key are fetched by the browser before login.
        if (controllerName == 'push' && actionName in ['serviceWorker', 'manifest', 'publicKey']) {
            return true
        }

        // Any signed-in player can turn push on or off. These are script calls, so a visitor gets a 401, not the login page.
        if (controllerName == 'push' && actionName in ['subscribe', 'unsubscribe']) {
            if (SecurityUtils.subject.principal) {
                return true
            }
            render(status: 401, contentType: 'application/json', text: '{"error":"login"}')
            return false
        }

        // turman : no access control for some controllers.
        if (controllerName in ['authentification', 'player', 'playground', 'site', 'team', 'fileUpload']) {
            return true
        }

        // turman : no access control for some controllers AND actions.
        if ((controllerName == 'session' && actionName == 'list') ||
                (controllerName == 'session' && actionName == 'show')) {
            return true
        }

        // turman: restrict access to team manager for some controllers
        // TOO DIFFICULT because access control are too much specific to action (so it's done in each action)
        //if (controllerName in ['manager']) { }

        // turman: admin controllers are restricted to users with the "Administrator" role
        // USELESS because Administrator role has already all permissions !
        //if (! controllerName in ['admin', 'stats', 'player', 'team', 'playground', 'session', 'fileUploader']) { }

        // Access control by convention.
        if (!accessControl()) {
            flash.message = messageSource.getMessage('fx.flash.loginNeeded', null, RequestContextUtils.getLocale(request))
            return false
        }
        true
    }

    boolean after() {
        true
    }

    void afterView() {
        // no-op
    }
}
