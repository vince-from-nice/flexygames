<%@ page import="flexygames.Team" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<g:set var="entityName" value="${message(code: 'team.label', default: 'Team')}" />
	</head>

	<body>
		<div class="page-header">
			<h1>
				<g:message code="team.list.title" />
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">
				${flash.message}
			</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">
				${flash.error}
			</div>
		</g:if>

		<%-- Sorting, formerly the sortable column headers of the table --%>
			<g:set var="currentSort" value="${params.sort ?: 'name'}" />
			<nav class="fx-sort" aria-label="${message(code: 'fx.sort.by')}">
				<span class="fx-sort-label">
					<g:message code="fx.sort.by" />
				</span>
				<div class="fx-chips">
					<g:each in="${['name', 'city']}" var="property">
						<g:set var="isCurrent" value="${currentSort == property}" />
						<g:link action="list"
							params="[sort: property, order: (isCurrent && params.order != 'desc') ? 'desc' : 'asc']"
							class="fx-chip-link" aria-current="${isCurrent}">
							<g:message code="${property}" />
							<g:if test="${isCurrent}"><span aria-hidden="true">${params.order == 'desc' ? '↓' :
									'↑'}</span></g:if>
						</g:link>
					</g:each>
				</div>
			</nav>

			<ul class="fx-teams">
				<g:each in="${teamInstanceList}" var="teamInstance">
					<li class="fx-team-card fx-linkcard">
						<flexy:teamLogo team="${teamInstance}" size="large" />
						<div class="fx-team-card-main">
							<g:link action="show" id="${teamInstance.id}" class="fx-stretch fx-team-card-name">
								${fieldValue(bean: teamInstance, field: "name")}</g:link>
							<g:if test="${teamInstance.city}">
								<span class="fx-hint">${teamInstance.city.encodeAsHTML()}</span>
							</g:if>
						</div>
						<dl class="fx-team-card-stats">
							<div>
								<dt>
									<g:message code="members" />
								</dt>
								<dd><strong>${teamInstance.members.size()}</strong> <span>
										<g:message code="team.list.withXmanagers"
											args="[teamInstance.managers.size()]" />
									</span></dd>
							</div>
							<div>
								<dt>
									<g:message code="sessions" />
								</dt>
								<dd><strong>${teamInstance.countSessions()}</strong> <span>
										<g:message code="team.list.withXgroups"
											args="[teamInstance.sessionGroups.size()]" />
									</span></dd>
							</div>
						</dl>
					</li>
				</g:each>
			</ul>

			<g:if test="${teamInstanceTotal > (params.int('max') ?: 20)}">
				<div class="pagination">
					<g:paginate total="${teamInstanceTotal}" />
				</div>
			</g:if>
	</body>

	</html>