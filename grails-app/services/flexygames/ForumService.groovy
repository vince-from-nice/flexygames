package flexygames

import grails.gorm.transactions.Transactional

import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.jsoup.safety.Safelist
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.validation.Errors

@Transactional
class ForumService {

	def grailsApplication
	
	MessageSource messageSource
	
	def mailerService

	def static URL_START_TOKENS = ['http:', 'https:']

	// Don't success to add to char list a range of chars even with ['a'..'z'].collect() ! :(
	def char[] URL_VALID_CHARS = ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z',
						   'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z',
						   '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
						   '-', '.', '_', '~', ':', '/', '?', '#', '[', ']', '@', '!', '$', '&', '\'', '(', ')', '*', '+', ',', ';', '=', '%']

    def SessionComment postSessionComment(User user, Session session, String text) throws Exception  {
		def comment = new SessionComment(user: user, session: session, date: new Date(), text: text)
		if (!text) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(comment.text)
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
	
	SessionComment editSessionComment(User user, SessionComment comment, String newText) throws Exception {
		if (!comment.isEditableBy(user)) throw new Exception(text('fx.error.notCommentAuthor'))
		if (!newText) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(newText)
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
	 * Turns the stored HTML of a comment back into the text its author typed, for the edit form.
	 */
	static String editableText(String storedText) {
		Parser.unescapeEntities(storedText.replaceAll(/(?i)\s*<br\s*\/?>\s*/, '\n'), false)
	}

	/**
	 * Keeps the line breaks of a typed text and removes any HTML that could break the page.
	 */
	private static String cleanText(String typed) {
		String normalized = typed.replace('\r\n', '\n')
		Jsoup.clean(normalized.replace('\n', '<br>\n'), Safelist.basicWithImages())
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
		comment.text = cleanText(comment.text)
		if (!comment.save()) {
			throw new Exception(errorText(comment.errors))
		}
		user.commentCounter = (user.commentCounter ?: 0) + 1
		return comment
	}

	private String errorText(Errors errors) {
		errors.allErrors.collect { messageSource.getMessage(it, LocaleContextHolder.locale) }.join(', ')
	}

	/**
	 * Enhance text of session comments by replacing parts which look like an URL by a real HTML tag (ie. <a href="">...</a>).
	 */
	def enhanceText(SessionComment comment) {
		String text = new String(comment.text)
		for (String token in URL_START_TOKENS) {
			def i = 0, j = 0;
			while (text.indexOf(token, j) > 0) {
				def chars = text.getChars()
				i = text.indexOf(token, j)
				for (j = i; j < text.length(); j++) {
					if (!URL_VALID_CHARS.contains(chars[j])) {
						break;
					}
				}
				String url = text.substring(i, j)
				String link = '<a href="' + url + '">' + url + '</a>'
				//text.replace(url, link) // doesn't work
				text = text.substring(0, i) + link + text.substring(j)
				j = i + link.length()
			}
		}
		comment.enhancedText = text
	}

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
