<html>

<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<g:render template="/common/layout" />
</head>

<body>
	<div class="page-header">
		<h1>
			<g:message code="session.list" />
		</h1>
	</div>
	<g:if test="${flash.message}">
		<div class="message">${flash.message}</div>
	</g:if>
	<g:if test="${flash.error}">
		<div class="errors">${flash.error}</div>
	</g:if>

	<%-- To come / past, then the teams, then the session group --%>
		<div class="fx-list-filters">
			<nav class="fx-segmented" aria-label="${message(code: 'fx.sessions.period')}">
				<g:link action="list" params="[period: 'up']" aria-current="${period == 'up' ? 'page' : 'false'}">
					<g:message code="fx.sessions.upcoming" />
				</g:link>
				<g:link action="list" params="[period: 'past']" aria-current="${period == 'past' ? 'page' : 'false'}">
					<g:message code="fx.sessions.past" />
				</g:link>
			</nav>

			<nav class="fx-chips" aria-label="${message(code: 'fx.sessions.teams')}">
				<shiro:user>
					<g:link action="list" params="[team: 'mine']" class="fx-chip-link"
						aria-current="${team == 'mine' ? 'true' : 'false'}">
						<g:message code="fx.sessions.mine" />
					</g:link>
				</shiro:user>
				<g:link action="list" params="[team: 'all']" class="fx-chip-link"
					aria-current="${team == 'all' ? 'true' : 'false'}">
					<g:message code="fx.sessions.all" />
				</g:link>
				<g:each in="${myTeams}" var="t">
					<g:link action="list" params="[team: t.id]" class="fx-chip-link"
						aria-current="${selectedTeam?.id == t.id ? 'true' : 'false'}">${t.name.encodeAsHTML()}</g:link>
				</g:each>
				<g:if test="${selectedTeam && !(selectedTeam in myTeams)}">
					<g:link action="list" params="[team: selectedTeam.id]" class="fx-chip-link" aria-current="true">
						${selectedTeam.name.encodeAsHTML()}</g:link>
				</g:if>
			</nav>

			<g:if test="${groups}">
				<g:form action="list" method="get" class="fx-group-filter">
					<label for="fxGroup">
						<g:message code="fx.sessions.group" />
					</label>
					<select id="fxGroup" name="group" onchange="this.form.submit()">
						<option value="">
							<g:message code="fx.sessions.allGroups" />
						</option>
						<g:each in="${groups}" var="g">
							<option value="${g.id}" ${currentSessionGroup?.id==g.id ? 'selected' : '' }>
								${g.name.encodeAsHTML()}</option>
						</g:each>
					</select>
					<noscript><button type="submit" class="btn">
							<g:message code="fx.sessions.apply" />
						</button></noscript>
				</g:form>
			</g:if>
		</div>

		<g:if test="${sessionInstanceList}">
			<g:render template="/common/sessionCards"
				model="[sessionInstanceList: sessionInstanceList, collapsePast: false, showActions: true]" />
		</g:if>
		<g:else>
			<p class="fx-empty">
				<g:message code="fx.sessions.none" />
			</p>
		</g:else>

		<g:if test="${sessionListSize > params.max}">
			<div class="pagination">
				<g:paginate total="${sessionListSize}" />
			</div>
		</g:if>
</body>

</html>