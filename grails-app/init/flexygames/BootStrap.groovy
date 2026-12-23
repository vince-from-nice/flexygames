package flexygames

import groovy.util.logging.Slf4j

@Slf4j
class BootStrap {

    def guestPlayerService
    def rememberMeService

    def init = { servletContext ->
        log.info "***** FlexyGames: ApplicationBootStrap.init() started..."
        Locale.setDefault(new Locale("en"))
        rememberMeService.applyKey()
        // GORM writes collections (roles, permissions, memberships) only when a transaction commits.
        Role.withTransaction {
            if (!Role.findByName("Administrator")) {
                SampleData.create()
            } else {
                log.info "Database seems to be already populated => no objects creation !"
                renameLegacyControllerPermissions()
            }
            // The shared guest accounts, in every environment (created once, the first time this version starts)
            guestPlayerService.ensureGuestPool()
        }
        log.info "***** FlexyGames: ApplicationBootStrap.init() returned..."
    }

    private void renameLegacyControllerPermissions() {
        Map<String, String> renamed = [
                'sessions:*'     : 'session:*',
                'teams:*'        : 'team:*',
                'playgrounds:*'  : 'playground:*',
                'auth:*'         : 'authentification:*'
        ]
        Role.list().each { Role role ->
            renamed.each { String oldPermission, String newPermission ->
                if (role.permissions?.contains(oldPermission)) {
                    role.removeFromPermissions(oldPermission)
                    role.addToPermissions(newPermission)
                }
            }
            role.save()
        }
        User.list().each { User user ->
            renamed.each { String oldPermission, String newPermission ->
                if (user.permissions?.contains(oldPermission)) {
                    user.removeFromPermissions(oldPermission)
                    user.addToPermissions(newPermission)
                }
            }
            user.save()
        }
    }

    def destroy = {
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() started..."
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() returned..."
    }

}
