package flexygames

import grails.gorm.transactions.Transactional

/**
 * Finds and deletes accounts that never took part in a session.
 * "Took part" means a participation marked Present, Absent, Gatecrasher or Late.
 * Last login is ignored: an old account that once played is kept.
 * Team managers, administrators, guests, the current account and KEPT_USERNAMES are kept.
 */
class UserCleanupService {

	static final int DEFAULT_MONTHS = 3
	static final int MIN_MONTHS = 1
	static final int MAX_MONTHS = 1200
	static final String ADMIN_ROLE = 'Administrator'
	static final List<String> KEPT_USERNAMES = ['kevin', 'Grog'].asImmutable()

	static final List<String> ATTENDED_STATUSES = [
			Participation.Status.DONE_GOOD.code,
			Participation.Status.DONE_LATE.code,
			Participation.Status.DONE_BAD.code,
			Participation.Status.UNDONE.code
	].asImmutable()

	Integer parseMonths(Object raw) {
		if (raw == null || raw.toString().trim().isEmpty()) {
			return DEFAULT_MONTHS
		}
		try {
			int months = Integer.parseInt(raw.toString().trim())
			if (months < MIN_MONTHS || months > MAX_MONTHS) {
				return null
			}
			return months
		} catch (NumberFormatException ignored) {
			return null
		}
	}

	@Transactional(readOnly = true)
	List<User> findInactiveUsers(int months, User currentUser = null) {
		Calendar calendar = Calendar.instance
		calendar.add(Calendar.MONTH, -months)
		Date cutoff = calendar.time
		Map args = [cutoff: cutoff, statuses: ATTENDED_STATUSES, adminRole: ADMIN_ROLE, keptUsernames: KEPT_USERNAMES]
		String hql = '''
			select u from User u
			where (u.guest is null or u.guest = false)
			  and u.registrationDate <= :cutoff
			  and u.username not in (:keptUsernames)
			  and not exists (
			    select p.id from Participation p
			    where p.player = u and p.statusCode in (:statuses)
			  )
			  and not exists (
			    select r.id from u.roles r where r.name = :adminRole
			  )
			  and not exists (
			    select m.id from Membership m
			    where m.user = u and m.manager = true
			  )
		'''
		if (currentUser?.id) {
			hql += ' and u.id <> :currentId'
			args.currentId = currentUser.id
		}
		hql += ' order by u.registrationDate asc, u.username asc'
		User.executeQuery(hql, args)
	}

	@Transactional
	int deleteInactiveUsers(int months, User currentUser) {
		List<User> candidates = findInactiveUsers(months, currentUser)
		int deleted = 0
		candidates.each { User user ->
			deleteUserCompletely(user, currentUser)
			deleted++
		}
		deleted
	}

	@Transactional
	void deleteUserCompletely(User user, User fallback) {
		if (!user?.id) {
			return
		}
		Long id = user.id
		Long fallbackId = fallback?.id

		Session.executeUpdate('update Session s set s.creator = null where s.creator.id = :id', [id: id])
		Session.executeUpdate('update Session s set s.lastUpdater = null where s.lastUpdater.id = :id', [id: id])
		Session.executeUpdate('update Session s set s.cancelationUser = null where s.cancelationUser.id = :id', [id: id])
		BlogEntry.executeUpdate('update BlogEntry b set b.lastUpdater = null where b.lastUpdater.id = :id', [id: id])
		GameAction.executeUpdate('update GameAction a set a.mainContributor = null where a.mainContributor.id = :id', [id: id])
		GameAction.executeUpdate('update GameAction a set a.secondaryContributor = null where a.secondaryContributor.id = :id', [id: id])
		Participation.executeUpdate('update Participation p set p.invitedBy = null where p.invitedBy.id = :id', [id: id])
		if (fallbackId && fallbackId != id) {
			User fallbackUser = User.get(fallbackId)
			Composition.executeUpdate('update Composition c set c.lastUpdater = :fallback where c.lastUpdater.id = :id',
					[fallback: fallbackUser, id: id])
		}

		User.withSession { it.flush() }

		Vote.executeUpdate('delete Vote v where v.user.id = :id or v.player.id = :id', [id: id])
		SessionCommentReaction.executeUpdate('delete SessionCommentReaction r where r.user.id = :id or r.comment.id in ' +
				'(select c.id from SessionComment c where c.user.id = :id)', [id: id])
		SessionComment.executeUpdate('delete SessionComment c where c.user.id = :id', [id: id])
		BlogComment.executeUpdate('delete BlogComment c where c.user.id = :id', [id: id])
		Task.executeUpdate('delete Task t where t.user.id = :id', [id: id])
		SessionWatcher.executeUpdate('delete SessionWatcher w where w.user.id = :id', [id: id])
		PushSubscription.executeUpdate('delete PushSubscription p where p.user.id = :id', [id: id])
		CompositionItem.findAllByPlayer(User.get(id)).each { CompositionItem item ->
			item.composition.removeFromItems(item)
			item.delete(failOnError: true)
		}
		CarpoolRequest.executeUpdate('delete CarpoolRequest r where r.enquirer.id = :id', [id: id])

		CarpoolProposal.findAllByDriver(User.get(id)).each { CarpoolProposal proposal ->
			CarpoolRequest.findAllByDriver(proposal).each { CarpoolRequest request ->
				request.driver = null
				request.save(failOnError: true)
			}
			proposal.delete(failOnError: true)
		}

		SessionRound.createCriteria().list {
			or {
				playersForTeamA { eq('id', id) }
				playersForTeamB { eq('id', id) }
			}
		}.each { SessionRound round ->
			User player = User.get(id)
			round.removeFromPlayersForTeamA(player)
			round.removeFromPlayersForTeamB(player)
			round.save(failOnError: true)
		}

		BlogEntry.findAllByUser(User.get(id)).each { BlogEntry entry ->
			BlogComment.findAllByBlogEntry(entry).each { it.delete(failOnError: true) }
			entry.delete(failOnError: true)
		}

		Participation.findAllByPlayer(User.get(id)).each { it.delete(failOnError: true) }

		Membership.findAllByUser(User.get(id)).each { Membership membership ->
			Subscription.findAllByMembership(membership).each { it.delete(failOnError: true) }
		}

		User.withSession { session ->
			session.flush()
			session.clear()
		}

		User fresh = User.get(id)
		if (!fresh) {
			return
		}
		fresh.roles?.clear()
		fresh.skills?.clear()
		fresh.permissions?.clear()
		fresh.delete(flush: true, failOnError: true)
	}
}
