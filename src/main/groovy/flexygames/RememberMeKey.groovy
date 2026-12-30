package flexygames

import java.nio.charset.StandardCharsets
import java.security.InvalidKeyException
import java.util.Base64

/**
 * Encoding of the Shiro remember-me cipher key. The key itself is stored by AuthentificationService.
 */
class RememberMeKey {

    static final String SETTING_NAME = 'shiro.rememberMe.cipherKey'
    static final String ENV_NAME = 'FLEXYGAMES_REMEMBER_ME_KEY'

    static byte[] asciiKey(String value) {
        if (!value) {
            throw new InvalidKeyException("${ENV_NAME} is empty")
        }
        byte[] key = value.getBytes(StandardCharsets.US_ASCII)
        validateKey(key)
        key
    }

    static String encodeStoredKey(byte[] key) {
        validateKey(key)
        Base64.encoder.encodeToString(key)
    }

    static byte[] decodeStoredKey(String value) {
        byte[] key
        try {
            key = Base64.decoder.decode(value)
        } catch (IllegalArgumentException e) {
            throw new InvalidKeyException("Stored remember-me cipher key is not valid Base64", e)
        }
        validateKey(key)
        key
    }

    static void validateKey(byte[] key) {
        if (!(key?.length in [16, 24, 32])) {
            throw new InvalidKeyException('Remember-me cipher key must be 16, 24 or 32 bytes')
        }
    }
}
