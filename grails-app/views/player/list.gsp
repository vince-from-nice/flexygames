<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<g:set var="entityName" value="${message(code: 'player.label', default: 'Player')}" />
	</head>

	<body>
		<div class="page-header">
			<h1>
				<g:message code="player.list.title" />
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>

		<div class="fx-list-filters">
			<div class="fx-player-search" data-search-url="${createLink(controller: 'player', action: 'search')}"
				data-open-url="${createLink(controller: 'player', action: 'show')}"
				data-empty="${message(code: 'statistics.users.none').encodeAsHTML()}">
				<label for="playerSearch">
					<g:message code="player.list.findPlayer" />
				</label>
				<input type="search" id="playerSearch" class="fx-player-search-input" autocomplete="off"
					autocapitalize="none" spellcheck="false"
					placeholder="${message(code: 'statistics.users.placeholder').encodeAsHTML()}" role="combobox"
					aria-autocomplete="list" aria-expanded="false" aria-controls="playerSearchList" />
				<ul id="playerSearchList" class="fx-player-search-list" role="listbox" hidden></ul>
			</div>

			<%-- First letter of the username --%>
				<nav class="fx-sort" aria-label="${message(code: 'player.list.findPlayer')}">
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

				<%-- Sorting, formerly the sortable column headers of the table; counters and dates start with the
					highest --%>
					<nav class="fx-sort" aria-label="${message(code: 'fx.sort.by')}">
						<span class="fx-sort-label">
							<g:message code="fx.sort.by" />
						</span>
						<div class="fx-chips">
							<g:each
								in="${[['username', 'username', 'Username', 'asc'], ['participationCounter', 'sessions', 'Sessions', 'desc'], ['votingScoreCounter', 'votes', 'Votes', 'desc'],
						['commentCounter', 'posts', 'Posts', 'desc'], ['registrationDate', 'registration', 'Registration', 'desc'], ['lastLogin', 'lastLogin', 'Last login', 'desc']]}"
								var="col">
								<g:set var="isCurrent" value="${params.sort == col[0]}" />
								<g:set var="nextOrder"
									value="${isCurrent ? (params.order == 'asc' ? 'desc' : 'asc') : col[3]}" />
								<g:link action="list"
									params="${[sort: col[0], order: nextOrder] + (col[0] == 'username' && params.first ? [first: params.first] : [:])}"
									class="fx-chip-link" aria-current="${isCurrent}">
									<g:message code="${col[1]}" default="${col[2]}" />
									<g:if test="${isCurrent}"><span aria-hidden="true">${params.order == 'desc' ? '↓' :
											'↑'}</span></g:if>
								</g:link>
							</g:each>
						</div>
					</nav>
		</div>

		<g:if test="${playerInstanceList}">
			<ul class="fx-people">
				<g:each in="${playerInstanceList}" var="playerInstance">
					<li class="fx-person fx-linkcard ${playerInstance.id == request.currentUser?.id ? 'is-me' : ''}">
						<img class="fx-member-avatar"
							src="${resource(dir: 'images/user', file: playerInstance.avatarName)}" alt=""
							loading="lazy" />
						<div class="fx-person-main">
							<span class="fx-person-name">
								<g:link action="show" id="${playerInstance.id}" class="fx-stretch fx-member-name">
									${fieldValue(bean: playerInstance, field: "username")}</g:link>
								<g:if test="${playerInstance.id == request.currentUser?.id}"><span class="fx-me-badge">
										<g:message code="fx.participants.me" />
									</span></g:if>
							</span>
							<g:if test="${playerInstance.allSubscribedTeams}">
								<span class="fx-person-teams">
									<g:each in="${playerInstance.allSubscribedTeams}" var="t" status="j">${j > 0 ? ', '
										: ''}<g:link controller="teams" action="show" id="${t.id}">${t?.encodeAsHTML()}
										</g:link>
									</g:each>
								</span>
							</g:if>
							<span class="fx-hint fx-person-dates">
								<g:message code="registration" default="Registration" />
								<g:formatDate date="${playerInstance.registrationDate}" format="dd/MM/yyyy" />
								<g:if test="${playerInstance.lastLogin}">·
									<g:message code="lastLogin" default="Last login" />
									<g:formatDate date="${playerInstance.lastLogin}" format="dd/MM/yyyy" />
								</g:if>
							</span>
						</div>
						<dl class="fx-person-stats">
							<div>
								<dt>
									<g:message code="sessions" default="Sessions" />
								</dt>
								<dd>${playerInstance.participationCounter}</dd>
							</div>
							<div>
								<dt>
									<g:message code="votes" default="Votes" />
								</dt>
								<dd>${playerInstance.votingScoreCounter}</dd>
							</div>
							<div>
								<dt>
									<g:message code="posts" default="Posts" />
								</dt>
								<dd>${playerInstance.commentCounter}</dd>
							</div>
						</dl>
					</li>
				</g:each>
			</ul>
		</g:if>
		<g:else>
			<p class="fx-empty">
				<g:message code="fx.players.none" />
			</p>
		</g:else>

		<g:if test="${playerInstanceTotal > (params.int('max') ?: 20)}">
			<div class="pagination">
				<g:paginate total="${playerInstanceTotal}" params="${['first': params.first]}" />
			</div>
		</g:if>
	</body>

	</html>