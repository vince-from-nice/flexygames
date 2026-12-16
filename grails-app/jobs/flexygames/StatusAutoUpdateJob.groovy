package flexygames

import grails.gorm.transactions.Transactional
import org.springframework.context.MessageSource

/** Once a night: accepted players still unreported 24 hours after a session that took place become Present. */
class StatusAutoUpdateJob {

	/** Shown as the author of an automatic update. A label, not an account: lastUpdater is free text. */
	static final String UPDATER = 'flexygames'

	static final long DELAY_MS = 24L * 60L * 60L * 1000L

	/** Accepted, including players a manager has already reported. They were selected for the session. */
	static final List<String> ACCEPTED = [
			Participation.Status.APPROVED.code,
			Participation.Status.APPROVED_EXTRA.code,
			Participation.Status.DONE_GOOD.code,
			Participation.Status.DONE_LATE.code,
			Participation.Status.DONE_BAD.code,
			Participation.Status.UNDONE.code
	]

	/** Still waiting for a manager to say who came. */
	static final List<String> UNREPORTED = [
			Participation.Status.APPROVED.code,
			Participation.Status.APPROVED_EXTRA.code
	]

	MessageSource messageSource

	def userStatsService

	static concurrent = false

	static triggers = {
		// 04:15. A noon session is past the 24 hours only at the next morning's run, about a day and a half later
		cron name: 'statusAutoUpdate', cronExpression: '0 15 4 * * ?'
	}

	def execute() {
		log.info "StatusAutoUpdateJob is triggering"
		closeUnreportedPresences()
	}

	/**
	 * The first run also closes older sessions, which is what repairs the participation counters.
	 * Transactional on this method: Quartz calls execute() directly, and the annotation wraps the body.
	 */
	@Transactional
	int closeUnreportedPresences(Date now = new Date()) {
		Date limit = cutoff(now)
		List<Participation> pending = Participation.executeQuery('''
			select p from Participation p
			join fetch p.session s
			join fetch s.group
			join fetch p.player
			where p.statusCode in (:pending)
			and s.date < :cutoff
			and (s.canceled is null or s.canceled = false)
		''', [pending: UNREPORTED, cutoff: limit])

		if (!pending) {
			log.info "Status auto update: no accepted player left unreported 24h after a session"
			return 0
		}

		List<Long> sessionIds = pending.collect { it.session.id }.unique()
		Map<Long, Long> acceptedBySession = Participation.executeQuery('''
			select p.session.id, count(p.id)
			from Participation p
			where p.session.id in (:ids)
			and p.statusCode in (:accepted)
			group by p.session.id
		''', [ids: sessionIds, accepted: ACCEPTED]).collectEntries { [(it[0] as Long): (it[1] as Long)] }

		String autoLog = messageSource.getMessage('fx.statusAutoUpdate.log', null, Locale.FRENCH)
		int updated = 0
		Set<Long> belowMinimum = []
		pending.each { Participation participation ->
			Session session = participation.session
			long accepted = acceptedBySession[session.id] ?: 0L
			int minimum = session.group.defaultMinPlayerNbr
			if (!played(session.canceled, accepted, minimum)) {
				if (belowMinimum.add(session.id)) {
					log.info "Status auto update: session ${session.id} left open, ${accepted} accepted player(s), minimum ${minimum}"
				}
				return
			}
			markPresentAutomatically(participation, autoLog)
			updated++
		}
		log.info "Status auto update: ${updated} participation(s) set to ${Participation.Status.DONE_GOOD.code}"
		return updated
	}

	/** Sets Present and the participation counter, without a mail and without replacing a note already written. */
	void markPresentAutomatically(Participation participation, String autoLog) {
		String oldStatus = participation.statusCode
		apply(participation, autoLog, new Date())
		if (!participation.save()) {
			throw new Exception("Error on saving : " + participation.errors)
		}
		userStatsService.adjustUserCounters(participation.player, oldStatus, participation)
		log.info "Participation ${participation.id} of ${participation.player?.username} on session ${participation.session?.id} set to ${Participation.Status.DONE_GOOD.code} by ${UPDATER}"
	}

	Date cutoff(Date now) {
		return new Date(now.time - DELAY_MS)
	}

	/**
	 * The session is treated as played when it was not cancelled and at least the group's minimum of players
	 * were accepted. Reaching the minimum counts: that is the number of players the session needs in order to happen.
	 */
	boolean played(Boolean canceled, long accepted, int minimum) {
		return canceled != Boolean.TRUE && accepted >= minimum
	}

	/** Sets Present and the automatic note. An existing note is kept, with the automatic sentence appended when it fits. */
	void apply(Participation participation, String autoLog, Date when) {
		participation.statusCode = Participation.Status.DONE_GOOD.code
		participation.lastUpdate = when
		participation.lastUpdater = UPDATER
		participation.userLog = mergeLog(participation.userLog, autoLog)
	}

	String mergeLog(String existing, String autoLog) {
		String note = autoLog ?: ''
		if (!existing?.trim()) {
			return note.take(Participation.USER_LOG_MAX_SIZE)
		}
		String suffix = ' — ' + note
		String merged = existing + suffix
		return merged.length() <= Participation.USER_LOG_MAX_SIZE ? merged : existing
	}
}
