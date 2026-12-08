package flexygames.interceptor

import org.apache.shiro.SecurityUtils

import flexygames.User

class  LoggingInterceptor {

    int order = HIGHEST_PRECEDENCE+99

    LoggingInterceptor() {
        matchAll().excludes(controller:"assets")
    }

	boolean before() {
        if (controllerName && controllerName != 'images' && controllerName != 'css'
                && controllerName != 'js' && controllerName != 'favicon.ico') {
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
