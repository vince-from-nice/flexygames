<%-- Tasks of the session (balls, jerseys...): who brings what, a warning when balls or jerseys are still missing, and
	the form to offer one's help --%>
	<g:set var="taskCodes" value="${tasksByTypeCode.keySet()}" />
	<g:set var="isComing" value="${sessionInstance.date.time > System.currentTimeMillis()}" />
	<g:set var="isSoon" value="${sessionInstance.date.time < System.currentTimeMillis() + 1000L * 60 * 60 * 24}" />
	<section class="fx-card fx-tasks" aria-labelledby="fxTasksTitle" data-fx-fold>
		<div class="fx-section-head">
			<h2 id="fxTasksTitle">
				<g:message code="session.show.tasks" />
			</h2>
		</div>

		<g:if test="${isComing && !sessionInstance.group.social}">
			<g:if test="${sessionInstance.group.ballsTaskNeeded && !('BALLS' in taskCodes)}">
				<p class="fx-task-alert ${isSoon ? 'is-urgent' : ''}" role="status">
					<g:message code="session.show.tasks.ballsNotAssigned" />
				</p>
			</g:if>
			<g:if test="${sessionInstance.group.jerseyTaskNeeded && !('JERSEY' in taskCodes)}">
				<p class="fx-task-alert ${isSoon ? 'is-urgent' : ''}" role="status">
					<g:message code="session.show.tasks.jerseyNotAssigned" />
				</p>
			</g:if>
		</g:if>

		<g:if test="${tasksByTypeCode}">
			<ul class="fx-task-list">
				<g:each in="${tasksByTypeCode}" var="entry">
					<li class="fx-task">
						<span class="fx-task-type">
							<g:message code="task.type.${entry.key}" />
						</span>
						<span class="fx-task-people">
							<g:each in="${entry.value}" var="task">
								<span class="fx-task-person">
									<img src="${resource(dir: 'images/user', file: task.user.avatarName)}" alt=""
										loading="lazy" />
									<g:link controller="player" action="show" id="${task.user.id}">
										${task.user.username.encodeAsHTML()}</g:link>
									<g:if test="${task.user == request.currentUser}"><span class="fx-me-badge">
											<g:message code="fx.participants.me" />
										</span></g:if>
									<g:if test="${task.user == request.currentUser || sessionIsManagedByCurrentUser}">
										<g:link action="deleteTask" id="${task.id}" class="fx-x"
											title="${message(code: 'delete')}" aria-label="${message(code: 'delete')}">
											<span aria-hidden="true">×</span></g:link>
									</g:if>
								</span>
							</g:each>
						</span>
					</li>
				</g:each>
			</ul>
		</g:if>
		<g:else>
			<p class="fx-hint">
				<g:message code="session.show.tasks.noTask" />
			</p>
		</g:else>

		<g:form name="taskForm" action="addTask" id="${sessionInstance.id}" class="fx-task-offer">
			<label for="newTaskCode">
				<g:message code="session.show.tasks.wantToHelp" />
			</label>
			<div class="fx-task-offer-row">
				<g:select name="newTaskCode" from="${flexygames.TaskType.list()}" optionKey="code"
					valueMessagePrefix="session.show.tasks.new" />
				<button type="submit" class="btn btn-primary">OK</button>
			</div>
		</g:form>
	</section>
	<g:set scope="request" var="timeAfterTasks" value="${java.lang.System.currentTimeMillis()}" />