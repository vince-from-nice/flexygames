<html>

<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<meta name="layout" content="modern" />
</head>

<body>
	<h1>
		<g:message code="admin.title" default="Administration" />
	</h1>
	<br />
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
	<div class="fx-admin-page">
		<section class="fx-card">
			<g:form controller="admin" class="fx-form">
				<p>
					<g:message code="admin.findPlayer" />
				</p>
				<div class="fx-field">
					<g:textField name="playerToken" />
				</div>
				<g:actionSubmit value="Find" action="findPlayer" />
			</g:form>
			<g:if test="${users}">
				<table class="fx-admin-results">
					<g:each in="${users}" var="u">
						<tr>
							<td>${u.username}</td>
							<td>
								<g:link controller="player" action="show" id="${u.id}">View</g:link>
							</td>
							<td>
								<g:link controller="user" action="edit" id="${u.id}">Edit</g:link>
							</td>
							<td>${u.firstName}</td>
							<td>${u.lastName}</td>
							<td><a href="mailto:${u.email}">${u.email}</a></td>
						</tr>
					</g:each>
				</table>
			</g:if>
		</section>
		<% def sessionGroups=flexygames.SessionGroup.list().unique { it.id }.sort { it.name } def
			teams=sessionGroups.collect { it.defaultTeams ?: [] }.flatten().unique { it.id }.sort { a, b -> (a.name ?:
			'') <=> (b.name ?: '') }
				%>
				<section class="fx-card">
					<g:form action="duplicateSessionGroup" class="fx-form fx-admin-duplicate">
						<p>
							<g:message code="admin.duplicateSessionGroup" />
						</p>
						<div class="fx-field">
							<label for="duplicateTeamId">
								<g:message code="team" />
							</label>
							<g:select name="teamId" id="duplicateTeamId" from="${teams}" optionKey="id"
								noSelection="${['': message(code: 'admin.duplicateSessionGroup.chooseTeam')]}" />
						</div>
						<div class="fx-field">
							<label for="sessionGroupId">
								<g:message code="group" />
							</label>
							<select name="sessionGroupId" id="sessionGroupId" required disabled>
								<option value="">
									<g:message code="admin.duplicateSessionGroup.chooseGroup" />
								</option>
							</select>
						</div>
						<input type="submit" id="duplicateSessionGroupSubmit" value="${message(code: 'duplicate')}"
							class="button" disabled />
					</g:form>
					<template id="duplicateGroupOptions">
						<g:each in="${sessionGroups}" var="group">
							<g:each in="${group.defaultTeams}" var="team">
								<option value="${group.id}" data-team="${team.id}">${group.name}</option>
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
					<p>
						<g:message code="admin.refreshAllPlayersCounters" />
					</p>
					<g:link action="refreshPlayerCounters">
						<input type="button" value="Refresh" class="button" />
					</g:link>
				</section>
	</div>
</body>

</html>