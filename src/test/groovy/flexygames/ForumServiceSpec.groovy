package flexygames

import grails.testing.services.ServiceUnitTest
import spock.lang.Specification

class ForumServiceSpec extends Specification implements ServiceUnitTest<ForumService> {

    void "the edit form shows the text the author typed"() {
        expect:
        ForumService.editableText(ForumService.cleanText(typed)) == expected

        where:
        typed                               | expected
        'Line one\r\nLine & two'            | 'Line one\nLine & two'
        'Line one\nLine two'                | 'Line one\nLine two'
        'One\r\n\r\nThree'                  | 'One\n\nThree'
        'Say <b>hi</b> & <i>bye</i>'        | 'Say <b>hi</b> & <i>bye</i>'
    }

    void "a typed script never reaches the stored text"() {
        expect:
        !ForumService.cleanText('<script>alert(1)</script>Hello').contains('<script')
    }
}
