<dl class="fx-info">
	<div>
		<dt>
			<g:message code="firstName" default="First Name" />
		</dt>
		<dd>${fieldValue(bean: playerInstance, field: "firstName") ?: '–'}</dd>
	</div>
	<div>
		<dt>
			<g:message code="lastName" default="Last Name" />
		</dt>
		<dd>${fieldValue(bean: playerInstance, field: "lastName") ?: '–'}</dd>
	</div>
	<div>
		<dt>
			<g:message code="company" default="Company" />
		</dt>
		<dd>${fieldValue(bean: playerInstance, field: "company") ?: '–'}</dd>
	</div>
	<div>
		<dt>
			<g:message code="city" default="City" />
		</dt>
		<dd>${fieldValue(bean: playerInstance, field: "city") ?: '–'}</dd>
	</div>
	<div>
		<dt>
			<g:message code="birthYear" default="Year Date" />
		</dt>
		<dd>${playerInstance?.yearBirthDate ?: '–'}</dd>
	</div>
	<g:if test="${playerInstance.isManagedBy(request.currentUser?.username)}">
		<div>
			<dt>
				<g:message code="email" default="Email" />
			</dt>
			<dd><a href="mailto:${playerInstance.email}">${fieldValue(bean: playerInstance, field: "email")}</a></dd>
		</div>
	</g:if>
</dl>