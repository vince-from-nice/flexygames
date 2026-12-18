<%-- A player's participations, one column each: date, team logo, session group (and its results), status. --%>
	<ul class="fx-activity">
		<g:each in="${userParticipations}" var="part">
			<g:set var="team"
				value="${part.session.group.defaultTeams ? part.session.group.defaultTeams.first() : null}" />
			<g:set var="wins" value="${part.wins.size()}" />
			<g:set var="draws" value="${part.draws.size()}" />
			<g:set var="defeats" value="${part.defeats.size()}" />
			<g:set var="votingScore" value="${part.votingScore ?: 0}" />
			<li class="fx-activity-item fx-linkcard">
				<span class="fx-activity-date">
					<g:formatDate date="${part.session.date}" format="dd/MM/yyyy" />
				</span>
				<span class="fx-activity-logo">
					<g:if test="${team}">
						<g:link controller="teams" action="show" id="${team.id}" title="${team.encodeAsHTML()}">
							<flexy:teamLogo team="${team}" />
						</g:link>
					</g:if>
				</span>
				<div class="fx-activity-main">
					<g:link controller="sessions" action="show" id="${part.session.id}"
						class="fx-stretch fx-activity-group">${part.session.group.encodeAsHTML()}</g:link>
					<g:if test="${wins || draws || defeats || votingScore}">
						<p class="fx-activity-scores">
							<g:if test="${wins}"><span class="is-win"><b>${wins}</b>
									<g:message code="wins" />
								</span></g:if>
							<g:if test="${draws}"><span><b>${draws}</b>
									<g:message code="draws" />
								</span></g:if>
							<g:if test="${defeats}"><span class="is-loss"><b>${defeats}</b>
									<g:message code="defeats" />
								</span></g:if>
							<g:if test="${votingScore}"><span class="${votingScore > 0 ? 'is-win' : 'is-loss'}">
									<g:message code="votes" /> <b>${votingScore > 0 ? '+' : ''}${votingScore}</b>
								</span></g:if>
						</p>
					</g:if>
				</div>
				<span class="fx-activity-status">
					<fx:statusChip code="${part.statusCode}" />
				</span>
			</li>
		</g:each>
	</ul>