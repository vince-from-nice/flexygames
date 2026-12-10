<%-- Participants: discreet tabs by status, then one card per player; a click opens the player's history --%>
<g:set var="currentUserParticipation" value="${sessionInstance.getParticipationOf(request.currentUser?.username)}" />
<g:set var="isPast" value="${sessionInstance.date < new Date()}" />
<g:set var="statusOrder" value="${['DONE_GOOD', 'DONE_LATE', 'DONE_BAD', 'UNDONE', 'APPROVED', 'APPROVED_EXTRA', 'AVAILABLE', 'WAITING_LIST', 'REQUESTED', 'DECLINED', 'REMOVED']}" />
<g:set var="byStatus" value="${sessionInstance.participations.groupBy { it.statusCode }}" />
<g:set var="sortedParts" value="${statusOrder.collectMany { byStatus[it] ?: [] }}" />
<g:set var="maxPlaces" value="${sessionInstance.group.defaultMaxPlayerNbr}" />
<g:set var="guests" value="${sessionInstance.guests ?: []}" />
<%-- A player of the session (not declined nor removed) or a manager brings a guest until the session starts --%>
<g:set var="canAddGuest" value="${!isPast && request.currentUser && (sessionIsManagedByCurrentUser || (currentUserParticipation && !(currentUserParticipation.statusCode in ['DECLINED', 'REMOVED'])))}" />
<%-- A guest has a status as a player does: an accepted guest takes a place --%>
<g:set var="guestsByStatus" value="${guests.groupBy { it.statusCode }}" />
<g:set var="acceptedNbr" value="${(byStatus['APPROVED']?.size() ?: 0) + (byStatus['APPROVED_EXTRA']?.size() ?: 0) + (guestsByStatus['APPROVED']?.size() ?: 0)}" />
<%-- For the managers, above the status: whether the player played (accepted, present, late, gatecrasher) or was absent in the group's previous
     session, the last one before this one that was not canceled. Only once it has been played: if it is still to come, nothing is shown. --%>
<g:set var="previousSession" value="${!sessionIsManagedByCurrentUser ? null : sessionInstance.previousNonCanceledSessionInGroup}" />
<g:if test="${previousSession && previousSession.date > new Date()}"><g:set var="previousSession" value="${null}" /></g:if>
<g:set var="previousStatusById" value="${previousSession ? previousSession.participations.findAll { it.statusCode in ['APPROVED', 'APPROVED_EXTRA', 'DONE_GOOD', 'DONE_LATE', 'DONE_BAD', 'UNDONE'] }.collectEntries { [(it.player.id): it.statusCode] } : [:]}" />
<g:set var="amnestyTime" value="${System.currentTimeMillis() - Integer.valueOf(grailsApplication.config.flexygames.amnestyDaysNbr) * 24L * 60 * 60 * 1000}" />

