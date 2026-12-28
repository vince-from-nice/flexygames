package flexygames

import flexygames.Participation.Status

/**
 * Shared view helpers: dates, team logos, and the responsive blocks (gauge, status chips, Disponible / Forfait).
 */
class FlexyTagLib {
	
	static namespace = "flexy"
	
	static returnObjectForTags = ['humanDate', 'humanTimeDiff', 'number', 'userLogPlain', 'userLogHtml']
	
	/**
	* Print a date in a human way.
	*
	* @attr date REQUIRED a date
	* @attr includeSeconds print seconds as well
	*/
	def humanDate = { attrs, body ->
		def date = 0
		if(attrs.date) date = attrs.date
		
		def includeSeconds = false
		if(includeSeconds) includeSeconds = attrs.includeSeconds
		
		return formatDate(date, includeSeconds)
	}

	private static final String NO_LOGO = 'no-logo.png'

	/**
	 * A displayed number, with the thousands grouped for the current language: 1 240 in French, 1,240 in English.
	 *
	 * @attr value REQUIRED the number
	 * @attr decimals maximum fraction digits; whole numbers stay without a decimal part
	 */
	def number = { attrs ->
		def value = attrs.value
		if (value == null) value = 0
		Locale locale = org.springframework.context.i18n.LocaleContextHolder.locale ?: Locale.FRENCH
		int decimals = attrs.decimals != null ? attrs.decimals as int : 0
		if (decimals > 0) {
			def fmt = java.text.NumberFormat.getNumberInstance(locale)
			fmt.maximumFractionDigits = decimals
			boolean whole = (value as double) == Math.floor(value as double)
			fmt.minimumFractionDigits = whole ? 0 : decimals
			return fmt.format(value as double)
		}
		return java.text.NumberFormat.getIntegerInstance(locale).format((value as Number).longValue())
	}

	/**
	 * Logo of a team, or a badge with the initials of its name when the team has no logo.
	 *
	 * @attr team REQUIRED the team
	 * @attr size 'large' for the session page, the list size otherwise
	 */
	def teamLogo = { attrs ->
		Team team = attrs.team
		String sizeClass = attrs.size == 'large' ? 'team-logo-large' : 'team-logo'
		String name = team?.name ?: ''
		if (team?.logoName && team.logoName != NO_LOGO) {
			out << "<img class=\"${sizeClass}\" src=\"${g.resource(dir: 'img/team', file: team.logoName)}\" alt=\"${name.encodeAsHTML()}\" />"
		} else {
			String initials = name.split(/\s+/).findAll().take(2).collect { it[0].toUpperCase() }.join()
			int hue = Math.floorMod(name.hashCode(), 360)
			out << "<span class=\"team-monogram ${sizeClass}\" style=\"--hue: ${hue}\" title=\"${name.encodeAsHTML()}\">${initials.encodeAsHTML()}</span>"
		}
	}

	/**
	 * Rough relative time for {@code humanDate}: "il y a 3 jours", "dans 2 heures".
	 * The delay falls into a bucket (seconds, minutes, about an hour, hours, about a day, days,
	 * about a month, months, about a year, then a number of years). Past or future only swaps the prefix and the suffix.
	 */
	public String formatDate(Long date, Boolean includeSeconds) {

		def now = System.currentTimeMillis()
		
		def distance_in_mins = (int)Math.round(Math.abs(date - now)/60000.0)
		def distance_in_seconds = (int)Math.round(Math.abs(date/1000 - now/1000))
		
		String prefix = message(code:'date.past.prefix')
		if (now < date) {
			prefix = message(code:'date.futur.prefix')
		}
		
		String value = message(code:'date.unknown')
		switch (distance_in_mins) {
			case 0..1:
				if(distance_in_mins == 0) {
					value =  message(code:'date.lessThan1Minute')
				} else {
					if (includeSeconds == false) {
						value =  "${distance_in_mins} " + message(code:'minute'); break;
					}
				}
				switch (distance_in_seconds) {
					case 0..4: value =  message(code:'date.lessThanXSeconds', args: [5]); break
					case 5..9: value =  message(code:'date.lessThanXSeconds', args: [10]); break
					case 10..19: value =  message(code:'date.lessThanXSeconds', args: [20]); break
					case 20..29: value =  message(code:'date.lessThanXSeconds', args: [30]); break
					case 30..39: value =  message(code:'date.lessThanXSeconds', args: [40]); break
					case 40..49: value =  message(code:'date.lessThanXSeconds', args: [50]); break
					case 50..59: value =  message(code:'date.lessThan1Minute'); break
					default: value =  "1 " + message(code:'minute')
				}
				break
			case 2..44: value =  "${distance_in_mins} " + message(code:'minutes'); break
			case 45..89: value =  message(code:'date.aroundA') + message(code:'hour')
			case 90..1439: value =  "environ ${Math.round(distance_in_mins / 60.0)} " + message(code:'hours'); break
			case 1440..2879: value =  message(code:'date.aroundA') + message(code:'day'); break
			case 2880..43199: value =  "${Math.round(distance_in_mins / 1440)} " + message(code:'days'); break
			case 43200..86399: value =  message(code:'date.aroundA') + message(code:'month'); break
			case 86400..525599: value =  "${Math.round(distance_in_mins / 43200)} " + message(code:'months'); break
			case 525600..1051199: value =  message(code:'date.aroundA') + message(code:'year'); break
			default: value =  "plus de ${Math.round(distance_in_mins / 525600)} " + message(code:'years')
		}
		
		String suffix = message(code:'date.past.suffix')
		if (now < date) {
			suffix = message(code:'date.futur.suffix')
		}
		
		return prefix + ' ' + value + ' ' + suffix
	}

