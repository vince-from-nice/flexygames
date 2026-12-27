<dl class="fx-info">
	<div>
		<dt><g:message code="username" /></dt>
		<dd>
			<g:link controller="player" action="show" id="${player.id}">${player.username?.encodeAsHTML()}</g:link>
			<span class="fx-hint">#${player.id}</span>
		</dd>
	</div>
	<div>
		<dt><g:message code="firstName" /></dt>
		<dd>${player.firstName?.encodeAsHTML() ?: '—'}</dd>
	</div>
	<div>
		<dt><g:message code="lastName" /></dt>
		<dd>${player.lastName?.encodeAsHTML() ?: '—'}</dd>
	</div>
	<div>
		<dt><g:message code="email" /></dt>
		<dd>${player.email?.encodeAsHTML()}</dd>
	</div>
	<div>
		<dt><g:message code="registrationDate" /></dt>
		<dd><g:formatDate date="${player.registrationDate}" format="dd/MM/yyyy" /></dd>
	</div>
	<div>
		<dt><g:message code="lastLogin" /></dt>
		<dd>
			<g:if test="${player.lastLogin}">
				<g:formatDate date="${player.lastLogin}" format="dd/MM/yyyy HH:mm" />
			</g:if>
			<g:else>—</g:else>
		</dd>
	</div>
	<div>
		<dt><g:message code="admin.mergePlayers.participations" /></dt>
		<dd>${participations}</dd>
	</div>
</dl>
