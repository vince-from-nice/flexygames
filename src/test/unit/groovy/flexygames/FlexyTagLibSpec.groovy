package flexygames

import grails.testing.web.taglib.TagLibUnitTest
import org.springframework.context.i18n.LocaleContextHolder
import spock.lang.Specification

class FlexyTagLibSpec extends Specification implements TagLibUnitTest<FlexyTagLib> {

    void "a team with its own logo shows the logo"() {
        when:
        String html = applyTemplate('<flexy:teamLogo team="${team}" />', [team: new Team(name: 'ASAS UrbanFoot Team', logoName: 'team-3.png')])

        then:
        html.startsWith('<img class="team-logo"')
        html.contains('img/team/team-3.png"')
        html.contains('alt="ASAS UrbanFoot Team"')
    }

    void "a team named #name without logo shows the initials #initials"() {
        when:
        String html = applyTemplate('<flexy:teamLogo team="${team}" />', [team: new Team(name: name, logoName: logoName)])

        then:
        html.contains('class="team-monogram team-logo"')
        html.contains(">${initials}</span>")
        !html.contains('<img')

        where:
        name                     | logoName      || initials
        'ASAS UrbanFoot Team'    | 'no-logo.png' || 'AU'
        'ASAS Volleyball Guests' | null          || 'AV'
        'Paris'                  | 'no-logo.png' || 'P'
    }

    void "the large size uses the large class"() {
        expect:
        applyTemplate('<flexy:teamLogo team="${team}" size="large" />', [team: new Team(name: 'Paris', logoName: null)])
                .contains('class="team-monogram team-logo-large"')
    }

    void "a French number groups the thousands with a space"() {
        given:
        LocaleContextHolder.locale = Locale.FRENCH

        expect:
        applyTemplate('<flexy:number value="${value}" />', [value: 1240]).replace('\u00a0', ' ').replace('\u202f', ' ') == '1 240'
        applyTemplate('<flexy:number value="${value}" />', [value: 532403]).replace('\u00a0', ' ').replace('\u202f', ' ') == '532 403'

        cleanup:
        LocaleContextHolder.resetLocaleContext()
    }

    void "a participation note is decoded for the title and keeps its link in the HTML"() {
        expect:
        applyTemplate('<flexy:userLogPlain text="${text}" />', [text: 'bless&eacute;']) == 'blessé'
        applyTemplate('<flexy:userLogHtml text="${text}" />', [text: 'see <a href="https://flexygames.net/session/show/1">the session</a>'])
                .contains('<a href="https://flexygames.net/session/show/1">the session</a>')
    }

    void "an English number groups the thousands with a comma"() {
        given:
        LocaleContextHolder.locale = Locale.ENGLISH

        expect:
        applyTemplate('<flexy:number value="${value}" />', [value: 1240]) == '1,240'

        cleanup:
        LocaleContextHolder.resetLocaleContext()
    }
}
