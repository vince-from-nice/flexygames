<%@ page import="flexygames.Session"%>
<html>
<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<meta name="layout" content="modern" />
	<script src="${resource(dir: 'js', file: 'interact-1.2.4.min.js')}" type="text/javascript"></script>
	<script src="${resource(dir: 'js', file: 'ajax-forms.js')}?v=${fx.fileVersion(path: '/js/ajax-forms.js')}" defer></script>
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
		<g:set var="sessionIsPast" value="${sessionInstance.date < new Date()}" />

		<g:render template="infos" />

		<nav class="fx-jump" aria-label="${message(code: 'fx.jump.label')}">
			<a href="#fx-tasks"><g:message code="session.show.tasks" /></a>
			<a href="#fx-participants"><g:message code="fx.participants.title" /></a>
			<g:if test="${sessionIsPast}">
				<a href="#fx-scoresheet"><g:message code="session.show.rounds" /></a>
				<a href="#fx-votes"><g:message code="session.show.votes" /></a>
			</g:if>
			<a href="#fx-compositions"><g:message code="session.show.compositions" /></a>
			<a href="#fx-comments"><g:message code="session.show.comments" /><g:if test="${sessionInstance.comments}"> <span class="fx-jump-count" aria-label="${message(code: 'fx.comments.count', args: [sessionInstance.comments.size()])}">(${sessionInstance.comments.size()})</span></g:if></a>
			<a href="#fx-carpool"><g:message code="session.show.carpool" /></a>
		</nav>

		<%-- Phones: one column in reading order. Desktop: past match sheet/votes, then compositions and comments, in the side column --%>
		<div class="fx-layout fx-session-layout">
			<div><g:render template="myStatus" /></div>
			<div id="fx-tasks" class="fx-anchor"><g:render template="tasks" /></div>
			<div><g:render template="participants" /></div>
			<div class="fx-session-side">
				<g:if test="${sessionIsPast}">
					<div id="fx-scoresheet" class="fx-anchor" data-fx-ajax=""><g:render template="scoresheet" /></div>
					<div id="fx-votes" class="fx-anchor"><g:render template="votes" /></div>
				</g:if>
				<%-- data-fx-ajax: their forms are sent without reloading the page; the jump menu follows the comment count --%>
				<div id="fx-compositions" class="fx-anchor" data-fx-ajax=""><g:render template="compositions" /></div>
				<div id="fx-comments" class="fx-anchor" data-fx-ajax="nav.fx-jump"><g:render template="comments" /></div>
			</div>
			<%-- The carpool tables need the width of the main column --%>
			<div id="fx-carpool" class="fx-anchor"><g:render template="carpool" /></div>
		</div>

		<g:render template="/common/backLinks" />
	</div>
</body>
</html>
