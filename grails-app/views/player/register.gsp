<%@ page import="flexygames.User" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<title>
			<g:message code="register.title" />
		</title>
	</head>

	<body>
		<div class="fx-card fx-auth fx-auth--wide">
			<h1>
				<g:message code="register.title" default="Register" />
			</h1>
			<g:if test="${flash.message}">
				<div class="message">${flash.message}</div>
			</g:if>
			<g:if test="${flash.error}">
				<div class="errors">${flash.error}</div>
			</g:if>
			<g:hasErrors bean="${user}">
				<div class="errors">
					<g:renderErrors bean="${user}" as="list" />
				</div>
			</g:hasErrors>
			<%-- The two passwords and the two emails must match: checked in the page, the message shows under the field
				--%>
				<g:form method="post" class="fx-form" name="registerForm">
					<g:hiddenField name="id" value="${user?.id}" />
					<g:hiddenField name="version" value="${user?.version}" />
					<div class="fx-field ${hasErrors(bean: user, field: 'username', 'error')}">
						<label for="username">
							<g:message code="username" default="Username" /> <span class="required-mark">*</span>
						</label>
						<g:textField name="username" value="${user?.username}" autocomplete="username"
							autocapitalize="none" spellcheck="false" required="" />
						<p class="fx-hint">
							<g:message code="register.username.desc" />
						</p>
					</div>
					<div class="fx-form-grid fx-form-grid--2">
						<div class="fx-field">
							<label for="password">
								<g:message code="password" default="Password" /> <span class="required-mark">*</span>
							</label>
							<g:passwordField name="password" value="" autocomplete="new-password" minlength="4"
								required="" />
						</div>
						<div class="fx-field">
							<label for="passwordBis">
								<g:message code="fx.register.confirmPassword" /> <span class="required-mark">*</span>
							</label>
							<g:passwordField name="passwordBis" value="" autocomplete="new-password" required=""
								data-fx-same-as="password"
								data-fx-mismatch="${message(code: 'fx.register.passwordMismatch')}" />
						</div>
					</div>
					<p class="fx-hint">
						<g:message code="register.password.desc" />
					</p>
					<div class="fx-form-grid fx-form-grid--2">
						<div class="fx-field ${hasErrors(bean: user, field: 'email', 'error')}">
							<label for="email">
								<g:message code="player.email.label" default="Email" /> <span
									class="required-mark">*</span>
							</label>
							<input type="email" id="email" name="email" value="${user?.email?.encodeAsHTML()}"
								autocomplete="email" required />
						</div>
						<div class="fx-field">
							<label for="emailBis">
								<g:message code="fx.register.confirmEmail" /> <span class="required-mark">*</span>
							</label>
							<input type="email" id="emailBis" name="emailBis" value="${user?.email?.encodeAsHTML()}"
								autocomplete="email" required data-fx-same-as="email"
								data-fx-mismatch="${message(code: 'fx.register.emailMismatch')}" />
						</div>
					</div>
					<p class="fx-hint">
						<g:message code="register.email.desc" />
					</p>
					<div class="fx-field ${hasErrors(bean: user, field: 'firstName', 'error')}">
						<label for="firstName">
							<g:message code="firstName" default="Firstname" />
						</label>
						<g:textField name="firstName" value="${user?.firstName}" autocomplete="given-name" />
						<p class="fx-hint">
							<g:message code="register.firstname.desc" />
						</p>
					</div>
					<div class="fx-field">
						<label for="teamId">
							<g:message code="team" />
						</label>
						<g:select name="teamId" from="${flexygames.Team.list(sort:'name', order:'asc')}"
							noSelection="['':'']" optionKey="id" />
						<p class="fx-hint">
							<g:message code="register.team.desc" />
						</p>
					</div>
					<div class="fx-field ${hasErrors(bean: user, field: 'botChalenge', 'error')}">
						<label for="botChalenge">
							<g:message code="contact.botChalenge" /> <span class="required-mark">*</span>
						</label>
						<g:textField name="botChalenge" inputmode="numeric" required="" class="fx-input-short" />
					</div>
					<g:actionSubmit class="btn btn-primary fx-auth-submit" action="save"
						value="${message(code:'register')}" />
				</g:form>
		</div>
	</body>

	</html>