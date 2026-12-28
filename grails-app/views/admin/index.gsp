<html>
<head>
	<title><g:message code="admin.title" default="Administration" /></title>
</head>
<body>
	<div class="fx-admin-page">
		<section class="fx-welcome fx-admin-hero">
			<h1><g:message code="admin.title" default="Administration" /></h1>
		</section>

		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>

		<section class="fx-admin-system">
			<div class="fx-section-head">
				<div>
					<h2><g:message code="admin.system.title" /></h2>
					<p class="fx-hint"><g:message code="admin.system.hint" /></p>
				</div>
			</div>
			<div class="fx-admin-meters">
				<article class="fx-card fx-admin-meter">
					<div class="fx-admin-meter-head">
						<span><g:message code="admin.system.memory" /></span>
						<strong>${systemInfo.heapPercent}%</strong>
					</div>
					<div class="fx-admin-bar" role="meter" aria-valuemin="0" aria-valuemax="100"
						aria-valuenow="${systemInfo.heapPercent}"
						aria-label="${message(code: 'admin.system.memory').encodeAsHTML()}">
						<span class="fx-admin-bar-fill fx-admin-bar-fill--${systemInfo.heapLevel}"
							style="width: ${systemInfo.heapPercent}%"></span>
					</div>
					<p class="fx-hint">${systemInfo.heapUsed} / ${systemInfo.heapMax}</p>
				</article>
				<article class="fx-card fx-admin-meter">
					<div class="fx-admin-meter-head">
						<span><g:message code="admin.system.disk" /></span>
						<strong>${systemInfo.diskPercent}%</strong>
					</div>
					<div class="fx-admin-bar" role="meter" aria-valuemin="0" aria-valuemax="100"
						aria-valuenow="${systemInfo.diskPercent}"
						aria-label="${message(code: 'admin.system.disk').encodeAsHTML()}">
						<span class="fx-admin-bar-fill fx-admin-bar-fill--${systemInfo.diskLevel}"
							style="width: ${systemInfo.diskPercent}%"></span>
					</div>
					<p class="fx-hint"><g:message code="admin.system.diskFree" args="[systemInfo.diskFree, systemInfo.diskTotal]" /></p>
				</article>
			</div>
			<div class="stat-tiles fx-admin-tiles">
				<div class="stat-tile">
					<strong>${systemInfo.uptime}</strong>
					<span><g:message code="admin.system.uptime" /></span>
				</div>
				<div class="stat-tile">
					<strong>${systemInfo.onlineCount}</strong>
					<span><g:message code="admin.system.online" /></span>
				</div>
				<div class="stat-tile">
					<strong>${systemInfo.processors}</strong>
					<span><g:message code="admin.system.processors" /></span>
				</div>
				<g:if test="${systemInfo.loadAverage}">
					<div class="stat-tile">
						<strong>${systemInfo.loadAverage}</strong>
						<span><g:message code="admin.system.load" /></span>
					</div>
				</g:if>
			</div>
			<dl class="fx-info fx-admin-facts">
				<div>
					<dt><g:message code="admin.system.java" /></dt>
					<dd>${systemInfo.javaVersion?.encodeAsHTML()} <span class="fx-hint">${systemInfo.javaVendor?.encodeAsHTML()}</span></dd>
				</div>
				<div>
					<dt><g:message code="admin.system.os" /></dt>
					<dd>${systemInfo.osName?.encodeAsHTML()}</dd>
				</div>
				<div>
					<dt><g:message code="admin.system.grails" /></dt>
					<dd>${systemInfo.grailsVersion?.encodeAsHTML()} · Groovy ${systemInfo.groovyVersion?.encodeAsHTML()}</dd>
				</div>
				<div>
					<dt><g:message code="admin.system.environment" /></dt>
					<dd>${systemInfo.environment?.encodeAsHTML()}</dd>
				</div>
				<g:if test="${systemInfo.database}">
					<div>
						<dt><g:message code="admin.system.database" /></dt>
						<dd>${systemInfo.database.encodeAsHTML()}</dd>
					</div>
				</g:if>
				<div>
					<dt><g:message code="admin.system.started" /></dt>
					<dd><g:formatDate date="${systemInfo.startedAt}" format="dd/MM/yyyy HH:mm" /></dd>
				</div>
				<div>
					<dt><g:message code="admin.system.now" /></dt>
					<dd><g:formatDate date="${systemInfo.serverTime}" format="dd/MM/yyyy HH:mm:ss" /></dd>
				</div>
			</dl>
		</section>

		<section>
			<div class="fx-section-head">
				<div>
					<h2><g:message code="admin.tools.title" /></h2>
					<p class="fx-hint"><g:message code="admin.tools.hint" /></p>
				</div>
			</div>
			<div class="fx-admin-tools">
				<section class="fx-card">
					<h3 class="fx-card-title"><g:message code="admin.findPlayer.title" /></h3>
					<p class="fx-hint"><g:message code="admin.findPlayer" /></p>
					<g:form controller="admin" class="fx-form">
						<div class="fx-field">
							<label for="playerToken"><g:message code="admin.findPlayer.field" /></label>
							<g:textField name="playerToken" id="playerToken" value="${params.playerToken}"
								placeholder="${message(code: 'admin.findPlayer.placeholder')}" />
						</div>
						<g:actionSubmit class="btn btn-primary" value="${message(code: 'admin.findPlayer.submit')}" action="findPlayer" />
					</g:form>
					<g:if test="${users != null}">
						<p class="fx-admin-results-count">
							<g:message code="admin.findPlayer.results" args="[users.size()]" />
						</p>
						<g:if test="${users}">
							<ul class="fx-admin-results${users.size() > 4 ? ' fx-admin-results--scroll' : ''}">
								<g:each in="${users}" var="u">
									<li>
										<span class="fx-admin-result-main">
											<strong>${u.username?.encodeAsHTML()}</strong>
											<g:if test="${u.firstName || u.lastName}">
												<span class="fx-hint">${u.firstName?.encodeAsHTML()} ${u.lastName?.encodeAsHTML()}</span>
											</g:if>
											<g:if test="${u.email}">
												<a href="mailto:${u.email?.encodeAsHTML()}">${u.email?.encodeAsHTML()}</a>
											</g:if>
										</span>
										<span class="fx-admin-result-links">
											<g:link controller="player" action="show" id="${u.id}"><g:message code="admin.findPlayer.view" /></g:link>
											<g:link controller="user" namespace="admin" action="edit" id="${u.id}"><g:message code="admin.findPlayer.edit" /></g:link>
										</span>
									</li>
								</g:each>
							</ul>
						</g:if>
					</g:if>
				</section>

				<%
					def sessionGroups = flexygames.SessionGroup.list().unique { it.id }.sort { it.name }
					def teams = sessionGroups.collect { it.defaultTeams ?: [] }.flatten().unique { it.id }.sort { a, b -> (a.name ?: '') <=> (b.name ?: '') }
				%>
				<section class="fx-card">
					<h3 class="fx-card-title"><g:message code="admin.duplicateSessionGroup.title" /></h3>
					<p class="fx-hint"><g:message code="admin.duplicateSessionGroup" /></p>
					<g:form action="duplicateSessionGroup" class="fx-form fx-admin-duplicate">
						<div class="fx-field">
							<label for="duplicateTeamId"><g:message code="team" /></label>
							<g:select name="teamId" id="duplicateTeamId" from="${teams}" optionKey="id"
								noSelection="${['': message(code: 'admin.duplicateSessionGroup.chooseTeam')]}" />
						</div>
						<div class="fx-field">
							<label for="sessionGroupId"><g:message code="group" /></label>
							<select name="sessionGroupId" id="sessionGroupId" required disabled>
								<option value=""><g:message code="admin.duplicateSessionGroup.chooseGroup" /></option>
							</select>
						</div>
						<input type="submit" id="duplicateSessionGroupSubmit" value="${message(code: 'duplicate')}" class="btn btn-primary" disabled />
					</g:form>
					<template id="duplicateGroupOptions">
						<g:each in="${sessionGroups}" var="group">
							<g:each in="${group.defaultTeams}" var="team">
								<option value="${group.id}" data-team="${team.id}">${group.name?.encodeAsHTML()}</option>
							</g:each>
						</g:each>
					</template>
					<script>
						(function () {
							var teamSelect = document.getElementById('duplicateTeamId');
							var groupSelect = document.getElementById('sessionGroupId');
							var submit = document.getElementById('duplicateSessionGroupSubmit');
							var source = document.getElementById('duplicateGroupOptions');
							if (!teamSelect || !groupSelect || !source || !source.content) {
								return;
							}
							var chooseLabel = groupSelect.options.length ? groupSelect.options[0].text : '';

							function syncSubmit() {
								if (submit) submit.disabled = groupSelect.disabled || !groupSelect.value;
							}

							function fillGroups() {
								var teamId = teamSelect.value;
								var placeholder = document.createElement('option');
								placeholder.value = '';
								placeholder.textContent = chooseLabel;
								groupSelect.innerHTML = '';
								groupSelect.appendChild(placeholder);
								if (!/^\d+$/.test(teamId)) {
									groupSelect.disabled = true;
									syncSubmit();
									return;
								}
								var options = source.content.querySelectorAll('option[data-team="' + teamId + '"]');
								Array.prototype.forEach.call(options, function (option) {
									groupSelect.appendChild(option.cloneNode(true));
								});
								groupSelect.disabled = options.length === 0;
								syncSubmit();
							}

							teamSelect.addEventListener('change', fillGroups);
							groupSelect.addEventListener('change', syncSubmit);
						})();
					</script>
				</section>

				<section class="fx-card">
					<h3 class="fx-card-title"><g:message code="admin.refreshAllPlayersCounters.title" /></h3>
					<p class="fx-hint"><g:message code="admin.refreshAllPlayersCounters" /></p>
					<g:link action="refreshPlayerCounters" class="btn btn-primary">
						<g:message code="admin.refreshAllPlayersCounters.submit" />
					</g:link>
				</section>

				<section class="fx-card">
					<h3 class="fx-card-title"><g:message code="admin.mergePlayers.title" /></h3>
					<p class="fx-hint"><g:message code="admin.mergePlayers.hint" /></p>
					<g:form controller="admin" action="previewMergePlayers" method="get" class="fx-form">
						<div class="fx-field">
							<label for="keepToken"><g:message code="admin.mergePlayers.keep" /></label>
							<g:textField name="keepToken" id="keepToken" value="${params.keepToken}"
								placeholder="${message(code: 'admin.mergePlayers.placeholder')}" required="required" />
						</div>
						<div class="fx-field">
							<label for="absorbToken"><g:message code="admin.mergePlayers.absorb" /></label>
							<g:textField name="absorbToken" id="absorbToken" value="${params.absorbToken}"
								placeholder="${message(code: 'admin.mergePlayers.placeholder')}" required="required" />
						</div>
						<input type="submit" class="btn btn-primary" value="${message(code: 'admin.mergePlayers.preview')}" />
					</g:form>
				</section>

				<section class="fx-card fx-admin-tool-wip">
					<h3 class="fx-card-title">
						<g:message code="admin.createTeam.title" />
						<span class="fx-admin-wip"><g:message code="admin.createTeam.wip" /></span>
					</h3>
					<p class="fx-hint"><g:message code="admin.createTeam.hint" /></p>
					<button type="button" class="btn" disabled>
						<g:message code="admin.createTeam.submit" />
					</button>
				</section>

				<section class="fx-card">
					<h3 class="fx-card-title"><g:message code="admin.inactiveUsers.title" /></h3>
					<p class="fx-hint"><g:message code="admin.inactiveUsers.hint" /></p>
					<g:form controller="admin" action="previewInactiveUsers" method="get" class="fx-form">
						<div class="fx-field">
							<label for="inactiveUserMonths"><g:message code="admin.inactiveUsers.months" /></label>
							<g:field type="number" name="months" id="inactiveUserMonths"
								value="${params.months ?: 3}" min="1" max="1200" required="required" />
						</div>
						<input type="submit" class="btn btn-primary" value="${message(code: 'admin.inactiveUsers.preview')}" />
					</g:form>
				</section>
			</div>
		</section>

		<section>
			<div class="fx-section-head">
				<div>
					<h2><g:message code="admin.controllers.title" /></h2>
					<p class="fx-hint"><g:message code="admin.controllers.hint" /></p>
				</div>
			</div>
			<nav class="fx-admin-controllers" aria-label="${message(code: 'admin.controllers.title').encodeAsHTML()}">
				<g:each in="${adminControllers}" var="controller">
					<g:link class="fx-admin-controller" namespace="admin" controller="${controller.name}">
						<span class="fx-admin-controller-mark" aria-hidden="true">${controller.label.take(1).encodeAsHTML()}</span>
						<span>${controller.label.encodeAsHTML()}</span>
					</g:link>
				</g:each>
			</nav>
		</section>
	</div>
</body>
</html>
