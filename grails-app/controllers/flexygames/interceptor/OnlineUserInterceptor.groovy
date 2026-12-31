package flexygames.interceptor

import org.apache.shiro.SecurityUtils

import flexygames.ShiroWildcardDbPrincipalHolder
import flexygames.User

class OnlineUserInterceptor {

    OnlineUserInterceptor() {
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
            def principal = SecurityUtils.subject?.principal
            if (principal instanceof ShiroWildcardDbPrincipalHolder && principal.id) {
                // Look up by id: Shiro keeps the username from login, which is stale after a rename.
                User user = User.get(principal.id)
                if (user) {
                    if (session.currentUser?.id != user.id || user.username != session.currentUser?.username) {
                        log.debug "Adding ${user.username} into session"
                        session.currentUser = user
                    }
                    request.currentUser = user
                }
            }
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
