<%-- A player's participations as cards: date, team, group, status and the scores of the session. Model: userParticipations --%>
<ul class="fx-activity">
	<g:each in="${userParticipations}" var="part">
		<g:set var="team" value="${part.session.group.defaultTeams ? part.session.group.defaultTeams.first() : null}" />
		<g:set var="wins" value="${part.wins.size()}" />
		<g:set var="draws" value="${part.draws.size()}" />
		<g:set var="defeats" value="${part.defeats.size()}" />
		<g:set var="actionScore" value="${part.actionScore}" />
		<g:set var="votingScore" value="${part.votingScore}" />
		<li class="fx-activity-item fx-linkcard">
			<div class="fx-session-time">
				<strong><g:formatDate date="${part.session.date}" format="dd/MM" /></strong>
				<span class="fx-activity-year"><g:formatDate date="${part.session.date}" format="yyyy" /></span>
			</div>
			<div class="fx-activity-main">
				<div class="fx-activity-title">
					<g:link controller="sessions" action="show" id="${part.session.id}" class="fx-stretch">${part.session.group.encodeAsHTML()}</g:link>
					<fx:statusChip code="${part.statusCode}" />
				</div>
				<div class="fx-session-meta">
					<g:if test="${team}"><g:link controller="teams" action="show" id="${team.id}">${team.encodeAsHTML()}</g:link></g:if>
					<g:link controller="sessions" action="list" params="${['filteredSessionGroup': part.session.group.id]}"><g:message code="fx.player.groupSessions" /></g:link>
				</div>
				<g:if test="${wins || draws || defeats || actionScore || votingScore}">
					<p class="fx-activity-scores">
						<g:if test="${wins}"><span class="is-win"><b>${wins}</b> <g:message code="wins" /></span></g:if>
						<g:if test="${draws}"><span><b>${draws}</b> <g:message code="draws" /></span></g:if>
						<g:if test="${defeats}"><span class="is-loss"><b>${defeats}</b> <g:message code="defeats" /></span></g:if>
						<g:if test="${actionScore}"><span><b>${actionScore}</b> <g:message code="actions" /></span></g:if>
						<g:if test="${votingScore}"><span class="${votingScore > 0 ? 'is-win' : 'is-loss'}"><g:message code="votes" /> <b>${votingScore > 0 ? '+' : ''}${votingScore}</b></span></g:if>
					</p>
				</g:if>
			</div>
		</li>
	</g:each>
</ul>
