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
	
	def notificationService

	// A web address in a comment, without the punctuation that usually ends the sentence after it
	static final Pattern URL_PATTERN = ~/https?:\/\/[A-Za-z0-9\-._~:\/?#\[\]@!$&'()*+,;=%]*[A-Za-z0-9\-_~\/#=&%]/

	// @ and a username, not in the middle of a word such as an email address. The letters are those of User.USERNAME_VALID_CHARS
	static final Pattern MENTION_PATTERN = ~/(?<![\p{L}\p{N}_.\-@\/])@([A-Za-zéÉèÈôÔçÇ0-9_\-]{2,})/

	static final int MAX_MENTIONS_PER_COMMENT = 20

	static final int MAX_REACTIONS_PER_PLAYER = 10

    def SessionComment postSessionComment(User user, Session session, String text, boolean html = false) throws Exception  {
		def comment = new SessionComment(user: user, session: session, date: new Date(), text: text)
		if (!text) throw new Exception(text('fx.error.emptyMessage'))
		comment.text = cleanText(comment.text, html)
		if (comment.save()) {
			user.commentCounter = (user.commentCounter ?: 0) + 1
			def mentioned = notifyMentioned(comment)
			// Notify the other players watching that session, by mail and by push
			def watchers = SessionWatcher.findAllBySession(session)*.user.findAll { it && it.id != user.id && !(it.id in mentioned*.id) }
			if (watchers) {
				notificationService.notify(
						users: watchers,
						url: '/session/show/' + session.id,
						title: 'notification.comment.title',
						titleArgs: [user: user.username],
						body: 'notification.comment.body',
						bodyArgs: [user: user.username, sessionName: session.toString()],
						bodyForMail: 'notification.comment.mailBody',
						bodyForMailArgs: [user: user.username, sessionName: session.toString(), comment: comment.text])
			}
		} else {
			throw new Exception(errorText(comment.errors))
		}
		return comment
    }
	
	SessionComment editSessionComment(User user, SessionComment comment, String newText, boolean html = false) throws Exception {
		if (!comment.isEditableBy(user)) throw new Exception(text('fx.error.notCommentAuthor'))
		if (!newText) throw new Exception(text('fx.error.emptyMessage'))
		def alreadyTold = playersNamed(mentionedNames(comment.text)).values()
		comment.text = cleanText(newText, html)
		comment.lastEdit = new Date()
		if (!comment.save()) {
			throw new Exception(errorText(comment.errors))
		}
		notifyMentioned(comment, alreadyTold)
		return comment
	}

	void deleteSessionComment(User user, SessionComment comment) throws Exception {
		if (!comment.isEditableBy(user)) throw new Exception(text('fx.error.notCommentAuthor'))
		comment.session.removeFromComments(comment)
		comment.delete()
		user.commentCounter = Math.max((user.commentCounter ?: 0) - 1, 0)
	}

	/**
	 * Adds the player's reaction to a comment, or removes it when he already put that emoji.
	 * @return true when the reaction is now there
	 */
	boolean toggleReaction(User user, SessionComment comment, String emoji) throws Exception {
		def existing = SessionCommentReaction.findByCommentAndUserAndEmoji(comment, user, emoji)
		if (existing) {
			comment.removeFromReactions(existing)
			existing.delete(flush: true)
			return false
		}
		if (SessionCommentReaction.countByCommentAndUser(comment, user) >= MAX_REACTIONS_PER_PLAYER) {
			throw new Exception(text('fx.error.tooManyReactions', MAX_REACTIONS_PER_PLAYER))
		}
		def reaction = new SessionCommentReaction(comment: comment, user: user, emoji: emoji)
		if (!reaction.validate()) throw new Exception(text('fx.error.notAnEmoji'))
		comment.addToReactions(reaction)
		reaction.save(flush: true)
		return true
	}

	/**
	 * Removes any HTML that could break the page. A plain text keeps its line breaks; a text from the editor is
	 * already made of paragraphs. Comments hold text only, so images are removed.
	 */
	static String cleanText(String typed, boolean html) {
		String normalized = typed.replace('\r\n', '\n')
		Jsoup.clean(html ? normalized : normalized.replace('\n', '<br>\n'), Safelist.basic())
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

	/** Prepares the comment for display: addresses and mentions become links, and a mention of the reader stands out. */
	def enhanceText(SessionComment comment, User reader = null) {
		String html = linkify(comment.text)
		Map<String, User> players = playersNamed(mentionedNames(html))
		comment.enhancedText = players ? replaceInText(html, MENTION_PATTERN) { Matcher mention ->
			User player = players[mention.group(1)]
			if (!player) return null
			Element link = new Element('a').attr('href', '/player/show/' + player.id).addClass('mention').text(mention.group())
			player.id == reader?.id ? link.addClass('mention--me') : link
		} : html
	}

	/**
	 * Turns each web address written as text into a link. Text already inside a link is left alone.
	 */
	static String linkify(String html) {
		replaceInText(html, URL_PATTERN) { Matcher address -> new Element('a').attr('href', address.group()).text(address.group()) }
	}

	/** The names written after an @, once each. The text of a link and a web address hold no mention. */
	static List<String> mentionedNames(String html) {
		List<String> names = []
		replaceInText(linkify(html), MENTION_PATTERN) { Matcher mention ->
			names << mention.group(1)
			null
		}
		names.unique()
	}

	/** The registered players behind these names, by name as typed. Upper and lower case are the same unless two players differ by it. */
	private static Map<String, User> playersNamed(List<String> names) {
		if (!names) return [:]
		List<User> found = User.executeQuery('select u from User u where lower(u.username) in (:names) and (u.guest is null or u.guest = false)',
				[names: names*.toLowerCase().unique()])
		names.collectEntries { String name ->
			[(name): found.find { it.username == name } ?: found.find { it.username.equalsIgnoreCase(name) }]
		}.findAll { it.value }
	}

	/** Tells the players named in a comment, except its author and those already told, by push or else by mail. */
	private Set<User> notifyMentioned(SessionComment comment, Collection<User> alreadyTold = []) {
		Collection<User> mentioned = playersNamed(mentionedNames(comment.text)).values().toList().unique { it.id }
				.findAll { it.id != comment.user.id && !(it.id in alreadyTold*.id) }.take(MAX_MENTIONS_PER_COMMENT)
		if (mentioned) {
			Map names = [user: comment.user.username, sessionName: comment.session.toString()]
			notificationService.notify(
					users: mentioned,
					url: '/session/show/' + comment.session.id + '#comment' + comment.id,
					title: 'notification.mention.title',
					titleArgs: names,
					body: 'notification.mention.body',
					bodyArgs: names,
					bodyForMail: 'notification.mention.mailBody',
					bodyForMailArgs: names + [comment: comment.text],
					mailOnlyWithoutPush: true)
		}
		mentioned as Set
	}

	/** Replaces each match in the text of the HTML, outside links, by the node of the closure. Null leaves the match as it is. */
	private static String replaceInText(String html, Pattern pattern, Closure<Node> replacement) {
		Document document = Jsoup.parseBodyFragment(html)
		document.outputSettings().prettyPrint(false)
		List<TextNode> texts = document.body().select('*').collectMany { Element element ->
			element.closest('a') ? [] : element.textNodes()
		}
		texts.each { TextNode textNode ->
			String text = textNode.getWholeText()
			Matcher matcher = pattern.matcher(text)
			List<Node> pieces = []
			int last = 0
			while (matcher.find()) {
				Node node = replacement(matcher)
				if (!node) continue
				if (matcher.start() > last) pieces << new TextNode(text.substring(last, matcher.start()))
				pieces << node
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
