<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
	</head>

	<body>
		<div class="fx-card fx-auth">
			<h1>
				<g:message code="remindPassword.title" />
			</h1>
			<g:if test="${flash.message}">
				<div class="message">${flash.message}</div>
			</g:if>
			<p class="fx-hint">
				<g:message code="remindPassword.info" />
			</p>
			<g:form action="sendPasswordReset" class="fx-form">
				<div class="fx-field">
					<label for="username">
						<g:message code="username" />
					</label>
					<g:textField name="username" autocomplete="username" />
					<p class="fx-hint">
						<g:message code="remindPassword.usernameTips" args="[cr]" />
					</p>
				</div>
				<p class="form-separator">
					<g:message code="or" />
				</p>
				<div class="fx-field">
					<label for="email">
						<g:message code="email" />
					</label>
					<input type="email" id="email" name="email" autocomplete="email" />
				</div>
				<button type="submit" class="btn btn-primary fx-auth-submit">
					<g:message code="send" />
				</button>
			</g:form>
		</div>
	</body>

	</html>