package flexygames.admin

import flexygames.SessionGroup
import flexygames.User
import flexygames.UserMergeService
import flexygames.UserStatsService
import grails.gorm.transactions.Transactional
import grails.util.Environment
import grails.util.Metadata
import org.springframework.context.i18n.LocaleContextHolder

import javax.sql.DataSource
import java.lang.management.ManagementFactory
import java.util.regex.Pattern

@Transactional
class AdminController {

	def userStatsService
	def userCleanupService
	def userMergeService
	DataSource dataSource

	static allowedMethods = [deleteInactiveUsers: 'POST', mergePlayers: 'POST']

	def index() {
		dashboardModel()
	}

	def refreshPlayerCounters() {
		userStatsService.refreshCountersForAllUsers()
		flash.message = message(code: 'fx.flash.countersRefreshed')
		return redirect(controller: 'admin', action: 'index')
	}

	def findPlayer() {
		def t = '%' + params.playerToken + '%'
		def users = User.findAllByUsernameIlikeOrFirstNameIlikeOrLastNameIlikeOrEmailIlike(t, t, t, t)
		render view: 'index', model: dashboardModel() + [users: users]
	}

	def duplicateSessionGroup() {
		def group = SessionGroup.get(params.sessionGroupId)
		if (!group) {
			flash.error = message(code: 'fx.flash.groupNotFoundId') + params.sessionGroupId
			return redirect(controller: 'admin', action: 'index')
		}
		def newName = duplicateNameToNextYear(group.name)
		if (!newName) {
			flash.error = message(code: 'fx.flash.yearsTokenError')
			return redirect(controller: 'admin', action: 'index')
		}
		if (SessionGroup.findByName(newName)) {
			flash.error = message(code: 'fx.flash.groupNextYearExists')
			return redirect(controller: 'admin', action: 'index')
		}
		def newGroup = new SessionGroup(name: newName, competition: group.competition, social: group.social, visible: group.visible, defaultTeams: [], // need to init to prevent null pointer with comparator
				defaultType: group.defaultType, defaultPlayground: group.defaultPlayground, defaultDuration: group.defaultDuration,
				defaultMinPlayerNbr: group.defaultMinPlayerNbr, defaultMaxPlayerNbr: group.defaultMaxPlayerNbr, defaultPreferredPlayerNbr: group.defaultPreferredPlayerNbr,
				defaultLockingTime: group.defaultLockingTime, defaultDayOfWeek: group.defaultDayOfWeek,
				ballsTaskNeeded: group.ballsTaskNeeded, jerseyTaskNeeded: group.jerseyTaskNeeded)
		def team = group.defaultTeams.first()
		team.addToSessionGroups(newGroup)
		if (!team.save()) {
			flash.error = message(code: 'fx.flash.groupDuplicateNotSaved') + newGroup.errors
		} else {
			flash.message = message(code: 'fx.flash.groupSaved', args: [newGroup.name])
		}
		return redirect(controller: 'admin', action: 'index')
	}

	def previewInactiveUsers() {
		Integer months = userCleanupService.parseMonths(params.months)
		if (months == null) {
			flash.error = message(code: 'admin.inactiveUsers.invalidMonths',
					args: [userCleanupService.MIN_MONTHS, userCleanupService.MAX_MONTHS])
			return redirect(controller: 'admin', action: 'index')
		}
		List<User> users = userCleanupService.findInactiveUsers(months, request.currentUser)
		Calendar calendar = Calendar.instance
		calendar.add(Calendar.MONTH, -months)
		render view: 'inactiveUsers', model: [
				months   : months,
				cutoff   : calendar.time,
				users    : users,
				userCount: users.size()
		]
	}

	def deleteInactiveUsers() {
		Integer months = userCleanupService.parseMonths(params.months)
		if (months == null) {
			flash.error = message(code: 'admin.inactiveUsers.invalidMonths',
					args: [userCleanupService.MIN_MONTHS, userCleanupService.MAX_MONTHS])
			return redirect(controller: 'admin', action: 'index')
		}
		int deleted = userCleanupService.deleteInactiveUsers(months, request.currentUser)
		flash.message = message(code: 'admin.inactiveUsers.deleted', args: [deleted])
		return redirect(controller: 'admin', action: 'index')
	}

	def previewMergePlayers() {
		try {
			User keep = userMergeService.resolvePlayer(params.keepToken ?: params.keepId)
			User absorb = userMergeService.resolvePlayer(params.absorbToken ?: params.absorbId)
			render view: 'mergePlayers', model: userMergeService.preview(keep, absorb, request.currentUser) + [
					keepToken  : params.keepToken ?: keep?.username,
					absorbToken: params.absorbToken ?: absorb?.username
			]
		} catch (UserMergeService.MergeRejected rejected) {
			flash.error = message(code: rejected.code, args: rejected.args)
			return redirect(controller: 'admin', action: 'index')
		}
	}

	def mergePlayers() {
		User keep = userMergeService.resolvePlayer(params.keepId)
		User absorb = userMergeService.resolvePlayer(params.absorbId)
		try {
			User merged = userMergeService.merge(keep, absorb, request.currentUser)
			flash.message = message(code: 'admin.mergePlayers.done', args: [absorb?.username, merged.username])
			return redirect(controller: 'player', action: 'show', id: merged.id)
		} catch (UserMergeService.MergeRejected rejected) {
			flash.error = message(code: rejected.code, args: rejected.args)
			return redirect(controller: 'admin', action: 'index')
		}
	}

