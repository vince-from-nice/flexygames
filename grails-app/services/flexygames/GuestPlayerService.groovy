package flexygames

import grails.gorm.transactions.Transactional
import org.apache.shiro.crypto.hash.Sha512Hash
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

@Transactional
class GuestPlayerService {

	MessageSource messageSource

	/**
	 * Creates the shared guest accounts Guest01 to Guest05 that are missing, at the start of the application.
	 * They are the only guest accounts: bringing a friend never creates one.
	 */
	void ensureGuestPool() {
		Role playerRole = Role.findByName('Player')
		(1..User.GUEST_POOL_SIZE).each { int n ->
			String username = String.format('Guest%02d', n) // Guest01 to Guest05, the names production already uses for the first two
			if (!User.findByUsername(username)) {
				User guest = new User(username: username,
						email: username.toLowerCase() + User.GUEST_EMAIL_DOMAIN,
						passwordHash: new Sha512Hash(UUID.randomUUID().toString()).toHex(), // nobody knows it: no login
						registrationDate: new Date(), guest: true)
				guest.addToRoles(playerRole)
				if (!guest.save()) {
					throw new Exception("Error on saving : " + guest.errors)
				}
			}
		}
	}

	/**
	 * A player of the session (or one of its managers) brings a friend who has no account: he types the friend's first
	 * name, and the friend gets one of the guest accounts not yet in the session (never shown). With every guest account
	 * already in, the session takes no more guests. The guest joins the session as available, like any player who signs up.
	 */
	Participation addGuest(User inviter, Session session, String rawName) throws Exception {
		if (session.date < new Date() || session.canceled) {
			throw new Exception(text('fx.error.tooLateToJoin'))
		}
		if (!Participation.findByPlayerAndSession(inviter, session) && !session.isManagedBy(inviter.username)) {
			throw new Exception(text('fx.guest.error.notParticipant'))
		}
		// The first name. It is shown in many places, some without HTML encoding: letters, digits, spaces, dots and hyphens only
		String name = (rawName ?: '').replaceAll(/\s+/, ' ').trim()
		if (!name) {
			throw new Exception(text('fx.guest.error.nameRequired'))
		}
		if (name.length() > Participation.GUEST_NAME_MAX_SIZE || !(name ==~ /[\p{L}\p{N} .\-]+/)) {
			throw new Exception(text('fx.guest.error.name', Participation.GUEST_NAME_MAX_SIZE))
		}
		def playerIds = session.participations*.player*.id
		User guest = User.listGuests().find { !(it.id in playerIds) }
		if (!guest) {
			throw new Exception(text('fx.guest.full', User.GUEST_POOL_SIZE))
		}
		def participation = new Participation(player: guest, session: session, invitedBy: inviter, guestName: name,
				statusCode: Participation.Status.AVAILABLE.code,
				lastUpdate: new Date(), lastUpdater: inviter.username)
		session.addToParticipations(participation)
		if (!participation.save()) {
			throw new Exception("Error on saving : " + participation.errors)
		}
		return participation
	}

	/** The player who brought the guest, or a manager, takes him out of a session to come. The guest account stays. */
	void removeGuest(User remover, Participation participation) throws Exception {
		User guest = participation.player
		Session session = participation.session
		if (!guest.guest) {
			throw new Exception(text('fx.guest.error.notGuest'))
		}
		if (participation.invitedBy?.id != remover.id && !session.isManagedBy(remover.username)) {
			throw new Exception(text('fx.guest.error.notAllowed'))
		}
		if (session.date < new Date()) {
			throw new Exception(text('fx.guest.error.past'))
		}
		session.removeFromParticipations(participation)
		guest.removeFromParticipations(participation)
		participation.delete(flush: true)
	}

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
