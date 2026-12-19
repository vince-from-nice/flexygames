<html>
<head>
	<g:render template="/common/layout" />
</head>
<body>
	<div class="page-header">
		<h1><g:message code="statistics.title" /></h1>
	</div>

	<h2><g:message code="statistics.global.title" /></h2>
	<div class="stat-tiles">
		<g:each in="${[
				['statistics.global.playerNbr', flexygames.User.countRegistered()],
				['statistics.global.teamNbr', flexygames.Team.count()],
				['statistics.global.sessionNbr', flexygames.Session.count()],
				['statistics.global.invitationNbr', flexygames.Participation.count()],
				['statistics.global.participationNbr', flexygames.Participation.getAllEffectiveCount()],
				['statistics.global.roundNbr', flexygames.SessionRound.count()],
				['statistics.global.actionNbr', flexygames.GameAction.count()],
				['statistics.global.voteNbr', flexygames.Vote.count()],
				['statistics.global.commentNbr', flexygames.SessionComment.count()],
				['statistics.global.compositionNbr', flexygames.Composition.count()],
				['statistics.global.carpoolRequestNbr', flexygames.CarpoolRequest.count()],
				['statistics.global.carpoolProposalNbr', flexygames.CarpoolProposal.count()]]}" var="counter">
			<div class="stat-tile">
				<strong><flexy:number value="${counter[1]}" /></strong>
				<span><g:message code="${counter[0]}" /></span>
			</div>
		</g:each>
	</div>

	<div class="chart-grid">
		<div class="chart-col">
			<section class="card">
				<h2><g:message code="statistics.teams.title" /></h2>
				<g:form name="teamsForm" controller="teams" action="show" method="get" class="stacked-form">
					<g:hiddenField name="mode" value="ranking"/>
					<label for="teamId"><g:message code="statistics.teams.select" /></label>
					<g:select id="teamId" name="id" from="${flexygames.Team.list(sort: 'name')}" optionKey="id" onChange="document.getElementById('teamsForm').submit();" noSelection="['':'']"/>
				</g:form>
			</section>
			<g:render template="barChart" model="[title: message(code: 'statistics.global.teams'), items: teams]" />
			<g:render template="barChart" model="[title: message(code: 'statistics.global.sessions'), items: groups]" />
		</div>
		<div class="chart-col">
			<section class="card">
				<h2><g:message code="statistics.users.title" /></h2>
				<div class="fx-player-search"
					data-search-url="${createLink(controller: 'player', action: 'search')}"
					data-open-url="${createLink(controller: 'player', action: 'stats')}"
					data-empty="${message(code: 'statistics.users.none').encodeAsHTML()}">
					<label for="userSearch"><g:message code="statistics.users.select" /></label>
					<input type="search" id="userSearch" class="fx-player-search-input" autocomplete="off" autocapitalize="none" spellcheck="false"
						placeholder="${message(code: 'statistics.users.placeholder').encodeAsHTML()}"
						role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="userSearchList" />
					<ul id="userSearchList" class="fx-player-search-list" role="listbox" hidden></ul>
				</div>
			</section>
			<g:render template="barChart" model="[title: message(code: 'statistics.global.participants'), items: participants]" />
			<g:render template="barChart" model="[title: message(code: 'statistics.global.posters'), items: posters]" />
		</div>
	</div>
</body>
</html>
