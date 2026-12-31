package flexygames

import spock.lang.Specification

class UserLogViewSpec extends Specification {

    void "an old note stored with HTML entities is shown as Unicode"() {
        expect:
        UserLogView.plain('bless&eacute;') == 'blessé'
        UserLogView.html('bless&eacute;') == 'blessé'
        UserLogView.plain('blessé') == 'blessé'
        UserLogView.html('blessé') == 'blessé'
    }

    void "one decode pass reads every named entity of the stored note"() {
        expect:
        UserLogView.plain('bless&amp;&eacute;') == 'bless&é'
        UserLogView.html('bless&amp;&eacute;') == 'bless&amp;é'
        UserLogView.plain('cheville repos &amp; kine') == 'cheville repos & kine'
        UserLogView.html('cheville repos &amp; kine') == 'cheville repos &amp; kine'
    }

    void "the automatic forfeit note keeps its link"() {
        given:
        String stored = 'Status has been automatically set to declined because the player has been approved on <a href="https://www.flexygames.net/sessions/show/815424">another session</a> at the same time'

        expect:
        UserLogView.html(stored).contains('<a href="https://www.flexygames.net/sessions/show/815424">another session</a>')
        UserLogView.plain(stored) == 'Status has been automatically set to declined because the player has been approved on another session at the same time'
    }

    void "a typed web address becomes a link"() {
        expect:
        UserLogView.html('reunissons nous sur http://www.flexygames.net/sessions/show/84905') ==
                'reunissons nous sur <a href="http://www.flexygames.net/sessions/show/84905">http://www.flexygames.net/sessions/show/84905</a>'
    }

    void "a script or a javascript link never reaches the page"() {
        expect:
        !UserLogView.html(stored).contains(forbidden)

        where:
        stored                                         | forbidden
        '<script>alert(1)</script>hello'               | '<script'
        '<a href="javascript:alert(1)">x</a>'          | 'javascript:'
        'hello <img src=x onerror=alert(1)>'           | 'onerror'
    }
}
