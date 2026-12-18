<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
	</head>

	<body>
		<div class="fx-card fx-auth">
			<h1>
				<g:message code="resetPassword.title" />
			</h1>
			<g:if test="${flash.message}">
				<div class="message">${flash.message}</div>
			</g:if>
			<g:form action="refreshPassword" class="fx-form">
				<g:hiddenField name="id" value="${params.id}" />
				<g:hiddenField name="token" value="${params.token}" />
				<div class="fx-field">
					<label for="newPassword">
						<g:message code="resetPassword.newPassword" />
					</label>
					<g:passwordField name="newPassword" autocomplete="new-password" required="" />
				</div>
				<button type="submit" class="btn btn-primary fx-auth-submit">
					<g:message code="update" />
				</button>
			</g:form>
		</div>
	</body>

	</html>