	private Map dashboardModel() {
		[
				systemInfo      : systemInfo(),
				adminControllers: adminControllers()
		]
	}

	private List<Map> adminControllers() {
		grailsApplication.controllerClasses
				.findAll { it.namespace == 'admin' }
				.sort { it.logicalPropertyName }
				.collect { controller ->
					[
							name : controller.logicalPropertyName,
							label: humanizeControllerName(controller.name)
					]
				}
	}

	private Map systemInfo() {
		def heap = ManagementFactory.memoryMXBean.heapMemoryUsage
		def runtime = ManagementFactory.runtimeMXBean
		def os = ManagementFactory.operatingSystemMXBean
		long heapUsed = heap.used
		long heapMax = heap.max > 0 ? heap.max : heap.committed
		int heapPercent = heapMax > 0 ? Math.min(100, Math.round(heapUsed * 100f / heapMax) as int) : 0
		def disk = new File('.').canonicalFile
		long diskTotal = disk.totalSpace
		long diskFree = disk.usableSpace
		int diskPercent = diskTotal > 0 ? Math.min(100, Math.round((diskTotal - diskFree) * 100f / diskTotal) as int) : 0
		def onlineUsers = request.servletContext.onlineUsers
		double load = os.systemLoadAverage

		[
				heapUsed       : formatBytes(heapUsed),
				heapMax        : formatBytes(heapMax),
				heapCommitted  : formatBytes(heap.committed),
				heapPercent    : heapPercent,
				heapLevel      : levelFor(heapPercent),
				uptime         : formatDuration(runtime.uptime),
				startedAt      : new Date(runtime.startTime),
				processors     : os.availableProcessors,
				loadAverage    : load >= 0 ? String.format(Locale.ROOT, '%.2f', load) : null,
				javaVersion    : System.getProperty('java.version'),
				javaVendor     : System.getProperty('java.vendor'),
				osName         : "${os.name} ${os.version} (${os.arch})",
				grailsVersion  : Metadata.current.getGrailsVersion(),
				groovyVersion  : GroovySystem.version,
				environment    : Environment.current.name,
				onlineCount    : onlineUsers ? onlineUsers.size() : 0,
				diskFree       : formatBytes(diskFree),
				diskTotal      : formatBytes(diskTotal),
				diskPercent    : diskPercent,
				diskLevel      : levelFor(diskPercent),
				database       : databaseInfo(),
				serverTime     : new Date()
		]
	}

	private String databaseInfo() {
		try {
			dataSource.connection.withCloseable { connection ->
				def meta = connection.metaData
				"${meta.databaseProductName} ${meta.databaseProductVersion}"
			}
		} catch (Exception ignored) {
			null
		}
	}

	private static String humanizeControllerName(String name) {
		if (!name) {
			return ''
		}
		name.replaceAll(/([a-z])([A-Z])/, '$1 $2')
	}

	private static String formatBytes(long bytes) {
		boolean french = LocaleContextHolder.locale?.language == 'fr'
		if (bytes < 1024) {
			return french ? "${bytes} o" : "${bytes} B"
		}
		double value = bytes
		def units = french ? ['Ko', 'Mo', 'Go', 'To'] : ['KB', 'MB', 'GB', 'TB']
		int unit = -1
		while (value >= 1024 && unit < units.size() - 1) {
			value /= 1024
			unit++
		}
		String.format(Locale.ROOT, value >= 10 ? '%.0f %s' : '%.1f %s', value, units[unit])
	}

	private static String formatDuration(long millis) {
		boolean french = LocaleContextHolder.locale?.language == 'fr'
		long seconds = Math.max(0, millis / 1000 as long)
		long days = seconds / 86400
		long hours = (seconds % 86400) / 3600
		long minutes = (seconds % 3600) / 60
		String dayUnit = french ? 'j' : 'd'
		if (days > 0) {
			return "${days} ${dayUnit} ${hours} h ${minutes} min"
		}
		if (hours > 0) {
			return "${hours} h ${minutes} min"
		}
		"${minutes} min"
	}

	private static String levelFor(int percent) {
		if (percent >= 90) {
			return 'high'
		}
		if (percent >= 75) {
			return 'mid'
		}
		'ok'
	}

	private String duplicateNameToNextYear(String name) {
		def result = null
		def SIMPLE_YEAR_TOKEN = '[0-9]{4}'
		def simpleYearMatcher = Pattern.compile(SIMPLE_YEAR_TOKEN).matcher(name)
		def DOUBLE_YEAR_TOKEN = '[0-9]{4}/[0-9]{4}'
		def doubleYearMatcher = Pattern.compile(DOUBLE_YEAR_TOKEN).matcher(name)
		if (doubleYearMatcher.find()) {
			int index = doubleYearMatcher.start()
			String yearz = name.substring(index, index + 9)
			String[] years = yearz.split('/')
			int firstYear = Integer.parseInt(years[0]) + 1
			int secondYear = Integer.parseInt(years[1]) + 1
			String newYears = "" + firstYear + "/" + secondYear
			result = name.replaceAll(DOUBLE_YEAR_TOKEN, newYears)
		} else if (simpleYearMatcher.find()) {
			int index = simpleYearMatcher.start()
			int year = Integer.parseInt(name.substring(index, index + 4)) + 1
			result = name.replaceAll(SIMPLE_YEAR_TOKEN, "" + year)
		}
		return result
	}
}
