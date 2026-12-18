<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<title>${fieldValue(bean: playerInstance, field: "username")}</title>
	</head>

	<body>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>

		<section class="fx-card fx-profile-hero">
			<div class="fx-profile-id">
				<img class="fx-profile-avatar" src="${resource(dir: 'images/user', file: playerInstance.avatarName)}"
					alt="" />
				<div class="fx-team-id-text">
					<h1>${fieldValue(bean: playerInstance, field: "username")}</h1>
					<p class="fx-hint">
						<g:message code="registrationDate" default="Registration Date" /> :
						<g:formatDate date="${playerInstance?.registrationDate}" format="dd/MM/yyyy" />
						<g:if test="${playerInstance.lastLogin != null}">
							<br />
							<g:message code="lastLogin" default="Last Login" /> :
							<flexy:humanDate date="${playerInstance.lastLogin.time}" />
						</g:if>
					</p>
				</div>
			</div>
			<dl class="fx-stats">
				<div>
					<dt>
						<g:message code="player.stats.partCounter" />
					</dt>
					<dd>${playerInstance.participationCounter ?: 0}</dd>
				</div>
				<div>
					<dt>
						<g:message code="player.stats.votingScoreCounter" />
					</dt>
					<dd>${playerInstance.votingScoreCounter ?: 0}</dd>
				</div>
				<div>
					<dt>
						<g:message code="player.stats.commentCounter" />
					</dt>
					<dd>${playerInstance.commentCounter ?: 0}</dd>
				</div>
			</dl>
			<div class="fx-profile-actions">
				<g:link action="stats" id="${playerInstance.id}" class="btn">
					<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"
						stroke-linecap="round" aria-hidden="true">
						<path d="M4 20V10M10 20V4M16 20v-7M22 20H2" />
					</svg>
					<g:message code="player.show.viewPlayerStats" />
				</g:link>
			</div>
		</section>

		<div class="fx-profile-grid">
			<section class="fx-card">
				<h2 class="fx-card-title">
					<g:message code="informations" />
				</h2>
				<g:render template="/player/profile" />
			</section>
			<section class="fx-card">
				<h2 class="fx-card-title">
					<g:message code="skills" />
				</h2>
				<g:if test="${playerInstance.skills.size() > 0}">
					<div class="fx-member-tags">
						<g:each in="${playerInstance.skills}" var="s"><span class="fx-tag">${s?.encodeAsHTML()}</span>
						</g:each>
					</div>
				</g:if>
				<g:else>
					<p class="fx-hint">
						<g:message code="player.show.noSkills" />
					</p>
				</g:else>
				<h2 class="fx-card-title fx-card-title--next">
					<g:message code="teams" />
				</h2>
				<g:render template="memberships" />
			</section>
		</div>

		<section class="fx-card">
			<h2 class="fx-card-title">
				<g:message code="player.show.activity" />
			</h2>
			<g:if test="${userParticipations.size() > 0}">
				<g:render template="/player/activity" model="['userParticipations': userParticipations]" />
			</g:if>
			<g:else>
				<p class="fx-hint">
					<g:message code="player.show.noParticipations" />
				</p>
			</g:else>
			<g:if test="${activityTotal > (params.int('max') ?: 10)}">
				<div class="pagination">
					<g:paginate total="${activityTotal}" id="${playerInstance.id}" />
				</div>
			</g:if>
		</section>
	</body>

	</html>