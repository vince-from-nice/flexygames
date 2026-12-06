<%-- Participants: discreet tabs by status, then one card per player; a click opens the player's history --%>
<g:set var="currentUserParticipation" value="${sessionInstance.getParticipationOf(request.currentUser?.username)}" />
<g:set var="isPast" value="${sessionInstance.date < new Date()}" />
<g:set var="statusOrder" value="${['DONE_GOOD', 'DONE_LATE', 'DONE_BAD', 'UNDONE', 'APPROVED', 'APPROVED_EXTRA', 'AVAILABLE', 'WAITING_LIST', 'REQUESTED', 'DECLINED', 'REMOVED']}" />
<g:set var="byStatus" value="${sessionInstance.participations.groupBy { it.statusCode }}" />
<g:set var="sortedParts" value="${statusOrder.collectMany { byStatus[it] ?: [] }}" />
<g:set var="maxPlaces" value="${sessionInstance.group.defaultMaxPlayerNbr}" />
<g:set var="acceptedNbr" value="${(byStatus['APPROVED']?.size() ?: 0) + (byStatus['APPROVED_EXTRA']?.size() ?: 0)}" />
<%-- Previous session of the group (canceled ones left out): for the managers, an available player who did not play in it gets a mention, he comes first --%>
<g:set var="previousSession" value="${!sessionIsManagedByCurrentUser ? null : flexygames.Session.findAll('from Session s where s.group = :g and s.date < :d and (s.canceled is null or s.canceled = false) order by s.date desc', [g: sessionInstance.group, d: sessionInstance.date], [max: 1])[0]}" />
<g:set var="playedLastTime" value="${previousSession ? previousSession.participations.findAll { it.statusCode in ['APPROVED', 'APPROVED_EXTRA', 'DONE_GOOD', 'DONE_LATE', 'DONE_BAD'] }.collect { it.player.id } : []}" />
<g:set var="amnestyTime" value="${System.currentTimeMillis() - Integer.valueOf(grailsApplication.config.flexygames.amnestyDaysNbr) * 24L * 60 * 60 * 1000}" />

