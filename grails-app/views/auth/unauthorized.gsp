<!doctype html>
<html>

<head>
	<title>
		<g:message code="fx.unauthorized.title" />
	</title>
	<g:render template="/common/layout" />
</head>

<body>
	<div class="card form-card status-card">
		<p class="status-code">403</p>
		<h1>
			<g:message code="fx.unauthorized.title" />
		</h1>
		<p>
			<g:if test="${targetUri}">
				<g:message code="fx.unauthorized.page" /> <code>${targetUri?.encodeAsHTML()}</code>
			</g:if>
			<g:else>
				<g:message code="fx.unauthorized.resource" />
			</g:else>
		</p>
		<g:if test="${msg}">
			<p class="muted">
				<g:message code="fx.unauthorized.message" /> ${msg?.encodeAsHTML()}
			</p>
		</g:if>
		<shiro:isLoggedIn>
			<p class="muted">
				<g:message code="fx.unauthorized.signedInAs" /> <strong>
					<shiro:principal />
				</strong>
			</p>
			<div class="form-actions">
				<g:link controller="site" action="home" class="btn btn-primary">
					<g:message code="layout.backToHome" />
				</g:link>
				<g:link controller="auth" action="signOut" class="btn btn-ghost">
					<g:message code="logbox.logout" />
				</g:link>
			</div>
		</shiro:isLoggedIn>
		<shiro:isNotLoggedIn>
			<p class="muted">
				<g:message code="fx.unauthorized.notSignedIn" />
			</p>
			<div class="form-actions">
				<g:link controller="auth" action="login" params="[targetUri: targetUri]" class="btn btn-primary">
					<g:message code="logbox.login" />
				</g:link>
				<g:link controller="site" action="home" class="btn btn-ghost">
					<g:message code="layout.backToHome" />
				</g:link>
			</div>
		</shiro:isNotLoggedIn>
	</div>
</body>

</html>