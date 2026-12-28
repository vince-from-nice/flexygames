package flexygames

import grails.databinding.converters.ValueConverter
import org.springframework.core.Ordered

/**
 * Binds a decimal written with either a comma or a point, independently of the request locale.
 *
 * Grails Fields renders Float, Double and BigDecimal properties as
 * {@code <input type="number decimal">}. That type is invalid HTML, so browsers treat the
 * field as text and will submit either separator. Binding then goes through
 * {@code LocaleAwareNumberConverter}, which accepts only the decimal separator of the
 * request locale:
 * <ul>
 *   <li>in French, {@code 48.7712} is a type mismatch (HTTP 500 on playground save),
 *       including the point value that the form itself displays while
 *       {@code grails.plugin.fields.localizeNumbers} is false;</li>
 *   <li>in English, {@code 48,2222} is read as a grouped integer and stored as {@code 482222}.</li>
 * </ul>
 * Coordinates copied from a map are always written with a point, and a French admin will
 * often type a comma, so both separators have to be accepted.
 *
 * This is the long-standing Grails Fields / databinding bug
 * https://github.com/apache/grails-core/issues/14212
 * (and the related https://github.com/apache/grails-core/issues/14220).
 * The upstream fix https://github.com/apache/grails-core/pull/17487 targets Grails 9:
 * it renders a real {@code type="number"} and parses the HTML plain form (point) first,
 * then falls back to the locale. Until the app is on that version, this converter
 * replaces the default Float/Double/BigDecimal converters and treats a single comma or
 * point as the decimal separator. It is registered at highest precedence so it is chosen
 * before {@code LocaleAwareNumberConverter}.
 */
class GenericDecimalConverter implements ValueConverter, Ordered {

    Class<?> targetType

    @Override
    int getOrder() {
        HIGHEST_PRECEDENCE
    }

    @Override
    boolean canConvert(Object value) {
        value instanceof String
    }

    @Override
    Object convert(Object value) {
        String raw = value.toString().trim()
        if (raw.contains(',') && raw.contains('.')) {
            throw new NumberFormatException("Unable to parse number [${value}]")
        }
        String normalized = raw.replace(',', '.')
        try {
            BigDecimal number = new BigDecimal(normalized)
            if (targetType == Float || targetType == float) {
                return number.floatValue()
            }
            if (targetType == Double || targetType == double) {
                return number.doubleValue()
            }
            if (targetType == BigDecimal) {
                return number
            }
            return number.asType(targetType)
        } catch (NumberFormatException ignored) {
            throw new NumberFormatException("Unable to parse number [${value}]")
        }
    }
}