<section id="fx-participants" class="fx-card" data-fx-participants data-fx-fold>
	<div class="fx-section-head">
		<h2><g:message code="fx.participants.title" /></h2>
		<p class="fx-hint"><g:message code="fx.participants.hint" /></p>
	</div>

	<div class="fx-tabs" role="tablist" aria-label="${message(code: 'fx.participants.title')}">
		<button type="button" class="fx-tab" role="tab" aria-selected="true" data-filter="ALL">
			<g:message code="fx.participants.all" /> <span class="fx-tab-count">${sortedParts.size() + guests.size()}</span>
		</button>
		<g:each in="${statusOrder}" var="code">
			<g:set var="n" value="${(byStatus[code]?.size() ?: 0) + (guestsByStatus[code]?.size() ?: 0)}" />
			<g:if test="${n > 0 || (code == 'APPROVED' && !isPast)}">
				<button type="button" class="fx-tab" role="tab" aria-selected="false" data-filter="${code}">
					<span class="fx-dot" data-status="${code}"></span>
					<g:message code="fx.status.plural.${code}" />
					<span class="fx-tab-count">${code == 'APPROVED' ? n + '/' + maxPlaces : n}</span>
				</button>
			</g:if>
		</g:each>
		<g:if test="${guests}">
			<button type="button" class="fx-tab" role="tab" aria-selected="false" data-filter="GUEST">
				<span class="fx-dot" data-status="GUEST"></span>
				<g:message code="fx.guests.tab" />
				<span class="fx-tab-count">${guests.size()}</span>
			</button>
		</g:if>
	</div>

	<div class="fx-players" data-filter="ALL">
		<g:each in="${sortedParts}" var="p">
			<g:set var="player" value="${p.player}" />
			<g:set var="feesOk" value="${player.membershipInCurrentSession?.feesUpToDate}" />
			<%-- Counters of incidents, each with the date of the last one (recent ones blink) --%>
			<g:set var="incidents" value="${[
				[nbr: player.absenceCounter ?: 0, lastDate: player.absenceLastDate, label: 'fx.history.absences', css: 'fx-h-abs',
				 icon: '<rect width="18" height="18" x="3" y="4" rx="2"/><path d="M16 2v4M8 2v4M3 10h18M10 14l4 4M14 14l-4 4"/>'],
				[nbr: player.delayCounter ?: 0, lastDate: player.delayLastDate, label: 'fx.history.delays', css: 'fx-h-late',
				 icon: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>'],
				[nbr: player.gateCrashCounter ?: 0, lastDate: player.gateCrashLastDate, label: 'fx.history.gatecrashes', css: 'fx-h-bad',
				 icon: '<circle cx="12" cy="12" r="9"/><path d="M12 8v4M12 16h.01"/>']
			].findAll { it.nbr > 0 }}" />
			<g:set var="lastTimeStatus" value="${previousStatusById[player.id]}" />
			<g:if test="${lastTimeStatus}">
				<g:set var="lastTimeAbsent" value="${lastTimeStatus == 'UNDONE'}" />
				<g:set var="lastTimeTag"><span class="fx-player-lasttime ${lastTimeAbsent ? 'is-absent' : 'is-played'}" title="${message(code: 'fx.participants.lastTime.title', args: [message(code: 'participation.status.' + lastTimeStatus), g.formatDate(date: previousSession.date, format: 'EEEE dd MMMM')])}"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${lastTimeAbsent ? '<rect width="18" height="18" x="3" y="4" rx="2"/><path d="M16 2v4M8 2v4M3 10h18M10 14l4 4M14 14l-4 4"/>' : '<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/>'}</svg><span><g:message code="${lastTimeAbsent ? 'fx.participants.absentLastTime' : 'fx.participants.playedLastTime'}" /></span></span></g:set>
			</g:if>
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
							<g:link controller="player" action="show" id="${player.id}" class="fx-player-link">${player.encodeAsHTML()}</g:link>
							<g:if test="${p.player == request.currentUser}"><span class="fx-me-badge"><g:message code="fx.participants.me" /></span></g:if>
						</span>
						<span class="fx-player-sub">
							<span class="fx-player-status fx-st-${p.statusCode}"><g:message code="participation.status.${p.statusCode}" /></span>
							<span class="fx-fees ${feesOk ? 'is-ok' : 'is-ko'}"><g:if test="${feesOk}"><svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="m8 12 3 3 5-6"/></svg></g:if><g:message code="${feesOk ? 'team.show.membership.feesUpToDate' : 'team.show.membership.feesNotUpToDate'}" /></span>
							<span class="fx-player-count"><span class="fx-player-sep"> · </span><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/></svg><g:message code="fx.participants.count" args="[player.participationCounter ?: 0]" /></span>
							<g:if test="${p.userLog}">
								<%-- A comment left by a manager says who wrote it --%>
								<g:set var="byOther" value="${p.lastUpdater && p.lastUpdater != player.username ? message(code: 'fx.participants.commentBy', args: [p.lastUpdater]) + ' ' : ''}" />
								<span class="fx-player-msg" title="${(byOther + p.userLog).encodeAsHTML()}">${byOther.encodeAsHTML()}« ${p.userLog.encodeAsHTML()} »</span>
							</g:if>
						</span>
						<span class="fx-player-points fx-desk"><g:message code="fx.participants.points" args="[player.votingScoreCounter ?: 0]" /></span>
					</span>
					<%-- Phones: the status in the top right corner of the row (wider screens show it in its own column) --%>
					<span class="fx-player-topstatus"><fx:statusChip code="${p.statusCode}" /></span>
					<%-- Tablets and up: the history, the status and the last update, nothing to unfold (phones show them in the fold below) --%>
					<span class="fx-player-stats fx-desk">
						<span class="fx-player-part">
							<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/></svg>
							<g:message code="fx.participants.count" args="[player.participationCounter ?: 0]" />
						</span>
						<g:if test="${incidents}">
							<span class="fx-history">
								<g:each in="${incidents}" var="incident">
									<g:set var="recent" value="${incident.lastDate && incident.lastDate.time > amnestyTime}" />
									<span class="${incident.css} ${recent ? 'is-recent' : ''}"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${incident.icon}</svg><span><g:message code="${incident.label}" args="${[incident.nbr]}" /></span></span>
								</g:each>
							</span>
						</g:if>
						<%-- Narrow list: "played / absent last time" ends this row (wide, it sits above the status) --%>
						<g:if test="${lastTimeStatus}">
							${lastTimeTag}
						</g:if>
					</span>
					<%-- In one column: played or absent last time, the status, then the last update and the message --%>
					<span class="fx-player-side fx-desk">
						<g:if test="${lastTimeStatus}">
							${lastTimeTag}
						</g:if>
					<span class="fx-player-state">
						<g:if test="${sessionIsManagedByCurrentUser}">
							<select name="statusCode" form="participationStatusForm${p.id}" class="fx-player-status-select fx-st-${p.statusCode}" data-fx-status-select="manager" data-fx-player="${player.encodeAsHTML()}" aria-label="${message(code: 'fx.participants.changeStatus')}" disabled>
								<g:each in="${flexygames.Participation.constrainedProperties.statusCode.inList}" var="status">
									<option value="${status}" ${status == p.statusCode ? 'selected' : ''}><g:message code="participation.status.${status}" /></option>
								</g:each>
							</select>
						</g:if>
						<g:else><fx:statusChip code="${p.statusCode}" /></g:else>
					</span>
					<span class="fx-player-meta">
						<g:if test="${p.lastUpdate}">
							<span class="fx-player-updated">
								<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 12a9 9 0 0 0-15-6.7L3 8M3 3v5h5M3 12a9 9 0 0 0 15 6.7l3-2.7M21 21v-5h-5"/></svg>
								<span>
									<g:if test="${p.lastUpdater}"><g:message code="fx.participants.lastUpdateBy" args="[flexy.humanDate(date: p.lastUpdate.time), p.lastUpdater]" /></g:if>
									<g:else><g:message code="fx.participants.lastUpdate" args="[flexy.humanDate(date: p.lastUpdate.time)]" /></g:else>
								</span>
							</span>
						</g:if>
						<%-- The message left with the status, under the update line that already says who wrote it --%>
						<g:if test="${p.userLog}">
							<span class="fx-player-note" title="${p.userLog.encodeAsHTML()}">« ${p.userLog.encodeAsHTML()} »</span>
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
								<span class="${incident.css} ${recent ? 'is-recent' : ''}"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${incident.icon}</svg><span><g:message code="${incident.label}" args="${[incident.nbr]}" /></span></span>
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
					<g:if test="${lastTimeStatus}">
						${lastTimeTag}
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
		<g:each in="${guests}" var="guest">
			<div class="fx-guest" data-status="GUEST ${guest.statusCode}" id="guest${guest.id}">
				<span class="fx-guest-avatar" aria-hidden="true">${guest.name.substring(0, 1).toUpperCase().encodeAsHTML()}</span>
				<span class="fx-guest-who">
					<span class="fx-guest-name">${guest.name.encodeAsHTML()} <span class="fx-guest-badge"><g:message code="fx.guests.badge" /></span></span>
					<span class="fx-guest-by"><g:message code="fx.guests.invitedBy" args="${[guest.invitedBy.username.encodeAsHTML()]}" /></span>
				</span>
				<span class="fx-guest-state">
					<g:if test="${sessionIsManagedByCurrentUser}">
						<g:form controller="sessions" action="updateGuestStatus" id="${guest.id}" method="post" class="fx-guest-status">
							<select name="statusCode" class="fx-player-status-select fx-st-${guest.statusCode}" data-fx-status-select="guest" aria-label="${message(code: 'fx.guests.changeStatus')}">
								<g:each in="${flexygames.SessionGuest.STATUSES}" var="status">
									<option value="${status}" ${status == guest.statusCode ? 'selected' : ''}><g:message code="participation.status.${status}" /></option>
								</g:each>
							</select>
							<noscript><button type="submit" class="btn btn-default"><g:message code="fx.guests.changeStatus" /></button></noscript>
						</g:form>
					</g:if>
					<g:else><fx:statusChip code="${guest.statusCode}" /></g:else>
				</span>
				<g:if test="${guest.isRemovableBy(request.currentUser) && (!isPast || sessionIsManagedByCurrentUser)}">
					<g:form controller="sessions" action="removeGuest" id="${guest.id}" method="post" class="fx-guest-remove">
						<button type="submit" class="btn btn-default"><g:message code="fx.guests.remove" /></button>
					</g:form>
				</g:if>
			</div>
		</g:each>
		<g:if test="${!isPast && maxPlaces > acceptedNbr}">
			<div class="fx-free" data-status="APPROVED"><g:message code="fx.gauge.free" args="[maxPlaces - acceptedNbr]" /></div>
		</g:if>
		<g:if test="${!sortedParts && !guests}">
			<p class="fx-players-empty"><g:message code="session.show.participants.empty" /></p>
		</g:if>
	</div>

	<g:if test="${canAddGuest}">
		<g:form controller="sessions" action="addGuest" id="${sessionInstance.id}" method="post" class="fx-guest-add">
			<input type="text" name="name" required maxlength="${flexygames.SessionGuest.NAME_MAX_SIZE}" placeholder="${message(code: 'fx.guests.namePlaceholder')}" aria-label="${message(code: 'fx.guests.namePlaceholder')}" />
			<button type="submit" class="btn btn-primary"><g:message code="fx.guests.add" /></button>
		</g:form>
	</g:if>


	<g:if test="${sessionIsManagedByCurrentUser}">
		<%-- The managers' tools fold away; the browser remembers whether they were open --%>
		<details class="fx-manage" open data-fx-remember="manage">
			<g:render template="participantsManagement" />
		</details>
	</g:if>
</section>
