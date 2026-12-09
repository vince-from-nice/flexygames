package flexygames

import grails.gorm.transactions.Transactional

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.safety.Safelist
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.validation.Errors

import java.util.regex.Matcher
import java.util.regex.Pattern

@Transactional
class ForumService {

	def grailsApplication
	
	MessageSource messageSource
	
	def mailerService

	// A web address in a comment, without the punctuation that usually ends the sentence after it
	static final Pattern URL_PATTERN = ~/https?:\/\/[A-Za-z0-9\-._~:\/?#\[\]@!$&'()*+,;=%]*[A-Za-z0-9\-_~\/#=&%]/

    def SessionComment postSessionComment(User user, Session session, String text, boolean html = false) throws Exception  {
		def comment = new SessionComment(user: user, session: session, date: new Date(), text: text)
		if (!text) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(comment.text, html)
		if (comment.save()) {
			user.commentCounter = (user.commentCounter ?: 0) + 1
			// notify by email users who are watching that session
			def watches = SessionWatcher.findAllBySession(session)
			def emails = watches*.user.email
			if (emails.size() > 0) {
				// TODO get Locale from user profile
				def locale = new Locale("fr")
				def title = messageSource.getMessage('mails.newComment.title', [user.username].toArray(), locale)
				def body = messageSource.getMessage('mails.newComment.body', [
					user.username,
					'' + grailsApplication.config.grails.serverURL + '/sessions/show/' + session.id,
					session].toArray(), locale)
				body = body.replace("BODY_STRING", comment.text)
				mailerService.mail(emails, title, body)
			}
		} else {
			throw new Exception(errorText(comment.errors))
		}
		return comment
    }
	
	SessionComment editSessionComment(User user, SessionComment comment, String newText, boolean html = false) throws Exception {
		if (!comment.isEditableBy(user)) throw new Exception(text('fx.error.notCommentAuthor'))
		if (!newText) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(newText, html)
		comment.lastEdit = new Date()
		if (!comment.save()) {
			throw new Exception(errorText(comment.errors))
		}
		return comment
	}

	void deleteSessionComment(User user, SessionComment comment) throws Exception {
		if (!comment.isEditableBy(user)) throw new Exception(text('fx.error.notCommentAuthor'))
		comment.session.removeFromComments(comment)
		comment.delete()
		user.commentCounter = Math.max((user.commentCounter ?: 0) - 1, 0)
	}

	/**
	 * Removes any HTML that could break the page. A plain text keeps its line breaks; a text from the editor is
	 * already made of paragraphs. Images stay when their address is on the web or when they were uploaded to the site.
	 */
	static String cleanText(String typed, boolean html) {
		String normalized = typed.replace('\r\n', '\n')
		String body = html ? normalized : normalized.replace('\n', '<br>\n')
		// The base address only lets the images uploaded to the site keep their relative address
		String cleaned = Jsoup.clean(body, 'https://flexygames.invalid', Safelist.basicWithImages().preserveRelativeLinks(true))
		if (!cleaned.contains('<img')) return cleaned
		Document document = Jsoup.parseBodyFragment(cleaned)
		document.outputSettings().prettyPrint(false)
		document.select('img').each { Element image ->
			String source = image.attr('src')
			boolean fromWeb = source.startsWith('http://') || source.startsWith('https://')
			if (!fromWeb && !CommentImageService.isStoredImageUrl(source)) image.remove()
		}
		document.body().html()
	}

	def watchSessionComments(User user, Session session, Boolean wantToWatch) throws Exception {
		def alreadyWatched = user.isWatchingSession(session)
		if (wantToWatch) {
				if (alreadyWatched) {
					throw new Exception(text('fx.error.alreadyWatching'))
				} else {
					SessionWatcher watch = new SessionWatcher(user: user, session: session)
					if (!watch.save()) {
						throw new Exception(errorText(watch.errors))
					}
				}
		} else {
			if (alreadyWatched) {
				SessionWatcher watch = SessionWatcher.findByUserAndSession(user, session)
				watch.delete()
			} else {
				throw new Exception(text('fx.error.notWatching'))
			}
		}
	}

	def BlogComment postBlogComment(User user, BlogEntry blogEntry, String text) throws Exception {
		def comment = new BlogComment(user: user, blogEntry: blogEntry, date: new Date(), text: text)
		if (!text) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(comment.text, false)
		if (!comment.save()) {
			throw new Exception(errorText(comment.errors))
		}
		user.commentCounter = (user.commentCounter ?: 0) + 1
		return comment
	}

	private String errorText(Errors errors) {
		errors.allErrors.collect { messageSource.getMessage(it, LocaleContextHolder.locale) }.join(', ')
	}

	def enhanceText(SessionComment comment) {
		comment.enhancedText = linkify(comment.text)
	}

	/**
	 * Turns each web address written as text into a link. Text already inside a link is left alone.
	 */
	static String linkify(String html) {
		Document document = Jsoup.parseBodyFragment(html)
		document.outputSettings().prettyPrint(false)
		List<TextNode> texts = document.body().select('*').collectMany { Element element ->
			element.closest('a') ? [] : element.textNodes()
		}
		texts.each { TextNode textNode ->
			String text = textNode.getWholeText()
			Matcher matcher = URL_PATTERN.matcher(text)
			List<Node> pieces = []
			int last = 0
			while (matcher.find()) {
				if (matcher.start() > last) pieces << new TextNode(text.substring(last, matcher.start()))
				pieces << new Element('a').attr('href', matcher.group()).text(matcher.group())
				last = matcher.end()
			}
			if (!pieces) return
			if (last < text.length()) pieces << new TextNode(text.substring(last))
			pieces.each { textNode.before(it) }
			textNode.remove()
		}
		document.body().html()
	}

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