	/** Statuses that take one of the session's places. */
	static final List<String> ACCEPTED_CODES = [Status.APPROVED.code, Status.APPROVED_EXTRA.code,
			Status.DONE_GOOD.code, Status.DONE_LATE.code, Status.DONE_BAD.code]

	/**
	 * Short "time ago", for the small message bubbles: "il y a 10 min", "il y a 2 h", "il y a 3 j",
	 * then the day ("le 14/12"), and the year as well once the date is more than a year old ("le 14/12/2024").
	 *
	 * @attr date REQUIRED the date
	 */
	def shortAgo = { attrs ->
		Date date = attrs.date
		if (!date) return
		long minutes = Math.max(0L, (System.currentTimeMillis() - date.time).intdiv(60000L) as long)
		String text
		if (minutes < 1) text = message(code: 'fx.ago.now')
		else if (minutes < 60) text = message(code: 'fx.ago.minutes', args: [minutes.toString()])
		else if (minutes < 60 * 24) text = message(code: 'fx.ago.hours', args: [minutes.intdiv(60).toString()])
		else if (minutes < 60 * 24 * 7) text = message(code: 'fx.ago.days', args: [minutes.intdiv(60 * 24).toString()])
		else {
			Calendar yearAgo = Calendar.instance
			yearAgo.add(Calendar.YEAR, -1)
			String pattern = date.before(yearAgo.time) ? 'dd/MM/yyyy' : 'dd/MM'
			text = message(code: 'fx.ago.date', args: [date.format(pattern)])
		}
		out << "<time datetime=\"${date.format("yyyy-MM-dd'T'HH:mm")}\" title=\"${date.format('dd/MM/yyyy HH:mm')}\">${text.encodeAsHTML()}</time>"
	}

	/** Line icons (shapes from the Lucide set, ISC licence), drawn in the colour of the text around them. */
	static final Map<String, String> ICONS = [
		clock   : '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
		calendar: '<rect x="3" y="4.5" width="18" height="16.5" rx="2"/><path d="M16 2.5v4M8 2.5v4M3 10h18"/>',
		users   : '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
		check   : '<circle cx="12" cy="12" r="9"/><path d="m8.5 12 2.5 2.5 4.5-5"/>',
		alert   : '<circle cx="12" cy="12" r="9"/><path d="M12 7.5v5M12 16.5h.01"/>',
		cross   : '<circle cx="12" cy="12" r="9"/><path d="m15 9-6 6M9 9l6 6"/>',
		wait    : '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
		empty   : '<circle cx="12" cy="12" r="9"/>',
		arrow   : '<path d="M5 12h14M13 6l6 6-6 6"/>',
	]

	static String iconSvg(String name, int size = 16) {
		"<svg class=\"fx-icon\" width=\"${size}\" height=\"${size}\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\">${ICONS[name] ?: ''}</svg>"
	}

	/** Icon of a participation status: done or accepted, refused or absent, still pending; none for "Non rejoint". */
	static String statusIcon(String code) {
		switch (code) {
			case [Status.APPROVED.code, Status.APPROVED_EXTRA.code, Status.DONE_GOOD.code]: return iconSvg('check', 15)
			case [Status.DECLINED.code, Status.REMOVED.code, Status.DONE_BAD.code, Status.UNDONE.code]: return iconSvg('cross', 15)
			case null: return iconSvg('empty', 15)
			default: return iconSvg('wait', 15)
		}
	}

