package flexygames.interceptor

import org.apache.shiro.SecurityUtils

class LoggingInterceptor {

    int order = HIGHEST_PRECEDENCE+99

    LoggingInterceptor() {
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

        if (controllerName) {
            // keep init time for stats
            request.setProperty("timeBeforeController", System.currentTimeMillis())

            // logging every action, big brother is watching you !
            def username = SecurityUtils.getSubject().getPrincipal().toString()
            if (username == "null") username = "anonymous (" + request.remoteAddr + ")"
            log.info "User $username is doing ${controllerName}/${actionName}"
        }
        true
    }

    boolean after() {
        // keep current time for stats
        request.setProperty("timeAfterController", System.currentTimeMillis())
        true
    }

    void afterView() {
        // no-op
    }
}
