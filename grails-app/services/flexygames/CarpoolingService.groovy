package flexygames

import grails.gorm.transactions.Transactional

@Transactional
class CarpoolingService {

	def notificationService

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

	/** Gives the request a seat in the car of this driver. Refused when it already has a car, or when the driver has no free seat. */
	boolean acceptRequest(CarpoolRequest ride, User driver) {
		CarpoolProposal proposal = CarpoolProposal.findBySessionAndDriver(ride.session, driver)
		if (ride.driver || !proposal?.hasFreePlace()) {
			return false
		}
		proposal.addToApprovedRequests(ride)
		return proposal.save() as boolean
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
