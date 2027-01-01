<%@ page import="flexygames.Session"%>
<html>
<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<script src="${resource(dir: 'js', file: 'session.js')}?v=${flexy.fileVersion(path: '/js/session.js')}" defer></script>
	<g:if test="${!sessionInstance.group.social}">
		<%-- interact.js 1.2.4, pinned: the carpool drag and drop still uses that API. --%>
		<script src="https://cdnjs.cloudflare.com/ajax/libs/interact.js/1.2.4/interact.min.js"
			integrity="sha384-hpTaGpPqJ0cCaECcQVGmZYO9M6sW/jl8AJLfeHkznL0ghbrQbMFk/kj4T5G6n92s"
			crossorigin="anonymous"></script>
	</g:if>
	<script src="${resource(dir: 'js', file: 'carpool.js')}?v=${flexy.fileVersion(path: '/js/carpool.js')}" defer></script>
	<script src="${resource(dir: 'js', file: 'ajax-forms.js')}?v=${flexy.fileVersion(path: '/js/ajax-forms.js')}" defer></script>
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
		<g:set var="isSocial" value="${sessionInstance.group.social == true}" />

		<g:render template="infos" />

		<g:set var="carpoolCount" value="${(sessionInstance.carpoolProposals?.size() ?: 0) + (sessionInstance.carpoolRequests?.size() ?: 0)}" />
		<nav class="fx-jump" aria-label="${message(code: 'fx.jump.label')}">
			<a href="#fx-tasks"><g:message code="session.show.tasks" /><g:if test="${sessionInstance.tasks}"> <span class="fx-jump-count">(${sessionInstance.tasks.size()})</span></g:if></a>
			<a href="#fx-participants"><g:message code="fx.participants.title" /> <span class="fx-jump-count">(${sessionInstance.availableParticipants.size()})</span></a>
			<g:if test="${sessionIsPast}">
				<g:if test="${!isSocial}">
					<a href="#fx-scoresheet"><g:message code="session.show.rounds" /><g:if test="${sessionInstance.rounds}"> <span class="fx-jump-count">(${sessionInstance.rounds.size()})</span></g:if></a>
				</g:if>
				<a href="#fx-votes"><g:message code="session.show.votes" /><g:if test="${sessionInstance.votes}"> <span class="fx-jump-count">(${sessionInstance.votes.size()})</span></g:if></a>
			</g:if>
			<g:if test="${!isSocial}">
				<a href="#fx-compositions"><g:message code="session.show.compositions" /><g:if test="${sessionInstance.compositions}"> <span class="fx-jump-count">(${sessionInstance.compositions.size()})</span></g:if></a>
			</g:if>
			<a href="#fx-comments"><g:message code="session.show.comments" /><g:if test="${sessionInstance.comments}"> <span class="fx-jump-count" aria-label="${message(code: 'fx.comments.count', args: [sessionInstance.comments.size()])}">(${sessionInstance.comments.size()})</span></g:if></a>
			<a href="#fx-carpool"><g:message code="session.show.carpool" /><g:if test="${carpoolCount}"> <span class="fx-jump-count">(${carpoolCount})</span></g:if></a>
		</nav>

		<%-- Phones: one column in reading order. Desktop: past match sheet/votes, then compositions and comments, in the side column --%>
		<div class="fx-layout fx-session-layout">
			<div><g:render template="myStatus" /></div>
			<div id="fx-tasks" class="fx-anchor"><g:render template="tasks" /></div>
			<div><g:render template="participants" /></div>
			<div class="fx-session-side">
				<g:if test="${sessionIsPast}">
					<g:if test="${!isSocial}">
						<div id="fx-scoresheet" class="fx-anchor" data-fx-ajax="nav.fx-jump"><g:render template="scoresheet" /></div>
					</g:if>
					<div id="fx-votes" class="fx-anchor"><g:render template="votes" /></div>
				</g:if>
				<g:if test="${!isSocial}">
					<div id="fx-compositions" class="fx-anchor" data-fx-ajax="nav.fx-jump"><g:render template="compositions" /></div>
				</g:if>
				<%-- data-fx-ajax: their forms are sent without reloading the page; the jump menu follows the counts --%>
				<div id="fx-comments" class="fx-anchor" data-fx-ajax="nav.fx-jump"><g:render template="comments" /></div>
			</div>
			<%-- The carpool tables need the width of the main column --%>
			<div id="fx-carpool" class="fx-anchor" data-fx-ajax="nav.fx-jump"><g:render template="carpool" /></div>
		</div>

		<g:render template="/common/backLinks" />
	</div>
</body>
</html>
