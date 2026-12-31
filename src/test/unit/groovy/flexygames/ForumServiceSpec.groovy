package flexygames

import grails.testing.services.ServiceUnitTest
import spock.lang.Specification

class ForumServiceSpec extends Specification implements ServiceUnitTest<ForumService> {

    void "a plain text keeps its line breaks"() {
        expect:
        ForumService.cleanText('Line one\r\nLine & two', false).replaceAll(/\s+/, ' ') == 'Line one <br> Line &amp; two'
    }

    void "a text from the editor keeps its formatting and gets no extra line breaks"() {
        given:
        String fromEditor = '<p>See <strong>you</strong> <em>soon</em></p>\n<ul><li>balls</li><li>jerseys</li></ul><blockquote><p>Quote</p></blockquote>'

        when:
        String stored = ForumService.cleanText(fromEditor, true)

        then:
        stored.contains('<strong>you</strong>')
        stored.contains('<em>soon</em>')
        stored.contains('<li>balls</li>')
        stored.contains('<blockquote>')
        !stored.contains('<br>')
    }

    void "a script never reaches the stored text, whatever the format"() {
        expect:
        !ForumService.cleanText('<script>alert(1)</script><p onclick="x()">Hello</p>', html).contains(forbidden)

        where:
        html  | forbidden
        false | '<script'
        true  | '<script'
        true  | 'onclick'
    }

    void "an image is removed, from the editor or typed as HTML"() {
        expect:
        ForumService.cleanText(typed, true).replaceAll(/\s+/, '') == '<p>Goal!</p>'

        where:
        typed << ['<p>Goal!</p><figure class="image"><img src="https://media.example.org/goal.gif" alt="goal"></figure>',
                  '<p>Goal!<img src="javascript:alert(1)"></p>']
    }

    void "a web address in the text becomes a link"() {
        expect:
        ForumService.linkify(text) == expected

        where:
        text                                        | expected
        'https://flexygames.net is up'              | '<a href="https://flexygames.net">https://flexygames.net</a> is up'
        'See http://a.org/x?y=1.'                   | 'See <a href="http://a.org/x?y=1">http://a.org/x?y=1</a>.'
        '<p>Map: https://osm.org/go</p>'            | '<p>Map: <a href="https://osm.org/go">https://osm.org/go</a></p>'
        'No address here'                           | 'No address here'
    }

    void "the names after an @ are read from the text, not from an address or a link"() {
        expect:
        ForumService.getMentionedNames(text) == names

        where:
        text                                                  | names
        '@user1, @Zoé-2 and (@max_)!'                         | ['user1', 'Zoé-2', 'max_']
        '<p><span>@user1</span></p><p>@user1</p>'             | ['user1']
        'me@user1.org or https://example.org/@user1 or @'     | []
        '<a href="https://example.org">@user1</a>'            | []
    }

    void "a link written in the editor is kept as it is"() {
        given:
        String text = '<p><a href="https://osm.org/go">the map</a> and <a href="https://a.org">https://a.org</a></p>'

        expect:
        ForumService.linkify(text) == text
    }
}
