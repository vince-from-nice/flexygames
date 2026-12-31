package flexygames

import grails.gorm.transactions.Transactional

@Transactional
class CarpoolingService {

	def notificationService

	/** Seat assignments and pending requests for the session page. */
	@Transactional(readOnly = true)
	Map prepareSessionCarpool(Session session) {
		def approvedCarpoolRequestIds = '['
		def relatedCarpoolProposalIds = '['
		def relatedSeatIndexes = '['
		def relatedPickupTimes = '['
		def seatIndex = 1
		session.carpoolRequests.each { request ->
			if (request.driver) {
				approvedCarpoolRequestIds += request.id + ', '
				relatedCarpoolProposalIds += request.driver.id + ', '
				relatedSeatIndexes += seatIndex++ + ', '
				relatedPickupTimes += '\'' + request.pickupTime + '\', '
			}
		}
		if (approvedCarpoolRequestIds.endsWith(', ')) {
			approvedCarpoolRequestIds = approvedCarpoolRequestIds.substring(0, approvedCarpoolRequestIds.length() - 2)
			relatedCarpoolProposalIds = relatedCarpoolProposalIds.substring(0, relatedCarpoolProposalIds.length() - 2)
			relatedSeatIndexes = relatedSeatIndexes.substring(0, relatedSeatIndexes.length() - 2)
			relatedPickupTimes = relatedPickupTimes.substring(0, relatedPickupTimes.length() - 2)
		}
		approvedCarpoolRequestIds += ']'
		relatedCarpoolProposalIds += ']'
		relatedSeatIndexes += ']'
		relatedPickupTimes += ']'
		[approvedCarpoolRequestIds: approvedCarpoolRequestIds,
		 relatedCarpoolProposalIds: relatedCarpoolProposalIds,
		 relatedSeatIndexes       : relatedSeatIndexes,
		 relatedPickupTimes       : relatedPickupTimes,
		 pendingRequestCount      : countPendingRequests(session)]
	}

	@Transactional(readOnly = true)
	int countPendingRequests(Session session) {
		return session.carpoolRequests.grep { !it.driver }.size()
	}

	boolean canManageProposal(CarpoolProposal proposal, User user) {
		proposal.driver == user || proposal.session.isManagedBy(user?.username)
	}

	boolean canManageRequest(CarpoolRequest ride, User user) {
		ride.enquirer == user || ride.session.isManagedBy(user?.username)
	}

	CarpoolProposal addProposal(Session session, User driver, freePlaceNbr, String carDescription, String rdvDescription) {
		CarpoolProposal proposal = new CarpoolProposal(session: session, driver: driver, freePlaceNbr: freePlaceNbr,
				carDescription: carDescription, rdvDescription: rdvDescription)
		proposal.save()
		return proposal
	}

	CarpoolRequest addRequest(Session session, User enquirer, String pickupLocation, String pickupTimeRange) {
		CarpoolRequest ride = new CarpoolRequest(session: session, enquirer: enquirer,
				pickupLocation: pickupLocation, pickupTimeRange: pickupTimeRange)
		if (!ride.save()) {
			return ride
		}
		notificationService.notify(
				users: session.availableParticipants.findAll { it?.id != enquirer?.id },
				url: '/session/show/' + session.id + '#fx-carpool',
				title: 'notification.carpool.title',
				body: 'notification.carpool.body',
				bodyArgs: [user: enquirer.username, sessionName: session.toString()])
		return ride
	}

	void removeProposal(CarpoolProposal proposal) {
		(proposal.approvedRequests ?: []).toArray().each { proposal.removeFromApprovedRequests(it) }
		proposal.save()
		proposal.delete()
	}

	void cancelAcceptances(CarpoolProposal proposal) {
		(proposal.approvedRequests ?: []).each { it.pickupTime = '' }
		(proposal.approvedRequests ?: []).toArray().each { proposal.removeFromApprovedRequests(it) }
		proposal.save()
	}

	void removeRequest(CarpoolRequest ride) {
		ride.delete()
	}

	boolean updateProposal(CarpoolProposal proposal, approvedRequestIds, seatIndexes, params) {
		proposal.approvedRequests?.clear()
		for (int i = 0; i < approvedRequestIds.length; i++) {
			CarpoolRequest request = CarpoolRequest.get(approvedRequestIds[i])
			if (request) {
				request.pickupTime = params['pickupTimeForProposal' + proposal.id + 'Seat' + seatIndexes[i]]
				proposal.addToApprovedRequests(request)
			}
		}
		return proposal.save() as boolean
	}
}
