<html>
<head>
	<title><g:message code="admin.inactiveUsers.previewTitle" /></title>
</head>
<body>
	<div class="fx-admin-page">
		<section class="fx-welcome fx-admin-hero">
			<h1><g:message code="admin.inactiveUsers.previewTitle" /></h1>
		</section>

		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>

		<section class="fx-card">
			<p class="fx-hint">
				<g:message code="admin.inactiveUsers.previewHint" args="[months]" />
			</p>
			<p class="fx-hint">
				<g:message code="admin.inactiveUsers.cutoff" />
				<g:formatDate date="${cutoff}" format="dd/MM/yyyy" />
			</p>
			<p class="fx-admin-results-count">
				<g:message code="admin.inactiveUsers.count" args="[userCount]" />
			</p>

			<g:if test="${users}">
				<div class="table-wrap fx-admin-inactive-list">
					<table class="flexyTab">
						<thead>
							<tr>
								<th><g:message code="username" /></th>
								<th><g:message code="firstName" /></th>
								<th><g:message code="lastName" /></th>
								<th><g:message code="email" /></th>
								<th><g:message code="registrationDate" /></th>
							</tr>
						</thead>
						<tbody>
							<g:each in="${users}" var="u">
								<tr>
									<td>
										<g:link controller="player" action="show" id="${u.id}">${u.username?.encodeAsHTML()}</g:link>
									</td>
									<td>${u.firstName?.encodeAsHTML()}</td>
									<td>${u.lastName?.encodeAsHTML()}</td>
									<td>${u.email?.encodeAsHTML()}</td>
									<td><g:formatDate date="${u.registrationDate}" format="dd/MM/yyyy" /></td>
								</tr>
							</g:each>
						</tbody>
					</table>
				</div>
			</g:if>

			<div class="fx-admin-inactive-actions">
				<g:link controller="admin" action="index" class="btn">
					<g:message code="admin.inactiveUsers.back" />
				</g:link>
				<g:if test="${userCount}">
					<g:form controller="admin" action="deleteInactiveUsers" method="post" class="fx-form">
						<g:hiddenField name="months" value="${months}" />
						<button type="submit" class="btn fx-btn-danger"
							onclick="return confirm('${message(code: 'admin.inactiveUsers.confirm', args: [userCount]).encodeAsJavaScript()}');">
							<g:message code="admin.inactiveUsers.delete" args="[userCount]" />
						</button>
					</g:form>
				</g:if>
			</div>
		</section>
	</div>
</body>
</html>
