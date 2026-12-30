package flexygames

import grails.gorm.transactions.Transactional
import grails.web.context.ServletContextHolder
import org.apache.shiro.crypto.cipher.AesCipherService
import org.apache.shiro.web.mgt.CookieRememberMeManager

@Transactional
class AuthentificationService {

    CookieRememberMeManager shiroRememberMeManager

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

    /**
     * Keeps the Shiro remember-me cipher key stable across restarts. The plugin draws a new key at each
     * start when none is configured, which signs out every player who ticked "Se souvenir de moi".
     * The key lives in Setting, like the Web Push keys. FLEXYGAMES_REMEMBER_ME_KEY still wins when set,
     * for a process whose database does not survive a restart.
     */
    void applyRememberMeKey() {
        byte[] key = resolveRememberMeKey()
        shiroRememberMeManager.cipherKey = key
    }

    private byte[] resolveRememberMeKey() {
        String env = System.getenv(RememberMeKey.ENV_NAME)
        if (env) {
            byte[] key = RememberMeKey.asciiKey(env)
            persistRememberMeKey(key)
            return key
        }
        Setting.withNewTransaction {
            Setting row = Setting.findByName(RememberMeKey.SETTING_NAME)
            if (row?.value) {
                return RememberMeKey.decodeStoredKey(row.value)
            }
            byte[] generated = new AesCipherService().generateNewKey(256).encoded
            Setting created = row ?: new Setting(name: RememberMeKey.SETTING_NAME)
            created.value = RememberMeKey.encodeStoredKey(generated)
            created.save(failOnError: true, flush: true)
            log.info('Remember-me cipher key generated and stored')
            generated
        }
    }

    private void persistRememberMeKey(byte[] key) {
        String encoded = RememberMeKey.encodeStoredKey(key)
        Setting.withNewTransaction {
            Setting row = Setting.findByName(RememberMeKey.SETTING_NAME) ?: new Setting(name: RememberMeKey.SETTING_NAME)
            if (row.value != encoded) {
                row.value = encoded
                row.save(failOnError: true, flush: true)
            }
        }
    }
}
