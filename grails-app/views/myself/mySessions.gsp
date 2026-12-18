<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
	</head>

	<body>
		<div class="page-header">
			<h1>
				<g:message code="mySessions.title" />
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>
		<p class="fx-hint fx-page-intro">
			<g:message code="mySessions.infos" />
		</p>

		<%-- Four weeks at a time, with the previous and next ones a tap away --%>
			<nav class="fx-week-nav" aria-label="${message(code: 'mySessions.title')}">
				<g:if test="${request.week > 1}">
					<g:link action="mySessions" params="[year: request.year, week: request.week - 1]" class="btn">&larr;
						<g:message code="previousWeeks" />
					</g:link>
				</g:if>
				<g:else>
					<g:link action="mySessions" params="[year: request.year - 1, week: 52]" class="btn">&larr;
						<g:message code="previousWeeks" />
					</g:link>
				</g:else>
				<g:if test="${request.week < 52}">
					<g:link action="mySessions" params="[year: request.year, week: request.week + 1]" class="btn">
						<g:message code="nextWeeks" /> &rarr;
					</g:link>
				</g:if>
				<g:else>
					<g:link action="mySessions" params="[year: request.year + 1, week: 1]" class="btn">
						<g:message code="nextWeeks" /> &rarr;
					</g:link>
				</g:else>
			</nav>

			<g:each in="${allSessions}" var="sessions" status="i">
				<section class="fx-week">
					<h2 class="fx-week-title">
						<g:message code="mySession.currentWeek" args="[i + request.week]" /> <span
							class="fx-hint">${request.year}</span>
					</h2>
					<g:if test="${sessions.size() > 0}">
						<g:render template="/common/sessionCards"
							model="[sessionInstanceList: sessions.sort(false) { it.date }, collapsePast: false, showActions: true]" />
					</g:if>
					<g:else>
						<p class="fx-empty">
							<g:message code="mySessions.noSessions" />
						</p>
					</g:else>
				</section>
			</g:each>
	</body>

	</html>