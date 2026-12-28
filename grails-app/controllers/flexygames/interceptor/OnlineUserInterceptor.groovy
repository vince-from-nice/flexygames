package flexygames.interceptor

import org.apache.shiro.SecurityUtils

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
            // If there is a user currently logged in
            def username = SecurityUtils.getSubject().getPrincipal().toString()
            if (username != "null" && username != "anonymous") {
                def user = User.findByUsername(SecurityUtils.getSubject().getPrincipal().toString())
                // if user isn't not already in session (which could happen with the "remember me" feature?), do it now
                if (user.username != session.currentUser?.username) {
                    log.debug "Adding $username into session"
                    session.currentUser = user
                }
                // Set the current user in the request scope
                request.currentUser = user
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
