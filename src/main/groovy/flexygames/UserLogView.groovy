package flexygames

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.safety.Safelist

/**
 * A participation note as stored in the database, prepared for the session page.
 * Old notes keep HTML entities ({@code bless&eacute;}) and the automatic forfeit notes keep a link.
 * The page shows Unicode text, keeps http(s) links, and turns a typed address into a link.
 */
class UserLogView {

	private static final Safelist LINKS = new Safelist()
			.addTags('a')
			.addAttributes('a', 'href')
			.addProtocols('a', 'href', 'http', 'https')

	private static final Document.OutputSettings HTML = new Document.OutputSettings().prettyPrint(false)

	/** The note as plain text: entities decoded, tags removed. */
	static String plain(String stored) {
		stored ? Jsoup.parse(stored).text() : ''
	}

	/** The note as safe HTML: entities decoded, http(s) links kept or created, everything else escaped. */
	static String html(String stored) {
		if (!stored) return ''
		ForumService.linkify(Jsoup.clean(stored, '', LINKS, HTML))
	}
}
