<%@ page import="flexygames.Session"%>
<html>
<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<meta name="layout" content="modern" />
	<script src="${resource(dir: 'js', file: 'interact-1.2.4.min.js')}" type="text/javascript"></script>
</head>
<body>
	<div class="fx-session-page">
		<g:render template="title" />

		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>

		<g:set var="sessionIsManagedByCurrentUser" value="${sessionInstance.isManagedBy(request.currentUser?.username)}" />

		<g:render template="infos" />

		<nav class="fx-jump" aria-label="${message(code: 'fx.jump.label')}">
			<a href="#fx-tasks"><g:message code="session.show.tasks" /></a>
			<a href="#fx-participants"><g:message code="fx.participants.title" /></a>
			<a href="#fx-compositions"><g:message code="session.show.compositions" /></a>
			<a href="#fx-comments"><g:message code="session.show.comments" /><g:if test="${sessionInstance.comments}"> <span class="fx-jump-count" aria-label="${message(code: 'fx.comments.count', args: [sessionInstance.comments.size()])}">${sessionInstance.comments.size()}</span></g:if></a>
			<a href="#fx-carpool"><g:message code="session.show.carpool" /></a>
			<a href="#fx-scoresheet"><g:message code="session.show.rounds" /></a>
			<a href="#fx-votes"><g:message code="session.show.votes" /></a>
		</nav>

		<%-- Phones: one column in reading order. Desktop: the compositions and the comments go in the side column --%>
		<div class="fx-layout fx-session-layout">
			<div><g:render template="myStatus" /></div>
			<div id="fx-tasks" class="fx-anchor"><g:render template="tasks" /></div>
			<div><g:render template="participants" /></div>
			<div class="fx-session-side">
				<div id="fx-compositions" class="fx-anchor"><g:render template="compositions" /></div>
				<div id="fx-comments" class="fx-anchor"><g:render template="comments" /></div>
			</div>
			<%-- The carpool tables need the width of the main column --%>
			<div id="fx-carpool" class="fx-anchor"><g:render template="carpool" /></div>
			<%-- Match sheet then votes, in the main column under the carpool --%>
			<div class="fx-session-bottom">
				<div id="fx-scoresheet" class="fx-anchor"><g:render template="scoresheet" /></div>
				<div id="fx-votes" class="fx-anchor"><g:render template="votes" /></div>
			</div>
		</div>

		<g:render template="/common/backLinks" />
	</div>
</body>
</html>
