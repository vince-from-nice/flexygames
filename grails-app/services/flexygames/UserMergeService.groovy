package flexygames

import grails.gorm.transactions.Transactional

/**
 * Merges a duplicate player account into the account that is kept.
 * History (participations, comments, votes, goals, line-ups) moves to the kept account,
 * unique constraints are resolved, counters are recomputed, then the duplicate is deleted.
 */
class UserMergeService {

	static final String ADMIN_ROLE = 'Administrator'
	static final List<String> KEPT_USERNAMES = UserCleanupService.KEPT_USERNAMES

	static final Map<String, Integer> STATUS_RANK = [
			(Participation.Status.DONE_GOOD.code)     : 100,
			(Participation.Status.DONE_LATE.code)     : 90,
			(Participation.Status.DONE_BAD.code)      : 80,
			(Participation.Status.UNDONE.code)        : 70,
			(Participation.Status.APPROVED.code)      : 60,
			(Participation.Status.APPROVED_EXTRA.code): 55,
			(Participation.Status.AVAILABLE.code)     : 50,
			(Participation.Status.WAITING_LIST.code)  : 40,
			(Participation.Status.DECLINED.code)      : 30,
			(Participation.Status.REMOVED.code)       : 20,
			(Participation.Status.REQUESTED.code)     : 10
	].asImmutable()

	UserStatsService userStatsService

	static class MergeRejected extends RuntimeException {
		final String code
		final List args

		MergeRejected(String code, List args = []) {
			super(code)
			this.code = code
			this.args = args
		}
	}

	/** An identifier or an exact login, ignoring case. */
	User resolvePlayer(Object raw) {
		String token = raw?.toString()?.trim()
		if (!token) {
			return null
		}
		if (token ==~ /^\d+$/) {
			return User.get(token as Long)
		}
		User.findByUsername(token) ?: User.findByUsernameIlike(token)
	}

	void validate(User keep, User absorb, User currentUser) {
		if (!keep) {
			throw new MergeRejected('admin.mergePlayers.keepNotFound')
		}
		if (!absorb) {
			throw new MergeRejected('admin.mergePlayers.absorbNotFound')
		}
		if (keep.id == absorb.id) {
			throw new MergeRejected('admin.mergePlayers.samePlayer')
		}
		if (keep.guest || absorb.guest) {
			throw new MergeRejected('admin.mergePlayers.guest')
		}
		if (currentUser?.id && absorb.id == currentUser.id) {
			throw new MergeRejected('admin.mergePlayers.currentUser')
		}
		if (absorb.username in KEPT_USERNAMES) {
			throw new MergeRejected('admin.mergePlayers.protected', [absorb.username])
		}
		if (isAdministrator(absorb) && !isAdministrator(keep)) {
			throw new MergeRejected('admin.mergePlayers.absorbAdmin')
		}
	}

	@Transactional(readOnly = true)
	Map preview(User keep, User absorb, User currentUser) {
		validate(keep, absorb, currentUser)
		List<Map> conflicts = participationConflicts(keep, absorb)
		[
				keep              : keep,
				absorb            : absorb,
				keepAdmin         : isAdministrator(keep),
				absorbAdmin       : isAdministrator(absorb),
				conflicts         : conflicts,
				keepParticipations: Participation.countByPlayer(keep),
				absorbParticipations: Participation.countByPlayer(absorb),
				sessionComments   : SessionComment.countByUser(absorb),
				blogComments      : BlogComment.countByUser(absorb),
				blogEntries       : BlogEntry.countByUser(absorb),
				votesCast         : Vote.countByUser(absorb),
				votesReceived     : Vote.countByPlayer(absorb),
				memberships       : Membership.countByUser(absorb),
				actions           : GameAction.countByMainContributor(absorb) + GameAction.countBySecondaryContributor(absorb)
		]
	}

