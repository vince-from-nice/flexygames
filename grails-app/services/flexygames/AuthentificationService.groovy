package flexygames

import grails.gorm.transactions.Transactional
import grails.web.context.ServletContextHolder

@Transactional
class AuthentificationService {

    def logonUser(User user) {
        log.info "User $user.username is logged in"
        def onlineUsers = ServletContextHolder.getServletContext().onlineUsers
        if (onlineUsers == null) {
            log.info "Init the online users list"
            onlineUsers = new TreeSet<User>()
            ServletContextHolder.getServletContext().onlineUsers = onlineUsers
        }
        if (!onlineUsers*.username.contains(user.username)) {
            log.info "Adding $user.username to online users"
            onlineUsers.add(user)
        }
        user.lastLogin = new Date()
        if (!user.save()) log.warn "Unable to update last login for $user.username"
    }

    def logoutUser(User user) {
        log.info "User $user.username is logged out"
        def onlineUsers = ServletContextHolder.getServletContext().onlineUsers
        if (onlineUsers*.username.contains(user.username)) {
            onlineUsers.remove(user)
        }
    }
}