<section id="fx-participants" class="fx-card" data-fx-participants data-fx-fold>
	<div class="fx-section-head">
		<h2><g:message code="fx.participants.title" /></h2>
		<p class="fx-hint"><g:message code="fx.participants.hint" /></p>
	</div>

	<div class="fx-tabs" role="tablist" aria-label="${message(code: 'fx.participants.title')}">
		<button type="button" class="fx-tab" role="tab" aria-selected="true" data-filter="ALL">
			<g:message code="fx.participants.all" /> <span class="fx-tab-count">${sortedParts.size()}</span>
		</button>
		<g:each in="${statusOrder}" var="code">
			<g:set var="n" value="${byStatus[code]?.size() ?: 0}" />
			<g:if test="${n > 0 || (code == 'APPROVED' && !isPast)}">
				<button type="button" class="fx-tab" role="tab" aria-selected="false" data-filter="${code}">
					<span class="fx-dot" data-status="${code}"></span>
					<g:message code="fx.status.plural.${code}" />
					<span class="fx-tab-count">${code == 'APPROVED' ? n + '/' + maxPlaces : n}</span>
				</button>
			</g:if>
		</g:each>
	</div>

	<div class="fx-players" data-filter="ALL">
		<g:each in="${sortedParts}" var="p">
			<g:set var="player" value="${p.player}" />
			<g:set var="feesOk" value="${player.membershipInCurrentSession?.feesUpToDate}" />
			<%-- Counters of incidents, each with the date of the last one (recent ones get an alert) --%>
			<g:set var="incidents" value="${[
				[nbr: player.absenceCounter ?: 0, lastDate: player.absenceLastDate, label: 'fx.history.absences', css: 'fx-h-abs'],
				[nbr: player.delayCounter ?: 0, lastDate: player.delayLastDate, label: 'fx.history.delays', css: 'fx-h-late'],
				[nbr: player.gateCrashCounter ?: 0, lastDate: player.gateCrashLastDate, label: 'fx.history.gatecrashes', css: 'fx-h-bad'],
				[nbr: player.waitingListCounter ?: 0, lastDate: player.waitingListLastDate, label: 'fx.history.waitinglists', css: 'fx-h-wl']
			].findAll { it.nbr > 0 }}" />
			<g:set var="hasRecent" value="${incidents.any { it.lastDate && it.lastDate.time > amnestyTime }}" />
			<g:set var="notPlayedLastTime" value="${previousSession && p.statusCode == 'AVAILABLE' && !(player.id in playedLastTime)}" />
			<%-- "Tous" folds the players who have not answered an invitation yet behind a button --%>
			<g:if test="${p.statusCode == 'REQUESTED' && p.is(byStatus['REQUESTED'][0])}">
				<g:set var="requestedNbr" value="${byStatus['REQUESTED'].size()}" />
				<button type="button" class="fx-requested-toggle" aria-expanded="false" data-fx-requested-toggle
					data-show="${message(code: 'fx.participants.requested.show', args: [requestedNbr])}" data-hide="${message(code: 'fx.participants.requested.hide', args: [requestedNbr])}">
					<span class="fx-dot" data-status="REQUESTED"></span><span data-label><g:message code="fx.participants.requested.show" args="[requestedNbr]" /></span>
					<svg class="fx-chevron" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>
				</button>
			</g:if>
			<details class="fx-player ${p.player == request.currentUser ? 'is-me' : ''}" data-status="${p.statusCode}">
				<summary>
					<span class="fx-player-avatar"><img src="${resource(dir: 'images/user', file: player.avatarName)}" alt="" loading="lazy" /></span>
					<span class="fx-player-who">
						<span class="fx-player-name">
							<span>${player.encodeAsHTML()}</span>
							<g:if test="${p.player == request.currentUser}"><span class="fx-me-badge"><g:message code="fx.participants.me" /></span></g:if>
							<g:if test="${hasRecent}">
								<span class="fx-alert" role="img" aria-label="${message(code: 'fx.participants.alert')}" title="${message(code: 'fx.participants.alert')}">
									<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4"/><path d="M12 17h.01"/></svg>
								</span>
							</g:if>
							<%-- "Did not play last time", next to the name --%>
							<g:if test="${notPlayedLastTime}"><span class="fx-player-flag" title="${message(code: 'fx.participants.notPlayedLastTime.title', args: [g.formatDate(date: previousSession.date, format: 'EEEE dd MMMM')])}"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg> <g:message code="fx.participants.notPlayedLastTime" /></span></g:if>
						</span>
						<span class="fx-player-sub">
							<span class="fx-player-status fx-st-${p.statusCode}"><g:message code="participation.status.${p.statusCode}" /> · </span>
							<span class="${feesOk ? 'is-ok' : 'is-ko'}"><g:message code="${feesOk ? 'team.show.membership.feesUpToDate' : 'team.show.membership.feesNotUpToDate'}" /></span>
							<span class="fx-player-count"><span class="fx-player-sep"> · </span><g:message code="fx.participants.count" args="[player.participationCounter ?: 0]" /></span>
							<g:if test="${p.userLog}">
								<%-- A comment left by a manager says who wrote it --%>
								<g:set var="byOther" value="${p.lastUpdater && p.lastUpdater != player.username ? message(code: 'fx.participants.commentBy', args: [p.lastUpdater]) + ' ' : ''}" />
								<span class="fx-player-msg" title="${(byOther + p.userLog).encodeAsHTML()}"> · ${byOther.encodeAsHTML()}« ${p.userLog.encodeAsHTML()} »</span>
							</g:if>
						</span>
					</span>
					<g:if test="${sessionIsManagedByCurrentUser}">
						<input type="checkbox" name="selectParticipation${p.id}" form="managementForm" aria-label="${player.encodeAsHTML()}" />
					</g:if>
					<svg class="fx-chevron" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>
				</summary>
				<div class="fx-player-details">
					<span><g:message code="fx.participants.stats" args="[player.participationCounter ?: 0, player.votingScoreCounter ?: 0]" /></span>
					<g:if test="${incidents}">
						<span class="fx-history">
							<g:each in="${incidents}" var="incident">
								<g:set var="recent" value="${incident.lastDate && incident.lastDate.time > amnestyTime}" />
								<span class="${incident.css} ${recent ? 'is-recent' : ''}"><g:message code="${incident.label}" args="${[incident.nbr]}" /><g:if test="${recent}"> · <g:message code="fx.participants.recent" /></g:if></span>
							</g:each>
						</span>
					</g:if>
					<g:else>
						<span class="fx-hint"><g:message code="fx.participants.noHistory" /></span>
					</g:else>
					<g:if test="${p.lastUpdate}">
						<span class="fx-player-log">
							<g:if test="${p.lastUpdater}"><g:message code="fx.participants.lastUpdateBy" args="[flexy.humanDate(date: p.lastUpdate.time), p.lastUpdater]" /></g:if>
							<g:else><g:message code="fx.participants.lastUpdate" args="[flexy.humanDate(date: p.lastUpdate.time)]" /></g:else>
						</span>
					</g:if>
					<g:if test="${sessionIsManagedByCurrentUser}">
						<g:form name="participationStatusForm${p.id}" method="get" controller="sessions" action="update" class="fx-player-manage">
							<g:hiddenField name="id" value="${p.id}" />
							<g:hiddenField name="userLog" value="" />
							<label><g:message code="fx.participants.changeStatus" />
								<select name="statusCode" data-fx-status-select="manager" data-fx-player="${player.encodeAsHTML()}">
									<g:each in="${flexygames.Participation.constrainedProperties.statusCode.inList}" var="status">
										<g:if test="${status == flexygames.Participation.Status.REQUESTED.code}"><option disabled>── <g:message code="availability" /> ──</option></g:if>
										<g:if test="${status == flexygames.Participation.Status.APPROVED.code}"><option disabled>── <g:message code="selection" /> ──</option></g:if>
										<g:if test="${status == flexygames.Participation.Status.DONE_GOOD.code}"><option disabled>── <g:message code="reporting" /> ──</option></g:if>
										<option value="${status}" ${status == p.statusCode ? 'selected' : ''}><g:message code="participation.status.${status}" /></option>
									</g:each>
								</select>
							</label>
						</g:form>
					</g:if>
					<g:link controller="player" action="show" id="${player.id}"><g:message code="fx.participants.profile" /></g:link>
				</div>
			</details>
		</g:each>
		<g:if test="${!isPast && maxPlaces > acceptedNbr}">
			<div class="fx-free" data-status="APPROVED"><g:message code="fx.gauge.free" args="[maxPlaces - acceptedNbr]" /></div>
		</g:if>
		<g:if test="${!sortedParts}">
			<p class="fx-players-empty"><g:message code="session.show.participants.empty" /></p>
		</g:if>
	</div>


	<g:if test="${sessionIsManagedByCurrentUser}">
		<%-- The managers' tools fold away; the browser remembers whether they were open --%>
		<details class="fx-manage" open data-fx-remember="manage">
			<g:render template="participantsManagement" />
		</details>
	</g:if>
</section>