	/**
	 * A line icon.
	 *
	 * @attr name REQUIRED clock, calendar, users, check, alert, cross, wait, empty or arrow
	 * @attr size in pixels, 16 by default
	 */
	def icon = { attrs ->
		out << iconSvg(attrs.name as String, (attrs.size ?: 16) as int)
	}

	/**
	 * Gauge of the session's places: accepted players in green, available ones in yellow, waiting list in blue,
	 * measured against the group's maximum, with a tick at the group's minimum.
	 * The count and the message go by the accepted players, since managers choose whom they accept: "Complet" when
	 * they fill the places, "N places libres" once they reach the minimum, "N joueurs à accepter" when the available
	 * players would reach it, else "Il manque N joueurs".
	 *
	 * @attr session REQUIRED the session
	 * @attr compact true for the session lists (smaller text)
	 */
	def gauge = { attrs ->
		Session s = attrs.session
		boolean compact = attrs.compact as boolean
		int acc = 0, pen = 0, wl = 0
		s.participations.each { p ->
			if (p.statusCode in ACCEPTED_CODES) acc++
			else if (p.statusCode == Status.AVAILABLE.code) pen++
			else if (p.statusCode == Status.WAITING_LIST.code) wl++
		}
		boolean past = s.date < new Date()
		String accLabel = message(code: 'fx.gauge.accepted', args: [acc])
		String penLabel = message(code: 'fx.gauge.available', args: [pen])
		String wlLabel = message(code: 'fx.gauge.waitingList', args: [wl])

		if (s.group?.social) {
			String needCode = null, kind = null
			List needArgs = []
			if (s.canceled) { needCode = 'fx.gauge.canceled'; kind = 'canceled' }
			else if (past) { needCode = 'fx.gauge.past'; kind = 'past' }
			else if (pen + wl > 0) { needCode = 'fx.gauge.toAccept'; needArgs = [pen + wl]; kind = 'pending' }

			out << "<div class=\"fx-gauge fx-gauge--social${compact ? ' fx-gauge--compact' : ''}${(past || s.canceled) ? ' is-muted' : ''}\">"
			out << "<div class=\"fx-gauge-head\"><span class=\"fx-gauge-count\">${iconSvg('users')}<strong>${acc}</strong> <span class=\"fx-gauge-unit\">${message(code: 'fx.gauge.participants', args: [acc]).encodeAsHTML()}</span></span>"
			if (needCode) {
				String need = message(code: needCode, args: needArgs)
				String needIcon = kind == 'pending' ? iconSvg('clock') : ''
				out << "<span class=\"fx-gauge-need fx-need--${kind}\">${needIcon}<span>${need.encodeAsHTML()}</span></span>"
			}
			out << "</div>"
			if (pen > 0 || wl > 0) {
				out << "<div class=\"fx-gauge-legend\" aria-hidden=\"true\">"
				out << "<span class=\"fx-key fx-key--acc\">${accLabel.encodeAsHTML()}</span>"
				if (pen > 0) out << "<span class=\"fx-key fx-key--pen\">${penLabel.encodeAsHTML()}</span>"
				if (wl > 0) out << "<span class=\"fx-key fx-key--wl\">${wlLabel.encodeAsHTML()}</span>"
				out << "</div>"
			}
			out << "</div>"
			return
		}

		int max = Math.max(1, s.group.defaultMaxPlayerNbr ?: 1)
		int min = Math.min(max, s.group.defaultMinPlayerNbr ?: 0)
		int candidates = acc + pen + wl // accepted, plus the players a manager may still accept
		// More players than places: the count shows them all ("18 / 16") and the bar spans them, with a mark at the maximum
		int over = Math.max(0, candidates - max)
		int scale = max + over

		String needCode, kind
		List needArgs = []
		if (s.canceled) { needCode = 'fx.gauge.canceled'; kind = 'canceled' }
		else if (past) { needCode = 'fx.gauge.past'; kind = 'past' }
		// Everything counts the accepted players, the ones who really play: full; else players are missing even if every
		// candidate is accepted; else the candidates the manager can still accept, as many as the free places take (so
		// the number goes down by one with each player accepted); else, nobody waiting, the free places.
		else if (acc >= max) { needCode = 'fx.gauge.full'; kind = 'full' }
		else if (candidates < min) { needCode = 'fx.gauge.missing'; needArgs = [min - candidates]; kind = 'low' }
		else if (pen + wl > 0) { needCode = 'fx.gauge.toAccept'; needArgs = [Math.min(pen + wl, max - acc)]; kind = 'pending' }
		else { needCode = 'fx.gauge.free'; needArgs = [max - acc]; kind = 'ok' }
		String need = message(code: needCode, args: needArgs)

		def pct = { int n -> String.format(Locale.ROOT, '%.2f%%', n * 100.0 / scale) }
		String minLabel = message(code: 'fx.gauge.min', args: [min])
		String aria = [accLabel, penLabel, wlLabel, message(code: 'fx.gauge.maxPlaces', args: [max]), minLabel].join(', ')

		out << "<div class=\"fx-gauge${compact ? ' fx-gauge--compact' : ''}${(past || s.canceled) ? ' is-muted' : ''}\">"
		out << "<div class=\"fx-gauge-head\"><span class=\"fx-gauge-count\">${iconSvg('users')}<strong>${over ? candidates : acc}</strong> / ${max} <span class=\"fx-gauge-unit\">${message(code: 'fx.gauge.places')}</span></span>"
		String needIcon = kind == 'low' ? iconSvg('alert') : kind == 'pending' ? iconSvg('clock') : (kind in ['ok', 'full'] ? iconSvg('check') : '')
		out << "<span class=\"fx-gauge-need fx-need--${kind}\">${needIcon}<span>${need.encodeAsHTML()}</span></span></div>"
		out << "<div class=\"fx-gauge-bar\" role=\"img\" aria-label=\"${aria.encodeAsHTML()}\">"
		out << "<span class=\"fx-seg fx-seg--acc\" style=\"width: ${pct(acc)}\"></span>"
		out << "<span class=\"fx-seg fx-seg--pen\" style=\"width: ${pct(pen)}\"></span>"
		out << "<span class=\"fx-seg fx-seg--wl\" style=\"width: ${pct(wl)}\"></span>"
		if (min > 0 && min < max) {
			out << "<span class=\"fx-gauge-min\" style=\"left: calc(${pct(min)} - 1px)\"></span>"
		}
		if (over) {
			out << "<span class=\"fx-gauge-max\" style=\"left: calc(${pct(max)} - 1px)\"></span>"
		}
		out << "</div><div class=\"fx-gauge-legend\" aria-hidden=\"true\">"
		out << "<span class=\"fx-key fx-key--acc\">${accLabel.encodeAsHTML()}</span>"
		if (pen > 0) out << "<span class=\"fx-key fx-key--pen\">${penLabel.encodeAsHTML()}</span>"
		if (wl > 0) out << "<span class=\"fx-key fx-key--wl\">${wlLabel.encodeAsHTML()}</span>"
		out << "<span class=\"fx-key-min\">${minLabel.encodeAsHTML()}</span>"
		out << "</div></div>"
	}

