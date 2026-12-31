package flexygames

import groovy.util.logging.Slf4j

@Slf4j
class BootStrap {

    def guestPlayerService
    def authentificationService

    def init = { servletContext ->
        log.info "***** FlexyGames: ApplicationBootStrap.init() started..."
        Locale.setDefault(new Locale("en"))
        authentificationService.applyRememberMeKey()
        // GORM writes collections (roles, permissions, memberships) only when a transaction commits.
        Role.withTransaction {
            if (!Role.findByName("Administrator")) {
                SampleData.create()
            } else {
                log.info "Database seems to be already populated => no objects creation !"
            }
            // The shared guest accounts, in every environment (created once, the first time this version starts)
            guestPlayerService.ensureGuestPool()
        }
        log.info "***** FlexyGames: ApplicationBootStrap.init() returned..."
    }

    def destroy = {
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() started..."
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() returned..."
    }

}
