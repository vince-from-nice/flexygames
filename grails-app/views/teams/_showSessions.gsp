<%-- Sessions of one group of the team (trainings or matches): the group chosen in a list, then its sessions as cards --%>
<g:set var="groups" value="${teamInstance.getSessionGroups(params.mode=='competition')}" />
<g:if test="${groups.size() == 0}">
	<p class="fx-empty">
		<g:if test="${params.mode=='competition' }"><g:message code="team.show.noSessionGroupsForCompetition" /></g:if>
		<g:else><g:message code="team.show.noSessionGroupsForTraining" /></g:else>
	</p>
</g:if>
<g:else>
	<g:if test="${params.group != null}">
		<g:set var="group" value="${flexygames.SessionGroup.get(params.group)}" />
	</g:if>
	<g:else>
		<g:set var="group" value="${groups.last()}" />
	</g:else>
	<div class="fx-team-toolbar">
		<g:form name="sessionGroupForm" action="show" method="get" class="fx-group-filter">
			<g:hiddenField name="id" value="${teamInstance.id}"/>
			<g:hiddenField name="mode" value="${params.mode}"/>
			<label for="group"><g:message code="team.show.selectSessionGroup" /></label>
			<g:select name="group" from="${groups}" optionKey="id" value="${group?.id}"
				onChange="this.form.submit();" />
			<noscript><button type="submit" class="btn"><g:message code="fx.sessions.apply" /></button></noscript>
		</g:form>
		<g:if test="${group && teamIsManagedByCurrentUser}">
			<g:form controller="manager" method="post">
				<g:hiddenField name="id" value="${group?.id}" />
				<g:hiddenField name="create" value="1" />
				<g:actionSubmit class="btn btn-primary" action="createSession" value="${message(code:'management.session.add')}" />
			</g:form>
		</g:if>
	</div>
	<g:if test="${group}">
		<g:if test="${group.sessions.size() == 0}">
			<p class="fx-empty"><g:message code="team.show.noSessions" /></p>
		</g:if>
		<g:elseif test="${!group.isVisibleByUsername(request.currentUser?.username)}">
			<p class="fx-empty"><g:message code="team.show.notVisibleGroup" /></p>
		</g:elseif>
		<g:else>
			<%-- The whole history of the group, past sessions included, without a button to fold them (only the home page folds them) --%>
			<g:render template="/common/sessionCards" model="[sessionInstanceList: group.sessions.sort(false) { it.date }, collapsePast: false, showActions: true]" />
		</g:else>
	</g:if>
	<g:else>
		<p class="fx-empty">Invalid session group !</p>
	</g:else>
</g:else>
