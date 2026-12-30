package flexygames

import spock.lang.Specification

import java.nio.charset.StandardCharsets
import java.security.InvalidKeyException
import java.util.Base64

class RememberMeKeySpec extends Specification {

    void "an ASCII key of 16, 24 or 32 characters is accepted"() {
        expect:
        RememberMeKey.asciiKey('1234567890123456').length == 16
        RememberMeKey.asciiKey('123456789012345678901234').length == 24
        RememberMeKey.asciiKey('local-dev-only-key-not-for-prod!').length == 32
    }

    void "a key of the wrong length is refused"() {
        when:
        RememberMeKey.asciiKey('too-short')

        then:
        thrown(InvalidKeyException)
    }

    void "a stored key survives a Base64 round trip"() {
        given:
        byte[] key = 'local-dev-only-key-not-for-prod!'.getBytes(StandardCharsets.US_ASCII)

        expect:
        RememberMeKey.decodeStoredKey(RememberMeKey.encodeStoredKey(key)) == key
        RememberMeKey.decodeStoredKey(Base64.encoder.encodeToString(key)) == key
    }

    void "a stored value that is not a cipher key is refused"() {
        when:
        RememberMeKey.decodeStoredKey('not-a-key')

        then:
        thrown(InvalidKeyException)
    }
}
