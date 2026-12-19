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

		<div class="fx-list-filters">
			<%-- First letter of the team name, then the sort --%>
			<nav class="fx-sort" aria-label="${message(code: 'fx.teams.find')}">
				<div class="fx-chips fx-letters">
					<g:link action="list" params="[first: '']" class="fx-chip-link"
						aria-current="${params.first ? 'false' : 'true'}">
						<g:message code="All" />
					</g:link>
					<g:each in="${('A'..'Z')}" var="first">
						<g:link action="list" params="[first: first]" class="fx-chip-link"
							aria-current="${params.first == first ? 'true' : 'false'}">${first}</g:link>
					</g:each>
				</div>
			</nav>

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
							params="${[sort: property, order: (isCurrent && params.order != 'desc') ? 'desc' : 'asc'] + (params.first ? [first: params.first] : [:])}"
							class="fx-chip-link" aria-current="${isCurrent}">
							<g:message code="${property}" />
							<g:if test="${isCurrent}"><span aria-hidden="true">${params.order == 'desc' ? '↓' :
									'↑'}</span></g:if>
						</g:link>
					</g:each>
				</div>
			</nav>
		</div>

			<g:if test="${teamInstanceList}">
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
								<dd><strong><flexy:number value="${teamInstance.members.size()}" /></strong> <span>
										<g:message code="team.list.withXmanagers"
											args="[teamInstance.managers.size()]" />
									</span></dd>
							</div>
							<div>
								<dt>
									<g:message code="sessions" />
								</dt>
								<dd><strong><flexy:number value="${teamInstance.countSessions()}" /></strong> <span>
										<g:message code="team.list.withXgroups"
											args="[teamInstance.sessionGroups.size()]" />
									</span></dd>
							</div>
						</dl>
					</li>
				</g:each>
			</ul>
			</g:if>
			<g:else>
				<p class="fx-empty"><g:message code="fx.teams.none" /></p>
			</g:else>

			<g:if test="${teamInstanceTotal > (params.int('max') ?: 20)}">
				<div class="pagination">
					<g:paginate total="${teamInstanceTotal}" params="${[first: params.first, sort: params.sort, order: params.order]}" />
				</div>
			</g:if>
	</body>

	</html>