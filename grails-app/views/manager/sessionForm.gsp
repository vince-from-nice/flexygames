<%@ page import="flexygames.Session" %>
	<html>

	<head>
		<meta name="layout" content="modern" />
		<g:set var="entityName" value="${message(code: 'session.label', default: 'Session')}" />
		<g:set var="currentTeam" value="${socialTeam ?: sessionInstance?.group?.defaultTeams?.first()}" />
		<g:set var="isSocial" value="${socialTeam != null || sessionInstance?.group?.social == true}" />
		<g:set var="isCompetition" value="${!isSocial && sessionInstance?.group?.competition == true}" />
		<g:set var="nonSocialGroups" value="${currentTeam.sessionGroups.findAll { !it.social }}" />
		<g:if test="${params.create == '1'}">
			<title>
				<g:message code="${isSocial ? 'management.socialSession.add' : 'management.session.add'}" />
			</title>
		</g:if>
		<g:else>
			<title>
				<g:message code="session.edit.title" />
			</title>
		</g:else>
	</head>

	<body>
		<div class="card form-card form-wide">
			<g:if test="${params.create == '1'}">
				<h1>
					<g:message code="${isSocial ? 'management.socialSession.add' : 'management.session.add'}" />
				</h1>
			</g:if>
			<g:else>
				<h1>
					<g:message code="session.edit.title" />
				</h1>
			</g:else>
			<g:if test="${params.create != '1' && sessionInstance.creation}">
				<p class="field-help" title="${message(code: 'session.creation.infos')}">
					<g:message code="session.creation" default="Creation" /> :
					<g:message code="session.creation.value"
						args="[sessionInstance.creation, sessionInstance.creator]" />
				</p>
			</g:if>
			<g:if test="${sessionInstance.lastUpdater}">
				<p class="field-help" title="${message(code: 'session.update.infos')}">
					<g:message code="session.update" default="Update" /> :
					<g:message code="session.update.value"
						args="[sessionInstance.lastUpdate, sessionInstance.lastUpdater]" />
				</p>
			</g:if>
			<g:if test="${flash.message}">
				<div class="message">${flash.message}</div>
			</g:if>
			<g:hasErrors bean="${sessionInstance}">
				<div class="errors">
					<g:renderErrors bean="${sessionInstance}" as="list" />
				</div>
			</g:hasErrors>

			<g:form method="post">
				<g:hiddenField name="id" value="${sessionInstance?.id}" />
				<g:hiddenField name="version" value="${sessionInstance?.version}" />
				<g:hiddenField name="create" value="${params.create}" />
				<g:if test="${isSocial}">
					<g:if test="${sessionInstance?.group?.id}">
						<g:hiddenField name="group.id" value="${sessionInstance.group.id}" />
					</g:if>
					<g:else>
						<g:hiddenField name="socialTeamId" value="${currentTeam.id}" />
					</g:else>
					<g:hiddenField name="type.id" value="${sessionInstance?.type?.id}" />
				</g:if>

				<fieldset class="form-section">
					<g:if test="${!isSocial}">
						<div class="field-row">
							<div class="field ${hasErrors(bean: sessionInstance, field: 'type', 'error')}">
								<label for="type">
									<g:message code="session.type" default="Type" />
								</label>
								<g:select id="type" name="type.id" from="${flexygames.GameType.list()}" optionKey="id"
									required="" value="${sessionInstance?.type?.id}" class="many-to-one" />
								<p class="field-help">
									<g:message code="session.type.infos" />
								</p>
							</div>
							<div class="field ${hasErrors(bean: sessionInstance, field: 'group', 'error')}">
								<label for="group.id">
									<g:message code="session.group" default="Group" /> <span
										class="required-mark">*</span>
								</label>
								<g:select id="group.id" name="group.id" from="${nonSocialGroups}" optionKey="id"
									value="${sessionInstance.group.id}"
									data-competition-groups="${nonSocialGroups.findAll { it.competition }*.id.join(',')}" />
								<p class="field-help">
									<g:message code="session.group.infos" />
								</p>
							</div>
						</div>
					</g:if>
					<div id="fx-name-field" class="field ${hasErrors(bean: sessionInstance, field: 'name', 'error')}"
						style="${(isCompetition || isSocial || sessionInstance?.name) ? '' : 'display: none;'}">
						<label for="name">
							<g:message code="session.name" default="Name" />
						</label>
						<g:textField name="name" value="${sessionInstance?.name}" />
						<p class="field-help">
							<g:message code="session.name.infos" />
						</p>
					</div>
					<div class="field ${hasErrors(bean: sessionInstance, field: 'description', 'error')}">
						<label for="description">
							<g:message code="session.description" default="Description" />
						</label>
						<g:textField name="description" maxlength="100" value="${sessionInstance?.description}" />
						<p class="field-help">
							<g:message code="session.description.infos" />
						</p>
					</div>
				</fieldset>

				<fieldset class="form-section">
					<div class="field ${hasErrors(bean: sessionInstance, field: 'date', 'error')}">
						<span class="field-label">
							<g:message code="session.date" default="Date" /> <span class="required-mark">*</span>
						</span>
						<div class="date-picker">
							<g:datePicker name="date" precision="minute" value="${sessionInstance?.date}"
								years="${2011..2031}" />
						</div>
						<p class="field-help">
							<g:message code="session.date.infos" />
						</p>
					</div>
					<div class="field-row">
						<div class="field field-short ${hasErrors(bean: sessionInstance, field: 'duration', 'error')}">
							<label for="duration">
								<g:message code="session.duration" default="Duration" />
							</label>
							<g:field type="number" name="duration" min="1"
								value="${fieldValue(bean: sessionInstance, field: 'duration')}" />
							<p class="field-help">
								<g:message code="session.duration.infos" />
							</p>
						</div>
						<div
							class="field field-short ${hasErrors(bean: sessionInstance, field: 'rdvBeforeStart', 'error')}">
							<label for="rdvBeforeStart">
								<g:message code="session.rdvBeforeStart" default="rdvBeforeStart" />
							</label>
							<g:field type="number" name="rdvBeforeStart" min="0"
								value="${fieldValue(bean: sessionInstance, field: 'rdvBeforeStart')}" />
							<p class="field-help">
								<g:message code="session.rdvBeforeStart.infos" />
							</p>
						</div>
						<div
							class="field field-short ${hasErrors(bean: sessionInstance, field: 'lockingTime', 'error')}">
							<label for="lockingTime">
								<g:message code="session.lockingTime" default="lockingTime" />
							</label>
							<g:field type="number" name="lockingTime" min="0"
								value="${fieldValue(bean: sessionInstance, field: 'lockingTime')}" />
							<p class="field-help">
								<g:message code="session.lockingTime.infos" />
							</p>
						</div>
					</div>
					<g:if test="${isSocial}">
						<div class="field ${hasErrors(bean: sessionInstance, field: 'customLocation', 'error')}">
							<label for="customLocation">
								<g:message code="session.customLocation" default="Location" />
							</label>
							<g:textField id="customLocation" name="customLocation" maxlength="200"
								placeholder="${message(code: 'session.customLocation.placeholder')}"
								value="${sessionInstance?.customLocation}" />
							<p class="field-help">
								<g:message code="session.customLocation.infos" />
							</p>
						</div>
					</g:if>
					<div class="field ${hasErrors(bean: sessionInstance, field: 'playground', 'error')}">
						<label for="playground.id">
							<g:message code="session.playground" default="Playground" />
							<g:if test="${!isSocial}"> <span class="required-mark">*</span></g:if>
						</label>
						<select id="playground.id" name="playground.id">
							<g:if test="${isSocial}">
								<option value="" ${!sessionInstance?.playground ? 'selected' : '' }>
									<g:message code="session.playground.none" />
								</option>
							</g:if>
							<g:each in="${flexygames.Playground.list(sort: 'name')}" var="pg">
								<option value="${pg.id}" ${sessionInstance?.playground?.id==pg.id ? 'selected' : '' }>
									${pg.encodeAsHTML()}</option>
							</g:each>
						</select>
						<p class="field-help">
							<g:message
								code="${isSocial ? 'session.playground.optional.infos' : 'session.playground.infos'}" />
						</p>
					</div>
				</fieldset>

				<fieldset class="form-section">
					<div class="field-row">
						<div class="field ${hasErrors(bean: sessionInstance, field: 'imageUrl', 'error')}">
							<label for="imageUrl">
								<g:message code="session.imageUrl" default="Image URL" />
							</label>
							<g:field type="url" name="imageUrl" value="${sessionInstance?.imageUrl}" />
							<p class="field-help">
								<g:message code="session.imageUrl.infos" />
							</p>
						</div>
						<div class="field ${hasErrors(bean: sessionInstance, field: 'galleryUrl', 'error')}">
							<label for="galleryUrl">
								<g:message code="session.galleryUrl" default="Gallery URL" />
							</label>
							<g:field type="url" name="galleryUrl" value="${sessionInstance?.galleryUrl}" />
							<p class="field-help">
								<g:message code="session.galleryUrl.infos" />
							</p>
						</div>
					</div>
				</fieldset>

				<fieldset class="form-section">
					<legend>
						<g:message code="session.tasks" default="Tasks" />
					</legend>
					<p class="field-help">
						<g:message code="session.tasks.infos" />
					</p>
					<g:if test="${sessionInstance?.tasks?.size() > 0}">
						<ul class="item-list">
							<g:each in="${sessionInstance.tasks}" var="task">
								<li>
									<strong>
										<g:message code="${task.type.code}" />
									</strong>
									<g:link controller="player" action="show" id="${task.user.id}">${task.user}</g:link>
									<g:link controller="manager" action="deleteTask" id="${task.id}"
										class="fx-link-danger fx-item-delete">
										<g:message code="delete" />
									</g:link>
								</li>
							</g:each>
						</ul>
					</g:if>
					<g:else>
						<p class="muted">
							<g:message code="session.tasks.nothing" />
						</p>
					</g:else>
					<div class="inline-row">
						<label for="taskTypeId">
							<g:message code="session.tasks.add" />
						</label>
						<g:select name="taskTypeId" from="${flexygames.TaskType.list()}" optionKey="id"
							optionValue="code" valueMessagePrefix="task" noSelection="['': '']" />
						<label for="taskUserId">
							<g:message code="to" />
						</label>
						<g:select name="taskUserId" from="${currentTeam.members}" optionKey="id"
							noSelection="['': '']" />
					</div>
				</fieldset>

				<g:if test="${params.create != '1'}">
					<fieldset class="form-section">
						<legend>
							<g:message code="session.reminders" default="Reminders" />
						</legend>
						<p class="field-help">
							<g:message code="session.reminders.infos" />
						</p>
						<g:if test="${sessionInstance?.reminders?.size() > 0}">
							<ul class="item-list">
								<g:each in="${sessionInstance?.reminders}" var="reminder">
									<li>
										<strong>${reminder.minutesBeforeSession / 60}
											<g:message code="hours" />
										</strong>
										<g:message code="session.reminders.beforeStart" />
										<g:link controller="manager" action="deleteReminder" id="${reminder.id}"
											class="fx-link-danger fx-item-delete">
											<g:message code="delete" />
										</g:link>
									</li>
								</g:each>
							</ul>
						</g:if>
						<g:else>
							<p class="muted">
								<g:message code="session.reminders.nothing" />
							</p>
						</g:else>
						<div class="field field-short">
							<label for="minutesForNewReminder">
								<g:message code="session.reminders.add" />
							</label>
							<g:field type="number" name="minutesForNewReminder" min="1" value="" />
						</div>
					</fieldset>
				</g:if>

				<div class="form-actions">
					<g:if test="${params.create == '1'}">
						<g:actionSubmit class="btn btn-primary" action="addSession" value="${message(code: 'add')}" />
					</g:if>
					<g:else>
						<g:actionSubmit class="btn btn-primary" action="updateSession"
							value="${message(code: 'update')}" />
						<g:actionSubmit class="fx-link-danger"
							data-fx-confirm="${message(code:'management.session.areYouSureToDelete')}"
							action="deleteSession" value="${message(code:'management.session.delete')}" />
					</g:else>
				</div>
			</g:form>
		</div>
		<g:if test="${!isSocial}">
			<script>
				(function () {
					var groupSelect = document.getElementById('group.id');
					if (!groupSelect) return;
					var compIds = (groupSelect.dataset.competitionGroups || '').split(',').filter(Boolean);
					var nameField = document.getElementById('fx-name-field');
					var nameInput = document.getElementById('name');
					groupSelect.addEventListener('change', function () {
						var isComp = compIds.indexOf(groupSelect.value) !== -1;
						if (nameField) nameField.style.display = (isComp || (nameInput && nameInput.value)) ? '' : 'none';
					});
				})();
			</script>
		</g:if>
	</body>

	</html>