	/**
	 * Colored chip with the name of a participation status, or "Non rejoint" without one.
	 *
	 * @attr code the status code
	 */
	def statusChip = { attrs ->
		String code = attrs.code
		if (code) {
			out << "<span class=\"fx-chip fx-st-${code}\">${statusIcon(code)}${message(code: 'participation.status.' + code).encodeAsHTML()}</span>"
		} else {
			out << "<span class=\"fx-chip fx-st-NONE\">${statusIcon(null)}${message(code: 'notJoined').encodeAsHTML()}</span>"
		}
	}

	/** Statuses a player may give himself from his current one, as the service allows them. */
	static List<String> targetsFor(Participation part) {
		List<String> targets = []
		switch (part.statusCode) {
			case Status.REQUESTED.code: targets = [Status.AVAILABLE.code, Status.DECLINED.code]; break
			case Status.AVAILABLE.code: targets = [Status.DECLINED.code]; break
			case Status.DECLINED.code: targets = [Status.AVAILABLE.code]; break
			case [Status.APPROVED.code, Status.APPROVED_EXTRA.code, Status.WAITING_LIST.code]: targets = [Status.DECLINED.code]; break
		}
		// After the locking time the service refuses Forfait
		if (part.session.lockingDate < new Date()) targets -= Status.DECLINED.code
		return targets
	}

