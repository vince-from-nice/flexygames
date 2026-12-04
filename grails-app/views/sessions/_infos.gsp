<g:if test="${sessionInstance.canceled}">
	<div class="cancel-banner">
		<strong><g:message code="management.session.canceledByOn" args="[sessionInstance.cancelationUser, sessionInstance.cancelationDate]" /></strong>
		<g:if test="${sessionInstance.cancelationLog}">
			<p>${sessionInstance.cancelationLog}</p>
		</g:if>
	</div>
</g:if>

<g:set var="defaultFirstTeam" value="${sessionInstance.group.defaultTeams?.first()}" scope="request" />
<g:set var="mode" value="${sessionInstance.group.competition ? 'competition' : 'training'}" />
<section class="fx-card fx-head" aria-labelledby="fxSessionTitle">
	<div class="fx-head-top">
		<%-- Team logo (or its initials) beside the title, never squeezed by a long group name --%>
		<div class="fx-head-id">
			<g:link controller="teams" action="show" id="${defaultFirstTeam.id}" params="${['mode': mode, 'group': sessionInstance.group.id]}" class="fx-head-logo" tabindex="-1" aria-hidden="true">
				<flexy:teamLogo team="${defaultFirstTeam}" />
			</g:link>
			<div class="fx-head-text">
				<g:link controller="teams" action="show" id="${defaultFirstTeam.id}" params="${['mode': mode, 'group': sessionInstance.group.id]}" class="fx-head-team">
					<strong>${defaultFirstTeam.encodeAsHTML()}</strong> <span>${sessionInstance.group?.encodeAsHTML()}</span>
				</g:link>
				<h1 id="fxSessionTitle" class="capitalize">
					<g:if test="${sessionInstance.name}">${fieldValue(bean: sessionInstance, field: "name")}</g:if>
					<g:else><g:formatDate date="${sessionInstance.date}" format="EEEE dd MMMM yyyy" /></g:else>
				</h1>
			</div>
		</div>
		<div class="fx-head-nav">
			<g:if test="${sessionInstance.previousSessionInGroup}">
				<g:link action="show" id="${sessionInstance.previousSessionInGroup.id}" class="btn btn-ghost">&larr; <g:message code="session.show.previous" /></g:link>
			</g:if>
			<g:if test="${sessionInstance.nextSessionInGroup}">
				<g:link action="show" id="${sessionInstance.nextSessionInGroup.id}" class="btn btn-ghost"><g:message code="session.show.next" /> &rarr;</g:link>
			</g:if>
		</div>
	</div>

	<ol class="fx-times">
		<li class="is-lock" title="${message(code: 'session.show.date.locking.infos')}">
			<span><g:message code="session.show.date.locking" /></span>
			<strong><g:formatDate date="${sessionInstance.lockingDate}" format="HH:mm" /></strong>
		</li>
		<li><span><g:message code="session.show.date.rdv" /></span> <strong><g:formatDate date="${sessionInstance.rdvDate}" format="HH:mm" /></strong></li>
		<li class="is-start"><span><g:message code="session.show.date.start" /></span> <strong><g:formatDate date="${sessionInstance.date}" format="HH:mm" /></strong></li>
		<li><span><g:message code="session.show.date.end" /></span> <strong><g:formatDate date="${sessionInstance.endDate}" format="HH:mm" /></strong></li>
	</ol>

	<dl class="fx-facts">
		<div>
			<dt><g:message code="playground" default="Playground" /></dt>
			<dd>
				<strong>${sessionInstance?.playground?.encodeAsHTML()}</strong><br />
				<span class="muted">${sessionInstance?.playground?.postalAddress}</span><br />
				<g:link controller="playgrounds" action="show" id="${sessionInstance?.playground?.id}"><g:message code="session.show.viewPlayground" /></g:link>
			</dd>
		</div>
		<div class="forecast-panel">
			<dt><g:message code="forecast" default="Forecast" /></dt>
			<dd><g:render template="forecast" /></dd>
		</div>
		<div>
			<dt><g:message code="managers" default="Manager(s)" /></dt>
			<dd>
				<g:each in="${sessionInstance.managers}" var="manager" status="i">${i > 0 ? ', ' : ''}<g:link controller="player" action="show" id="${manager.id}">${manager.encodeAsHTML()}</g:link></g:each>
			</dd>
		</div>
		<g:if test="${sessionInstance.description}">
			<div>
				<dt><g:message code="session.description" default="Description" /></dt>
				<dd>${fieldValue(bean: sessionInstance, field: "description")}</dd>
			</div>
		</g:if>
		<g:if test="${sessionInstance.extraFieldName && sessionInstance.extraFieldValue}">
			<div>
				<dt>${sessionInstance.extraFieldName}</dt>
				<dd>
					<g:set var="shortedExtraFieldValue" value="${sessionInstance.extraFieldValue.substring(0, Math.min(sessionInstance.extraFieldValue.length(), 50))}" />
					<g:if test="${sessionInstance.extraFieldValue.startsWith('http://') || sessionInstance.extraFieldValue.startsWith('https://')}">
						<a href="${fieldValue(bean: sessionInstance, field: "extraFieldValue")}">${shortedExtraFieldValue}</a>
					</g:if>
					<g:else>${shortedExtraFieldValue}</g:else>
				</dd>
			</div>
		</g:if>
		<g:if test="${sessionInstance.imageUrl}">
			<div>
				<dt><g:message code="session.show.gallery" /></dt>
				<dd>
					<a href="${sessionInstance.imageUrl}"><img class="gallery-image" src="${sessionInstance.imageUrl}" alt="Image" /></a>
					<g:if test="${sessionInstance.galleryUrl}">
						<br /><a href="${sessionInstance.galleryUrl}"><g:message code="session.show.viewGallery" /></a>
					</g:if>
				</dd>
			</div>
		</g:if>
	</dl>

	<g:if test="${sessionIsManagedByCurrentUser}">
		<g:form controller="manager" class="manager-actions">
			<g:hiddenField name="id" value="${sessionInstance?.id}" />
			<div class="buttons">
				<g:actionSubmit class="edit" action="editSession" value="${message(code: 'management.session.edit')}" />
				<g:actionSubmit class="create" action="duplicateSession" value="${message(code: 'management.session.duplicate')}" onclick="toggleDisplay('duplicationForm'); return false; " />
				<g:if test="${!sessionInstance.canceled}">
					<g:actionSubmit class="delete" action="deleteSession" value="${message(code: 'management.session.cancel')}" onclick="toggleDisplay('cancelationForm'); return false; " />
				</g:if>
			</div>
			<div id="duplicationForm" class="inline-form" style="display: none;">
				<label for="duplicationOffset"><g:message code="management.session.duplicationOffset" /></label>
				<g:field type="number" name="duplicationOffset" value="7" style="width: 5em;" />
				<g:actionSubmit class="create" value="Ok" action="duplicateSession" />
			</div>
			<div id="cancelationForm" class="inline-form" style="display: none;">
				<label for="cancelationLog"><g:message code="management.session.cancelInfos" /></label>
				<g:textArea name="cancelationLog" rows="3"></g:textArea>
				<g:actionSubmit class="delete" value="Ok" action="cancelSession" />
			</div>
		</g:form>
	</g:if>
</section>

<g:set scope="request" var="timeAfterInfos" value="${java.lang.System.currentTimeMillis()}" />
