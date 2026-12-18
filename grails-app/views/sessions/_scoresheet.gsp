<%-- Scoresheet of a past session: one card per set. Creating a set copies the first line-up (players and team names).
	Team A is filled for an official match; team B, the opponent, stays empty. Managers drag players between the two
	teams and add a goal or a point per player or per team. --%>
	<g:if test="${sessionInstance.date.time < System.currentTimeMillis()}">
		<g:set var="goal" value="${sessionInstance.type?.countsGoals()}" />
		<g:set var="guestNames"
			value="${sessionInstance.participations.findAll { it.player.guest }.collectEntries { [(it.player.id): it.playerName()] }}" />
		<section class="fx-card fx-sheet-card" data-fx-fold>
			<div class="fx-section-head">
				<h2>
					<g:message code="session.show.rounds" />
				</h2>
				<g:if test="${sessionIsManagedByCurrentUser}">
					<g:form controller="manager" action="addRound" method="post" class="fx-sheet-add">
						<g:hiddenField name="id" value="${sessionInstance.id}" />
						<button type="submit" class="btn btn-primary fx-btn-small">
							<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor"
								stroke-width="2.4" stroke-linecap="round" aria-hidden="true">
								<path d="M12 5v14M5 12h14" />
							</svg>
							<g:message code="management.rounds.addNewRound" />
						</button>
					</g:form>
				</g:if>
			</div>

			<g:if test="${!sessionInstance.rounds}">
				<p class="fx-hint">
					<g:message code="session.show.rounds.noRound" />
				</p>
				<g:if test="${sessionIsManagedByCurrentUser}">
					<p class="fx-hint">
						<g:message code="fx.sheet.createHint" />
					</p>
				</g:if>
			</g:if>

			<div class="fx-sheet-list">
				<g:each in="${sessionInstance.rounds}" var="round" status="i">
					<g:set var="scoreA" value="${round.getActionsByTeam(true).size()}" />
					<g:set var="scoreB" value="${round.getActionsByTeam(false).size()}" />
					<g:set var="scores" value="${round.playerScores}" />
					<g:set var="teamAPlayers"
						value="${(round.playersForTeamA ?: []).toList().sort { (guestNames[it.id] ?: it.username).toLowerCase() }}" />
					<g:set var="teamBPlayers"
						value="${(round.playersForTeamB ?: []).toList().sort { (guestNames[it.id] ?: it.username).toLowerCase() }}" />
					<g:set var="onSheet" value="${(round.playersForTeamA ?: []) + (round.playersForTeamB ?: [])}" />
					<g:set var="benchPlayers"
						value="${(sessionInstance.approvedParticipants ?: []).findAll { !(it in onSheet) }.sort { (guestNames[it.id] ?: it.username).toLowerCase() }}" />
					<g:set var="teamALabel" value="${round.teamAName?.trim() ?: message(code: 'fx.sheet.teamA')}" />
					<g:set var="teamBLabel" value="${round.teamBName?.trim() ?: message(code: 'fx.sheet.teamB')}" />
					<g:set var="aheadA" value="${scoreA > scoreB}" />
					<g:set var="aheadB" value="${scoreB > scoreA}" />
					<article class="fx-round" data-fx-sheet id="fx-sheet-${round.id}">
						<g:form controller="manager" action="updateRound" method="post" class="fx-sheet-form">
							<g:hiddenField name="id" value="${round.id}" />
							<input type="hidden" name="data" value="" />
							<header class="fx-sheet-head">
								<div class="fx-sheet-title">
									<h3>
										<g:message code="round" /> ${i + 1}
									</h3>
								</div>
								<g:if test="${sessionIsManagedByCurrentUser}">
									<button type="button" class="btn fx-btn-small" data-fx-sheet-edit>
										<g:message code="fx.compo.edit" />
									</button>
								</g:if>
							</header>
							<p class="fx-sheet-help fx-hint">
								<g:message code="${goal ? 'fx.sheet.helpGoal' : 'fx.sheet.helpPoint'}" />
							</p>
							<div class="fx-sheet-body">
								<div class="fx-sheet-teams">
									<g:render template="sheetTeam"
										model="[side: 'a', storedName: round.teamAName, defaultLabel: teamALabel, players: teamAPlayers, scores: scores, unattributed: round.unattributedFor(true), total: scoreA, ahead: aheadA, behind: aheadB, goal: goal, guestNames: guestNames, managed: sessionIsManagedByCurrentUser]" />
									<g:render template="sheetTeam"
										model="[side: 'b', storedName: round.teamBName, defaultLabel: teamBLabel, players: teamBPlayers, scores: scores, unattributed: round.unattributedFor(false), total: scoreB, ahead: aheadB, behind: aheadA, goal: goal, guestNames: guestNames, managed: sessionIsManagedByCurrentUser]" />
								</div>
								<div class="fx-sheet-bench ${benchPlayers ? '' : 'is-empty'}">
									<h4>
										<g:message code="fx.sheet.bench" /> <span
											class="fx-tab-count">${benchPlayers.size()}</span>
									</h4>
									<ul class="fx-sheet-players" data-fx-zone="none">
										<g:each in="${benchPlayers}" var="player">
											<g:render template="sheetPlayer"
												model="[player: player, score: scores[player.id] ?: 0, label: guestNames[player.id], goal: goal]" />
										</g:each>
									</ul>
								</div>
							</div>
							<g:if test="${sessionIsManagedByCurrentUser}">
								<div class="fx-sheet-actions">
									<button type="submit" class="btn btn-primary">
										<g:message code="save" />
									</button>
									<button type="button" class="btn" data-fx-sheet-cancel>
										<g:message code="cancel" />
									</button>
								</div>
							</g:if>
						</g:form>
						<g:if test="${sessionIsManagedByCurrentUser}">
							<div class="fx-sheet-tools">
								<g:form controller="manager" action="duplicateRound" method="post">
									<g:hiddenField name="id" value="${round.id}" />
									<button type="submit" class="btn fx-btn-small">
										<g:message code="fx.sheet.duplicate" />
									</button>
								</g:form>
								<g:form controller="manager" action="deleteRound" method="post"
									data-fx-confirm="${message(code: 'fx.sheet.deleteConfirm')}">
									<g:hiddenField name="id" value="${round.id}" />
									<button type="submit" class="fx-link-danger">
										<g:message code="fx.sheet.delete" />
									</button>
								</g:form>
							</div>
						</g:if>
					</article>
				</g:each>
			</div>
		</section>
	</g:if>