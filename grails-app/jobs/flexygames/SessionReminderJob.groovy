package flexygames

class SessionReminderJob {
	
    //def timeout = 5000l // execute job once in 5 seconds
	
	def reminderService 
	
	static triggers = {
		simple name:'simpleTrigger', startDelay:1, repeatInterval: 600000, repeatCount: -1
    }

    def execute() {
        log.info "SessionReminderJob is triggering !!"
		reminderService.remindParticipants()
    }
}
