package flexygames

import org.apache.shiro.crypto.cipher.AesCipherService
import org.apache.shiro.web.mgt.CookieRememberMeManager

import java.nio.charset.StandardCharsets
import java.security.InvalidKeyException
import java.util.Base64

/**
 * Keeps the Shiro remember-me cipher key stable across restarts. The plugin draws a new key at each
 * start when none is configured, which signs out every player who ticked "Se souvenir de moi".
 * The key lives in Setting, like the Web Push keys. FLEXYGAMES_REMEMBER_ME_KEY still wins when set,
 * for a process whose database does not survive a restart.
 */
class RememberMeService {

    static final String SETTING_NAME = 'shiro.rememberMe.cipherKey'
    static final String ENV_NAME = 'FLEXYGAMES_REMEMBER_ME_KEY'

    CookieRememberMeManager shiroRememberMeManager

    public void applyKey() {
        byte[] key = resolveKey()
        shiroRememberMeManager.cipherKey = key
    }

    private byte[] resolveKey() {
        String env = System.getenv(ENV_NAME)
        if (env) {
            byte[] key = asciiKey(env)
            persistKey(key)
            return key
        }
        Setting.withNewTransaction {
            Setting row = Setting.findByName(SETTING_NAME)
            if (row?.value) {
                return decodeStoredKey(row.value)
            }
            byte[] generated = new AesCipherService().generateNewKey(256).encoded
            Setting created = row ?: new Setting(name: SETTING_NAME)
            created.value = encodeStoredKey(generated)
            created.save(failOnError: true, flush: true)
            log.info('Remember-me cipher key generated and stored')
            generated
        }
    }

    public static byte[] asciiKey(String value) {
        if (!value) {
            throw new InvalidKeyException("${ENV_NAME} is empty")
        }
        byte[] key = value.getBytes(StandardCharsets.US_ASCII)
        validateKey(key)
        key
    }

    public static String encodeStoredKey(byte[] key) {
        validateKey(key)
        Base64.encoder.encodeToString(key)
    }

    public static byte[] decodeStoredKey(String value) {
        byte[] key
        try {
            key = Base64.decoder.decode(value)
        } catch (IllegalArgumentException e) {
            throw new InvalidKeyException("Stored remember-me cipher key is not valid Base64", e)
        }
        validateKey(key)
        key
    }

    public static void validateKey(byte[] key) {
        if (!(key?.length in [16, 24, 32])) {
            throw new InvalidKeyException('Remember-me cipher key must be 16, 24 or 32 bytes')
        }
    }

    private void persistKey(byte[] key) {
        String encoded = encodeStoredKey(key)
        Setting.withNewTransaction {
            Setting row = Setting.findByName(SETTING_NAME) ?: new Setting(name: SETTING_NAME)
            if (row.value != encoded) {
                row.value = encoded
                row.save(failOnError: true, flush: true)
            }
        }
    }
}
