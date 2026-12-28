package flexygames

import grails.gorm.transactions.Transactional

@Transactional
class ReminderService {

	//static transactional = false
	
	def grailsApplication
	
	def notificationService

	def remindParticipants() {
		def sessions = Session.findAllByDateGreaterThanEquals(new Date())
		sessions.each{ session ->
			int minutesBeforeSession = (session.date.time - (new Date()).time) / (60 * 1000)
			String delay = "$minutesBeforeSession minutes"
			if (minutesBeforeSession > 1440 * 3) {
				delay = ((int) minutesBeforeSession / 1440) + " days ($minutesBeforeSession minutes)"
			} else if (minutesBeforeSession > 60 * 3) {
				delay = ((int) minutesBeforeSession / 60) + " hours ($minutesBeforeSession minutes)"
			} 
			session.reminders.each { reminder ->
				def pending = []
				if (reminder.jobExecuted) {
					//log.debug "\t$reminder is already executed"
				} else if (reminder.minutesBeforeSession > minutesBeforeSession) {
					log.info "$session has a $reminder which is not yet executed and reminder needs to trigger $reminder.minutesBeforeSession minutes before session start  => do it now !! "
					session.participations.each { participation ->
						//log.debug "\t\tParticipation status for player $participation.player.username is $participation.statusCode"
						if (participation.statusCode == Participation.Status.REQUESTED.code) {
							//log.debug "\tParticipation for player $participation.player.username has the REQUESTED status, need to remind him"
							pending << participation.player
						}
					}
					def team = session.group.defaultTeams.first()
					if (pending.isEmpty()) {
						log.info "Ok nothing to do, no player need to be reminded"
					}
					notificationService.notify(
							users: pending,
							url: '/session/show/' + session.id,
							title: 'notification.reminder.title',
							titleArgs: [sessionName: session.toString()],
							body: 'notification.reminder.body',
							bodyForMail: 'notification.reminder.mailBody',
							bodyForMailArgs: [
									updateUrl: grailsApplication.config.grails.serverURL + '/session/updateFromMail/' + session.id,
									sessionUrl: grailsApplication.config.grails.serverURL + '/session/show/' + session.id,
									sessionName: session.toString(),
									teamUrl: grailsApplication.config.grails.serverURL + '/team/show/' + team.id,
									team: team.toString()],
							urgent: true)
					reminder.jobExecuted = true
					reminder.save()
				}
			}
		}
	}
	
}
