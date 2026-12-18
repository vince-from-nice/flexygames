<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<g:set var="entityName" value="${message(code: 'player.label', default: 'Player')}" />
	</head>

	<body>
		<p class="breadcrumb">
			<g:link action="stats" id="${playerInstance.id}">&larr;
				<g:message code="player.stats.title.bySession.backToGlobalStats" />
			</g:link>
		</p>
		<div class="page-header">
			<h1>
				<g:message code="player.stats.title" />
				<g:link action="show" id="${playerInstance.id}">${playerInstance}</g:link>
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<section class="fx-stats-section">
			<h2>
				<g:message code="player.stats.title.forSessionGroup" args="[group]" />
			</h2>
			<g:if test="${userParticipations.size() > 0}">
				<div class="fx-group-stat is-total">
					<div class="fx-group-stat-head"><strong class="fx-group-stat-name">
							<g:message code="total" />
						</strong></div>
					<g:set var="wins" value="${userParticipations.sum { it.wins.size() }}" />
					<g:set var="draws" value="${userParticipations.sum { it.draws.size() }}" />
					<g:set var="defeats" value="${userParticipations.sum { it.defeats.size() }}" />
					<dl class="fx-stat-grid">
						<div>
							<dt>
								<g:message code="sessions" />
							</dt>
							<dd>${userParticipations.size()}</dd>
						</div>
						<div class="${wins ? 'is-win' : ''}">
							<dt>
								<g:message code="wins" />
							</dt>
							<dd>${wins}</dd>
						</div>
						<div>
							<dt>
								<g:message code="draws" />
							</dt>
							<dd>${draws}</dd>
						</div>
						<div class="${defeats ? 'is-loss' : ''}">
							<dt>
								<g:message code="defeats" />
							</dt>
							<dd>${defeats}</dd>
						</div>
						<div>
							<dt>
								<g:message code="actions" />
							</dt>
							<dd>${userParticipations.sum { it.actionScore ?: 0 }}</dd>
						</div>
						<div>
							<dt>
								<g:message code="votes" />
							</dt>
							<dd>${userParticipations.sum { it.votingScore ?: 0 }}</dd>
						</div>
					</dl>
				</div>
				<g:render template="/player/activity" model="[userParticipations: userParticipations]" />
			</g:if>
			<g:else>
				<p class="fx-empty">
					<g:message code="player.show.noParticipations" />
				</p>
			</g:else>
		</section>
	</body>

	</html>