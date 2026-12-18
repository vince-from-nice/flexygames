<%@ page import="flexygames.Team" %>
	<g:set var="teamIsManagedByCurrentUser" value="${teamInstance.isManagedBy(request.currentUser?.username)}" />
	<g:set var="currentUserIsMember"
		value="${request.currentUser && teamInstance.members.any { it?.id == request.currentUser.id }}" />
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
	</head>

	<body>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>

		<section class="fx-card fx-team-hero">
			<div class="fx-team-id">
				<flexy:teamLogo team="${teamInstance}" size="large" />
				<div class="fx-team-id-text">
					<h1>${teamInstance.encodeAsHTML()}</h1>
					<p class="fx-team-meta">
						<g:if test="${teamInstance.city}"><span>${fieldValue(bean: teamInstance, field: "city")}</span>
						</g:if>
						<g:if test="${teamInstance.webUrl}">
							<g:link url="${teamInstance.webUrl}">${fieldValue(bean: teamInstance, field: "webUrl")}
							</g:link>
						</g:if>
						<g:if test="${currentUserIsMember}"><span class="fx-badge">
								<g:message code="fx.team.member" />
							</span></g:if>
					</p>
					<p class="fx-hint">
						<g:message code="managers" default="Manager(s)" /> :
						<g:each in="${teamInstance.managers}" var="m" status="i">${i > 0 ? ', ' : ''}<g:link
								controller="player" action="show" id="${m.id}">${m?.encodeAsHTML()}</g:link>
						</g:each>
					</p>
				</div>
			</div>

			<dl class="fx-stats">
				<div>
					<dt>
						<g:message code="team.stats.totalOfMembers" />
					</dt>
					<dd>${teamInstance.members.size()}</dd>
				</div>
				<div>
					<dt>
						<g:message code="team.stats.totalOfSessions" />
					</dt>
					<dd>${teamInstance.countSessions()}</dd>
				</div>
				<div>
					<dt>
						<g:message code="team.stats.totalOfEffectiveSessions" />
					</dt>
					<dd>${teamInstance.countAllEffectiveSessions()}</dd>
				</div>
				<div>
					<dt>
						<g:message code="team.stats.totalOfEffectiveParticipations" />
					</dt>
					<dd>${teamInstance.countAllEffectiveParticipations()}</dd>
				</div>
			</dl>

			<g:if test="${teamIsManagedByCurrentUser}">
				<details class="fx-team-logo-edit">
					<summary class="btn fx-btn-small">
						<g:message code="fx.team.changeLogo" />
					</summary>
					<g:form controller="fileUpload" action="process" method="post" enctype="multipart/form-data"
						class="fx-form">
						<g:hiddenField name="uploadType" value="teamLogo" />
						<g:hiddenField name="id" value="${teamInstance.id}" />
						<g:hiddenField name="errorAction" value="changeTeamLogoError" />
						<g:hiddenField name="errorController" value="manager" />
						<g:hiddenField name="successAction" value="changeTeamLogoSuccess" />
						<g:hiddenField name="successController" value="manager" />
						<div class="fx-field">
							<label for="teamLogoFile">
								<g:message code="team.show.uploadLogo" />
							</label>
							<input type="file" id="teamLogoFile" name="file" accept="image/jpeg,image/png,image/gif" />
						</div>
						<button type="submit" name="submit" class="btn btn-primary">
							<g:message code="default.button.upload.label" default="Upload" />
						</button>
					</g:form>
				</details>
			</g:if>
		</section>

		<nav class="fx-tabs fx-tabs--page" aria-label="${teamInstance.encodeAsHTML()}">
			<g:each
				in="${[['blog', 'blog'], ['training', 'trainings'], ['competition', 'competitions'], ['social', 'socialEvents'], ['members', 'members'], ['ranking', 'rankings']]}"
				var="tab">
				<g:link action="show" id="${teamInstance.id}" params="[mode: tab[0]]" class="fx-tab"
					aria-current="${params.mode == tab[0] ? 'page' : 'false'}">
					<g:message code="${tab[1]}" />
					<g:if test="${tab[0] == 'members'}"><span
							class="fx-tab-count">(${teamInstance.members.size()})</span></g:if>
				</g:link>
			</g:each>
		</nav>

		<div class="fx-team-panel">
			<g:if test="${params.mode=='blog'}">
				<g:render template="showBlog" />
			</g:if>
			<g:if test="${params.mode=='competition' || params.mode=='training' || params.mode=='social'}">
				<g:render template="showSessions" />
			</g:if>
			<g:if test="${params.mode=='members'}">
				<g:render template="showMembers" />
			</g:if>
			<g:if test="${params.mode=='ranking'}">
				<g:render template="showRanking" />
			</g:if>
		</div>

		<g:render template="/common/backLinks" />
	</body>

	</html>