	@Transactional
	User merge(User keep, User absorb, User currentUser) {
		validate(keep, absorb, currentUser)
		Long keepId = keep.id
		Long absorbId = absorb.id

		mergeProfile(keep, absorb)
		mergeRolesAndSkills(keep, absorb)
		mergeMemberships(keep, absorb)
		mergeParticipations(keep, absorb)
		mergeSessionRounds(keep, absorb)
		mergeCompositionItems(keep, absorb)
		reassignSimpleLinks(keep, absorb)
		mergeVotes(keep, absorb)
		mergeTasks(keep, absorb)
		mergeWatchers(keep, absorb)
		mergeCarpools(keep, absorb)
		mergeLegacyGroupManagers(keepId, absorbId)

		User.withSession { it.flush() }

		deleteLeftovers(absorbId)

		User.withSession { session ->
			session.flush()
			session.clear()
		}

		User leftover = User.get(absorbId)
		if (leftover) {
			leftover.roles?.clear()
			leftover.skills?.clear()
			leftover.permissions?.clear()
			leftover.delete(flush: true, failOnError: true)
		}

		User kept = User.get(keepId)
		userStatsService.refreshCountersForUser(kept)
		kept.save(flush: true, failOnError: true)
		kept
	}

	static int statusRank(String statusCode) {
		STATUS_RANK[statusCode] ?: 0
	}

	static boolean absorbStatusWins(String keepStatus, String absorbStatus) {
		statusRank(absorbStatus) > statusRank(keepStatus)
	}

	private void mergeProfile(User keep, User absorb) {
		keep.firstName = keep.firstName ?: absorb.firstName
		keep.lastName = keep.lastName ?: absorb.lastName
		keep.phoneNumber = keep.phoneNumber ?: absorb.phoneNumber
		keep.company = keep.company ?: absorb.company
		keep.city = keep.city ?: absorb.city
		keep.yearBirthDate = keep.yearBirthDate ?: absorb.yearBirthDate
		keep.language = keep.language ?: absorb.language
		if ((!keep.avatarName || keep.avatarName == 'no-avatar.jpg') && absorb.avatarName && absorb.avatarName != 'no-avatar.jpg') {
			keep.avatarName = absorb.avatarName
		}
		if (absorb.registrationDate && (!keep.registrationDate || absorb.registrationDate.before(keep.registrationDate))) {
			keep.registrationDate = absorb.registrationDate
		}
		if (absorb.lastLogin && (!keep.lastLogin || absorb.lastLogin.after(keep.lastLogin))) {
			keep.lastLogin = absorb.lastLogin
		}
		if (absorb.lastLogout && (!keep.lastLogout || absorb.lastLogout.after(keep.lastLogout))) {
			keep.lastLogout = absorb.lastLogout
		}
		keep.save(failOnError: true)
	}

	private void mergeRolesAndSkills(User keep, User absorb) {
		(absorb.roles ?: []).each { Role role ->
			if (!(role in (keep.roles ?: []))) {
				keep.addToRoles(role)
			}
		}
		(absorb.skills ?: []).each { GameSkill skill ->
			if (!(skill in (keep.skills ?: []))) {
				keep.addToSkills(skill)
			}
		}
		(absorb.permissions ?: []).each { String permission ->
			if (!(permission in (keep.permissions ?: []))) {
				keep.addToPermissions(permission)
			}
		}
		keep.save(failOnError: true)
	}

	private void mergeMemberships(User keep, User absorb) {
		(Membership.findAllByUser(absorb) as List).each { Membership incoming ->
			absorb.memberships?.remove(incoming)
			Membership existing = Membership.findByUserAndTeam(keep, incoming.team)
			if (!existing) {
				incoming.user = keep
				keep.addToMemberships(incoming)
				incoming.save(failOnError: true)
				return
			}
			existing.manager = existing.manager || incoming.manager
			existing.regularForTraining = existing.regularForTraining || incoming.regularForTraining
			existing.regularForCompetition = existing.regularForCompetition || incoming.regularForCompetition
			if (incoming.feesUpToDate) {
				existing.feesUpToDate = true
			}
			existing.save(failOnError: true)
			Subscription.findAllByMembership(incoming).each { Subscription subscription ->
				subscription.membership = existing
				subscription.save(failOnError: true)
			}
			incoming.delete(failOnError: true)
		}
	}

