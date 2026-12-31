package flexygames

import spock.lang.Specification
import spock.lang.Unroll

class GenericDecimalConverterSpec extends Specification {

    @Unroll
    void "a Float written as #text binds to #expected regardless of separator"() {
        given:
        def converter = new GenericDecimalConverter(targetType: Float)

        expect:
        converter.canConvert(text)
        converter.convert(text) == expected

        where:
        text        || expected
        '48.7712'   || 48.7712f
        '48,7712'   || 48.7712f
        ' 2,487 '   || 2.487f
        '-2.487'    || -2.487f
        '-2,487'    || -2.487f
        '0'         || 0f
    }

    void "a BigDecimal written with a comma keeps its scale"() {
        given:
        def converter = new GenericDecimalConverter(targetType: BigDecimal)

        expect:
        converter.convert('12,50') == new BigDecimal('12.50')
        converter.convert('12.50') == new BigDecimal('12.50')
    }

    @Unroll
    void "an invalid decimal #text is rejected"() {
        given:
        def converter = new GenericDecimalConverter(targetType: Float)

        when:
        converter.convert(text)

        then:
        thrown(NumberFormatException)

        where:
        text << ['abc', '48.77,12', '48,77.12', '']
    }
}
