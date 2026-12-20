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

        // turman: no access control for static resources
        if (controllerName == 'images' || controllerName == 'css'
                || controllerName == 'js' || controllerName == 'favicon.ico'
                || controllerName == 'robots.txt') {
            return true
        }

        // The service worker, the manifest and the public key are fetched by the browser before login.
        if (controllerName == 'push' && actionName in ['serviceWorker', 'manifest', 'publicKey']) {
            return true
        }

        // turman : no access control for some controllers.
        if (controllerName in ['auth', 'player', 'playgrounds', 'site', 'teams', 'fileUpload']) {
            return true
        }

        // turman : no access control for some controllers AND actions.
        if ((controllerName == 'sessions' && actionName == 'list') ||
                (controllerName == 'sessions' && actionName == 'show') ||
                (controllerName == 'sessions' && actionName == 'forecast') ||
                (controllerName == 'fileUploader' && actionName == 'show')) {
            return true
        }

        // turman: restrict access to team manager for some controllers
        // TOO DIFFICULT because access control are too much specific to action (so it's done in each action)
        //if (controllerName in ['manager']) { }

        // turman: admin controllers are restricted to users with the "Administrator" role
        // USELESS because Administrator role has already all permissions !
        //if (! controllerName in ['admin', 'stats', 'player', 'teams', 'playgrounds', 'sessions', 'fileUploader']) { }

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
