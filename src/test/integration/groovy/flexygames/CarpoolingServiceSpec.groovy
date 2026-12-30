package flexygames

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import org.apache.shiro.mgt.SecurityManager
import org.apache.shiro.subject.Subject
import org.apache.shiro.util.ThreadContext
import spock.lang.Specification

@Integration
@Rollback
class CarpoolingServiceSpec extends Specification {

    CarpoolingService carpoolingService
    SecurityManager shiroSecurityManager

    def setup() {
        ThreadContext.bind(shiroSecurityManager)
        ThreadContext.bind(new Subject.Builder(shiroSecurityManager).buildSubject())
    }

    def cleanup() {
        ThreadContext.unbindSubject()
        ThreadContext.unbindSecurityManager()
    }

    void "a driver can take a pending request, and only the driver or a manager may change the proposal"() {
        given:
        Session session = Session.list(max: 1)[0]
        User driver = User.findByUsername('turman')
        User passenger = User.findByUsername('user1')
        User other = User.findByUsername('user2')
        CarpoolProposal.findAllBySession(session)*.delete(flush: true)
        CarpoolRequest.findAllBySession(session)*.delete(flush: true)
        session.refresh()
        CarpoolProposal proposal = carpoolingService.addProposal(session, driver, 2, 'Clio', 'Parking')
        CarpoolRequest ride = carpoolingService.addRequest(session, passenger, 'Mairie', '18h')
        Session.withSession { it.flush() }
        session.refresh()

        expect:
        !proposal.hasErrors()
        !ride.hasErrors()
        carpoolingService.countPendingRequests(session) == 1
        carpoolingService.canManageProposal(proposal, driver)
        carpoolingService.canManageProposal(proposal, other) == session.isManagedBy(other.username)
        carpoolingService.canManageRequest(ride, passenger)
        !carpoolingService.canManageRequest(ride, other) || session.isManagedBy(other.username)

        when:
        proposal = CarpoolProposal.get(proposal.id)
        ride = CarpoolRequest.get(ride.id)
        boolean updated = carpoolingService.updateProposal(proposal, [ride.id as String] as String[], ['1'] as String[],
                [('pickupTimeForProposal' + proposal.id + 'Seat1'): '18:10'])
        Session.withSession { it.flush() }
        session.refresh()
        ride.refresh()
        Map carpoolData = carpoolingService.prepareSessionCarpool(session)

        then:
        updated
        ride.driver == proposal
        ride.pickupTime == '18:10'
        carpoolingService.countPendingRequests(session) == 0
        carpoolData.pendingRequestCount == 0
        carpoolData.approvedCarpoolRequestIds.contains(ride.id as String)
        carpoolData.relatedCarpoolProposalIds.contains(proposal.id as String)
    }
}