	/** Opening tag of the GET form that changes a participation status; Forfait asks for a message first. */
	private String statusFormStart(Participation part, String css) {
		String action = g.createLink(controller: 'session', action: 'update')
		return "<form class=\"fx-status-form ${css}\" method=\"get\" action=\"${action}\" data-fx-status>" +
				"<input type=\"hidden\" name=\"id\" value=\"${part.id}\" /><input type=\"hidden\" name=\"userLog\" value=\"\" />"
	}

	/**
	 * The player's own status. A player who has not answered yet gets the Disponible / Forfait buttons (see
	 * statusActions); otherwise his status chip opens a small menu with the statuses he may switch to, so that a
	 * "Forfait" button never sits next to "Accepté". While the menu is open the rest of the page is dimmed and does not
	 * react: a status, Escape or a click outside closes it.
	 *
	 * @attr participation the current user's participation, or none for "Non rejoint"
	 * @attr editable false to show the chip only (past or canceled session)
	 * @attr size 'large' on the session page
	 */
	def statusMenu = { attrs ->
		Participation part = attrs.participation
		boolean large = attrs.size == 'large'
		if (!part) {
			out << "<span class=\"fx-chip fx-st-NONE${large ? ' fx-chip--large' : ''}\">${statusIcon(null)}${message(code: 'notJoined').encodeAsHTML()}</span>"
			return
		}
		List<String> targets = (attrs.editable == false || part.statusCode == Status.REQUESTED.code) ? [] : targetsFor(part)
		String label = message(code: 'participation.status.' + part.statusCode).encodeAsHTML()
		if (!targets) {
			out << "<span class=\"fx-chip fx-st-${part.statusCode}${large ? ' fx-chip--large' : ''}\">${statusIcon(part.statusCode)}${label}</span>"
			return
		}
		String change = message(code: 'fx.status.change')
		out << "<details class=\"fx-status-menu${large ? ' fx-status-menu--large' : ''}\">"
		out << "<summary class=\"fx-chip fx-st-${part.statusCode}\" title=\"${change.encodeAsHTML()}\">${statusIcon(part.statusCode)}${label}"
		out << "<span class=\"fx-visually-hidden\"> · ${change.encodeAsHTML()}</span>"
		out << "<svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.6\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"m6 9 6 6 6-6\"/></svg></summary>"
		out << "<div class=\"fx-status-pop\"><p class=\"fx-status-pop-title\">${change.encodeAsHTML()}</p>"
		out << statusFormStart(part, 'fx-status-options')
		targets.each { code ->
			out << "<button type=\"submit\" name=\"statusCode\" value=\"${code}\" class=\"fx-status-option\">"
			out << "<span class=\"fx-dot\" data-status=\"${code}\"></span><span><strong>${message(code: 'participation.status.' + code).encodeAsHTML()}</strong>"
			out << "<small>${message(code: 'fx.status.action.' + code).encodeAsHTML()}</small></span></button>"
		}
		out << "</form>"
		out << "</div></details>"
	}

	/**
	 * The Disponible / Forfait buttons of a player who has not answered the invitation yet.
	 *
	 * @attr participation REQUIRED the current user's participation
	 * @attr size 'large' on the session page
	 */
	def statusActions = { attrs ->
		Participation part = attrs.participation
		if (!part || part.statusCode != Status.REQUESTED.code) return
		List<String> targets = targetsFor(part)
		if (!targets) return
		out << statusFormStart(part, attrs.size == 'large' ? 'fx-status-form--large' : '')
		targets.each { code ->
			String kind = code == Status.AVAILABLE.code ? 'available' : 'declined'
			out << "<button type=\"submit\" name=\"statusCode\" value=\"${code}\" class=\"fx-btn fx-btn--${kind}\">${message(code: 'participation.status.' + code).encodeAsHTML()}</button>"
		}
		out << "</form>"
	}

	/**
	 * A participation note as plain text, for a title attribute.
	 *
	 * @attr text REQUIRED the stored userLog
	 */
	def userLogPlain = { attrs ->
		UserLogView.plain(attrs.text as String)
	}

	/**
	 * A participation note as safe HTML, with its links.
	 *
	 * @attr text REQUIRED the stored userLog
	 */
	def userLogHtml = { attrs ->
		UserLogView.html(attrs.text as String)
	}

	/**
	 * Last modification time of a file of the web application, appended to its URL so that browsers fetch it
	 * again after a change instead of keeping an old copy.
	 *
	 * @attr path REQUIRED path in the web application, such as /js/common.js
	 */
	def fileVersion = { attrs ->
		URL url = servletContext.getResource(attrs.path as String)
		out << (url ? url.openConnection().lastModified : 0)
	}
}
