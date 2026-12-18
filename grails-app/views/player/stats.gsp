<%@ page import="flexygames.User; flexygames.Participation" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<g:set var="entityName" value="${message(code: 'player.label', default: 'userStats.player')}" />
	</head>

	<body>
		<div class="page-header">
			<h1>
				<g:message code="player.stats.title" />
				<g:link action="show" id="${userStats.player.id}">${userStats.player}</g:link>
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>

		<h2>
			<g:message code="player.stats.title.global" />
		</h2>
		<g:set var="statusTiles" value="${[
			['player.stats.partCounter.present', Participation.Status.DONE_GOOD],
			['player.stats.partCounter.absent', Participation.Status.UNDONE],
			['player.stats.partCounter.late', Participation.Status.DONE_LATE],
			['player.stats.partCounter.gateCrashed', Participation.Status.DONE_BAD],
			['player.stats.partCounter.refused', Participation.Status.REMOVED],
			['player.stats.partCounter.waitingList', Participation.Status.WAITING_LIST],
			['player.stats.partCounter.pending', Participation.Status.REQUESTED]
	]}" />
		<div class="stat-tiles">
			<g:each in="${statusTiles}" var="tile">
				<div class="stat-tile">
					<strong>${userStats.participationCountByStatus[tile[1].code]}</strong>
					<span><span class="fx-dot" data-status="${tile[1].code}"></span>
						<g:message code="${tile[0]}" />
					</span>
				</div>
			</g:each>
			<div class="stat-tile">
				<strong>${userStats.player.votingScoreCounter ?: 0}</strong>
				<span>
					<g:message code="player.stats.votingScoreCounter" />
				</span>
			</div>
			<div class="stat-tile">
				<strong>${userStats.player.voteCounter ?: 0}</strong>
				<span>
					<g:message code="player.stats.sentVotes" />
				</span>
			</div>
			<div class="stat-tile">
				<strong>${userStats.requestedCarpools}</strong>
				<span>
					<g:message code="player.stats.requestedCarpools" />
				</span>
			</div>
			<div class="stat-tile">
				<strong>${userStats.approvedCarpools}</strong>
				<span>
					<g:message code="player.stats.approvedCarpools" />
				</span>
			</div>
		</div>

		<section class="fx-stats-section">
			<h2>
				<g:message code="player.stats.title.bySessionGroup" />
			</h2>
			<g:set var="totalParts" value="${0}" />
			<g:set var="totalActions" value="${0}" />
			<g:set var="totalRounds" value="${0}" />
			<g:set var="totalWins" value="${0}" />
			<g:set var="totalDraws" value="${0}" />
			<g:set var="totalDefeats" value="${0}" />
			<g:set var="totalVotes" value="${0}" />
			<%-- One card per group (formerly one table row), the whole card opens the group's stats --%>
				<ul class="fx-group-stats">
					<g:each in="${userStats.sessionGroups}" var="group">
						<g:set var="actions" value="${group.actions}" />
						<g:set var="rounds" value="${group.rounds}" />
						<g:set var="wins" value="${group.wins}" />
						<g:set var="draws" value="${group.draws}" />
						<g:set var="defeats" value="${group.defeats}" />
						<g:set var="votingScore" value="${group.votingScore}" />
						<g:set var="totalActions" value="${totalActions + actions}" />
						<g:set var="totalRounds" value="${totalRounds + rounds}" />
						<g:set var="totalWins" value="${totalWins + wins}" />
						<g:set var="totalDraws" value="${totalDraws + draws}" />
						<g:set var="totalDefeats" value="${totalDefeats + defeats}" />
						<g:set var="totalVotes" value="${totalVotes + votingScore}" />
						<g:set var="parts" value="${group.effectiveParticipations}" />
						<g:if test="${parts > 0}">
							<g:set var="totalParts" value="${totalParts + parts}" />
							<g:set var="played" value="${wins + draws + defeats}" />
							<g:set var="team" value="${group.firstDefaultTeam}" />
							<li class="fx-group-stat fx-linkcard">
								<div class="fx-group-stat-head">
									<flexy:teamLogo team="${team}" />
									<span class="fx-group-stat-text">
										<g:link action="stats" id="${userStats.player.id}" params="[groupId: group.id]"
											class="fx-stretch fx-group-stat-name">${group.name}</g:link>
										<g:link controller="teams" action="show" id="${team.id}"
											class="fx-hint fx-group-stat-team">${team}</g:link>
									</span>
								</div>
								<dl class="fx-stat-grid">
									<div>
										<dt>
											<g:message code="sessions" />
										</dt>
										<dd>${parts}</dd>
									</div>
									<div>
										<dt>
											<g:message code="rounds" />
										</dt>
										<dd>${played}</dd>
									</div>
									<div class="${(wins) ? 'is-win' : ''}">
										<dt>
											<g:message code="wins" />
										</dt>
										<dd>${wins}<g:if test="${played > 0}"> <small>${Math.round(100 * wins /
													played)}%</small></g:if>
										</dd>
									</div>
									<div class="${(draws) ? 'is-draw' : ''}">
										<dt>
											<g:message code="draws" />
										</dt>
										<dd>${draws}<g:if test="${played > 0}"> <small>${Math.round(100 * draws /
													played)}%</small></g:if>
										</dd>
									</div>
									<div class="${(defeats) ? 'is-loss' : ''}">
										<dt>
											<g:message code="defeats" />
										</dt>
										<dd>${defeats}<g:if test="${played > 0}"> <small>${Math.round(100 * defeats /
													played)}%</small></g:if>
										</dd>
									</div>
									<div>
										<dt>
											<g:message code="actions" />
										</dt>
										<dd>${actions}</dd>
									</div>
									<div>
										<dt>
											<g:message code="fx.stats.actionsBySession" />
										</dt>
										<dd>
											<g:formatNumber number="${actions / parts}" type="number"
												maxFractionDigits="2" />
										</dd>
									</div>
									<div>
										<dt>
											<g:message code="fx.stats.actionsByRound" />
										</dt>
										<dd>
											<g:if test="${rounds > 0}">
												<g:formatNumber number="${actions / rounds}" type="number"
													maxFractionDigits="2" />
											</g:if>
											<g:else>0</g:else>
										</dd>
									</div>
									<div>
										<dt>
											<g:message code="votes" />
										</dt>
										<dd>${votingScore}</dd>
									</div>
								</dl>
							</li>
						</g:if>
					</g:each>
				</ul>
				<g:if test="${totalParts == 0}">
					<p class="fx-empty">
						<g:message code="fx.stats.none" />
					</p>
				</g:if>
				<g:else>
					<div class="fx-group-stat is-total">
						<div class="fx-group-stat-head"><strong class="fx-group-stat-name">
								<g:message code="total" />
							</strong></div>
						<dl class="fx-stat-grid">
							<div>
								<dt>
									<g:message code="sessions" />
								</dt>
								<dd>${totalParts}</dd>
							</div>
							<div>
								<dt>
									<g:message code="rounds" />
								</dt>
								<dd>${totalRounds}</dd>
							</div>
							<div class="${(totalWins) ? 'is-win' : ''}">
								<dt>
									<g:message code="wins" />
								</dt>
								<dd>${totalWins}</dd>
							</div>
							<div class="${(totalDraws) ? 'is-draw' : ''}">
								<dt>
									<g:message code="draws" />
								</dt>
								<dd>${totalDraws}</dd>
							</div>
							<div class="${(totalDefeats) ? 'is-loss' : ''}">
								<dt>
									<g:message code="defeats" />
								</dt>
								<dd>${totalDefeats}</dd>
							</div>
							<div>
								<dt>
									<g:message code="actions" />
								</dt>
								<dd>${userStats.player.actions.size()}</dd>
							</div>
							<div>
								<dt>
									<g:message code="fx.stats.actionsBySession" />
								</dt>
								<dd>
									<g:formatNumber number="${totalActions / totalParts}" type="number"
										maxFractionDigits="2" />
								</dd>
							</div>
							<div>
								<dt>
									<g:message code="fx.stats.actionsByRound" />
								</dt>
								<dd>
									<g:if test="${totalRounds > 0}">
										<g:formatNumber number="${totalActions / totalRounds}" type="number"
											maxFractionDigits="2" />
									</g:if>
									<g:else>0</g:else>
								</dd>
							</div>
							<div>
								<dt>
									<g:message code="votes" />
								</dt>
								<dd>${totalVotes}</dd>
							</div>
						</dl>
					</div>
				</g:else>
		</section>
	</body>

	</html>