	private void mergeParticipations(User keep, User absorb) {
		(Participation.findAllByPlayer(absorb) as List).each { Participation incoming ->
			absorb.participations?.remove(incoming)
			Participation existing = Participation.findByPlayerAndSession(keep, incoming.session)
			if (!existing) {
				incoming.player = keep
				keep.addToParticipations(incoming)
				incoming.save(failOnError: true)
				return
			}
			if (absorbStatusWins(existing.statusCode, incoming.statusCode)) {
				existing.statusCode = incoming.statusCode
				existing.lastUpdate = incoming.lastUpdate ?: existing.lastUpdate
				existing.lastUpdater = incoming.lastUpdater ?: existing.lastUpdater
				existing.userLog = incoming.userLog ?: existing.userLog
				existing.invitedBy = incoming.invitedBy ?: existing.invitedBy
				existing.guestName = incoming.guestName ?: existing.guestName
				existing.save(failOnError: true)
			}
			incoming.delete(failOnError: true)
		}
		Participation.executeUpdate(
				'update Participation p set p.invitedBy = :keep where p.invitedBy.id = :absorbId',
				[keep: keep, absorbId: absorb.id])
	}

	private void mergeSessionRounds(User keep, User absorb) {
		SessionRound.createCriteria().list {
			or {
				playersForTeamA { eq('id', absorb.id) }
				playersForTeamB { eq('id', absorb.id) }
			}
		}.each { SessionRound round ->
			boolean keepAlreadyThere = keep in (round.playersForTeamA ?: []) || keep in (round.playersForTeamB ?: [])
			if (absorb in (round.playersForTeamA ?: [])) {
				round.removeFromPlayersForTeamA(absorb)
				if (!keepAlreadyThere) {
					round.addToPlayersForTeamA(keep)
					keepAlreadyThere = true
				}
			}
			if (absorb in (round.playersForTeamB ?: [])) {
				round.removeFromPlayersForTeamB(absorb)
				if (!keepAlreadyThere) {
					round.addToPlayersForTeamB(keep)
				}
			}
			round.save(failOnError: true)
		}
	}

	private void mergeCompositionItems(User keep, User absorb) {
		CompositionItem.findAllByPlayer(absorb).each { CompositionItem item ->
			CompositionItem existing = CompositionItem.findByCompositionAndPlayer(item.composition, keep)
			if (existing) {
				item.composition.removeFromItems(item)
				item.delete(failOnError: true)
			} else {
				item.player = keep
				item.save(failOnError: true)
			}
		}
	}

