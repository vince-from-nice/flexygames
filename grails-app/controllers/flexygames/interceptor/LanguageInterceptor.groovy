package flexygames.interceptor

import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.web.servlet.LocaleResolver

import flexygames.User

/**
 * Applies the language chosen by the visitor. A logged-in player is read from User.language.
 * Until that choice exists, and for anonymous visitors, the session holds the choice.
 * With neither, the browser language stays in place.
 */
class LanguageInterceptor {

    int order = 10

    LocaleResolver localeResolver

    LanguageInterceptor() {
        matchAll()
                .excludes(uri: '/static/**')
                .excludes(uri: '/favicon.ico')
                .excludes(uri: '/robots.txt')
    }

    boolean before() {
        String chosen = null
        User user = request.currentUser
        if (user?.language in User.SUPPORTED_LANGUAGES) {
            chosen = user.language
        } else if ((session?.language as String) in User.SUPPORTED_LANGUAGES) {
            chosen = session.language
        }
        if (chosen) {
            Locale locale = new Locale(chosen)
            localeResolver?.setLocale(request, response, locale)
            LocaleContextHolder.locale = locale
        }
        true
    }

    boolean after() {
        true
    }

    void afterView() {
        // no-op
    }
}