	private void reassignSimpleLinks(User keep, User absorb) {
		Long absorbId = absorb.id
		SessionComment.executeUpdate('update SessionComment c set c.user = :keep where c.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		// One reaction is left where both players put the same emoji on a comment
		SessionCommentReaction.executeUpdate('delete SessionCommentReaction r where r.user.id = :absorbId and exists ' +
				'(select k.id from SessionCommentReaction k where k.user.id = :keepId and k.comment.id = r.comment.id and k.emoji = r.emoji)',
				[keepId: keep.id, absorbId: absorbId])
		SessionCommentReaction.executeUpdate('update SessionCommentReaction r set r.user = :keep where r.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		BlogComment.executeUpdate('update BlogComment c set c.user = :keep where c.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		BlogEntry.executeUpdate('update BlogEntry b set b.user = :keep where b.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		BlogEntry.executeUpdate('update BlogEntry b set b.lastUpdater = :keep where b.lastUpdater.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		Session.executeUpdate('update Session s set s.creator = :keep where s.creator.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		Session.executeUpdate('update Session s set s.lastUpdater = :keep where s.lastUpdater.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		Session.executeUpdate('update Session s set s.cancelationUser = :keep where s.cancelationUser.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		Composition.executeUpdate('update Composition c set c.lastUpdater = :keep where c.lastUpdater.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		GameAction.executeUpdate('update GameAction a set a.mainContributor = :keep where a.mainContributor.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		GameAction.executeUpdate('update GameAction a set a.secondaryContributor = :keep where a.secondaryContributor.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		PushSubscription.executeUpdate('update PushSubscription p set p.user = :keep where p.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
	}

	private void mergeVotes(User keep, User absorb) {
		Long absorbId = absorb.id
		Vote.executeUpdate('update Vote v set v.user = :keep where v.user.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		Vote.executeUpdate('update Vote v set v.player = :keep where v.player.id = :absorbId',
				[keep: keep, absorbId: absorbId])
		User.withSession { it.flush() }

		Vote.findAllByUserAndPlayer(keep, keep)*.delete(failOnError: true)

		Map<String, Vote> keptByBallot = [:]
		Vote.findAllByUser(keep).each { Vote vote ->
			String key = "${vote.session.id}:${vote.score}"
			Vote previous = keptByBallot[key]
			if (!previous) {
				keptByBallot[key] = vote
			} else if (vote.player.id == keep.id && previous.player.id != keep.id) {
				previous.delete(failOnError: true)
				keptByBallot[key] = vote
			} else {
				vote.delete(failOnError: true)
			}
		}

		Map<String, Vote> keptReceived = [:]
		Vote.findAllByPlayer(keep).each { Vote vote ->
			String key = "${vote.session.id}:${vote.user.id}:${vote.score}"
			Vote previous = keptReceived[key]
			if (!previous) {
				keptReceived[key] = vote
			} else {
				vote.delete(failOnError: true)
			}
		}
	}

	private void mergeTasks(User keep, User absorb) {
		Task.findAllByUser(absorb).each { Task task ->
			Task existing = Task.findByUserAndSessionAndType(keep, task.session, task.type)
			if (existing) {
				task.delete(failOnError: true)
			} else {
				task.user = keep
				task.save(failOnError: true)
			}
		}
	}

	private void mergeWatchers(User keep, User absorb) {
		SessionWatcher.findAllByUser(absorb).each { SessionWatcher watcher ->
			if (SessionWatcher.findByUserAndSession(keep, watcher.session)) {
				watcher.delete(failOnError: true)
			} else {
				watcher.user = keep
				watcher.save(failOnError: true)
			}
		}
	}

	private void mergeCarpools(User keep, User absorb) {
		CarpoolProposal.findAllByDriver(absorb).each { CarpoolProposal incoming ->
			CarpoolProposal existing = CarpoolProposal.findBySessionAndDriver(incoming.session, keep)
			if (!existing) {
				incoming.driver = keep
				incoming.save(failOnError: true)
				return
			}
			CarpoolRequest.findAllByDriver(incoming).each { CarpoolRequest request ->
				request.driver = existing
				request.save(failOnError: true)
			}
			incoming.delete(failOnError: true)
		}
		CarpoolRequest.findAllByEnquirer(absorb).each { CarpoolRequest incoming ->
			CarpoolRequest existing = CarpoolRequest.findBySessionAndEnquirer(incoming.session, keep)
			if (!existing) {
				incoming.enquirer = keep
				incoming.save(failOnError: true)
				return
			}
			if (!existing.driver && incoming.driver) {
				existing.driver = incoming.driver
				existing.pickupTime = existing.pickupTime ?: incoming.pickupTime
				existing.pickupLocation = existing.pickupLocation ?: incoming.pickupLocation
				existing.pickupTimeRange = existing.pickupTimeRange ?: incoming.pickupTimeRange
				existing.save(failOnError: true)
			}
			incoming.delete(failOnError: true)
		}
	}

	private void mergeLegacyGroupManagers(Long keepId, Long absorbId) {
		if (!tableExists('session_group_uzer')) {
			return
		}
		User.withSession { session ->
			List rows = session.createNativeQuery(
					'select session_group_default_managers_id, session_group_administrators_id from session_group_uzer where user_id = :absorbId')
					.setParameter('absorbId', absorbId)
					.list()
			rows.each { row ->
				Object managersId = row instanceof Object[] ? row[0] : row
				Object administratorsId = row instanceof Object[] ? row[1] : null
				boolean alreadyKept = false
				if (managersId) {
					alreadyKept = !session.createNativeQuery(
							'select 1 from session_group_uzer where user_id = :keepId and session_group_default_managers_id = :groupId')
							.setParameter('keepId', keepId)
							.setParameter('groupId', managersId)
							.list().isEmpty()
				} else if (administratorsId) {
					alreadyKept = !session.createNativeQuery(
							'select 1 from session_group_uzer where user_id = :keepId and session_group_administrators_id = :groupId')
							.setParameter('keepId', keepId)
							.setParameter('groupId', administratorsId)
							.list().isEmpty()
				}
				if (alreadyKept) {
					def delete = session.createNativeQuery(
							'delete from session_group_uzer where user_id = :absorbId and (session_group_default_managers_id = :managersId or session_group_administrators_id = :administratorsId)')
							.setParameter('absorbId', absorbId)
					delete.setParameter('managersId', managersId)
					delete.setParameter('administratorsId', administratorsId)
					delete.executeUpdate()
				}
			}
			session.createNativeQuery('update session_group_uzer set user_id = :keepId where user_id = :absorbId')
					.setParameter('keepId', keepId)
					.setParameter('absorbId', absorbId)
					.executeUpdate()
		}
	}

	private void deleteLeftovers(Long absorbId) {
		Vote.executeUpdate('delete Vote v where v.user.id = :id or v.player.id = :id', [id: absorbId])
		SessionComment.executeUpdate('delete SessionComment c where c.user.id = :id', [id: absorbId])
		BlogComment.executeUpdate('delete BlogComment c where c.user.id = :id', [id: absorbId])
		Task.executeUpdate('delete Task t where t.user.id = :id', [id: absorbId])
		SessionWatcher.executeUpdate('delete SessionWatcher w where w.user.id = :id', [id: absorbId])
		PushSubscription.executeUpdate('delete PushSubscription p where p.user.id = :id', [id: absorbId])
		CompositionItem.findAllByPlayer(User.get(absorbId)).each { CompositionItem item ->
			item.composition.removeFromItems(item)
			item.delete(failOnError: true)
		}
		CarpoolRequest.executeUpdate('delete CarpoolRequest r where r.enquirer.id = :id', [id: absorbId])
		Participation.executeUpdate('delete Participation p where p.player.id = :id', [id: absorbId])
		Membership.findAllByUser(User.get(absorbId)).each { Membership membership ->
			Subscription.findAllByMembership(membership).each { it.delete(failOnError: true) }
			membership.delete(failOnError: true)
		}
		if (tableExists('session_group_uzer')) {
			User.withSession { session ->
				session.createNativeQuery('delete from session_group_uzer where user_id = :id')
						.setParameter('id', absorbId)
						.executeUpdate()
			}
		}
	}

	private List<Map> participationConflicts(User keep, User absorb) {
		Map<Long, Participation> keepBySession = Participation.findAllByPlayer(keep).collectEntries {
			[(it.session.id): it]
		}
		Participation.findAllByPlayer(absorb).findAll { keepBySession[it.session.id] }.collect { Participation incoming ->
			Participation existing = keepBySession[incoming.session.id]
			boolean absorbWins = absorbStatusWins(existing.statusCode, incoming.statusCode)
			[
					session     : incoming.session,
					keepStatus  : existing.statusCode,
					absorbStatus: incoming.statusCode,
					keptStatus  : absorbWins ? incoming.statusCode : existing.statusCode
			]
		}.sort { a, b -> b.session.date <=> a.session.date }
	}

	private boolean isAdministrator(User user) {
		user?.roles?.any { it.name == ADMIN_ROLE }
	}

	private boolean tableExists(String table) {
		boolean found = false
		User.withSession { session ->
			session.doWork { connection ->
				def meta = connection.metaData
				found = tableExists(meta, table) || tableExists(meta, table.toUpperCase())
			}
		}
		found
	}

	private static boolean tableExists(meta, String table) {
		def rs = meta.getTables(null, null, table, null)
		try {
			return rs.next()
		} finally {
			rs.close()
		}
	}
}
