<!doctype html>
<html lang="${org.springframework.context.i18n.LocaleContextHolder.locale.language}">
<head>
	<meta name="layout" content="_none_" />
	<meta charset="UTF-8" />
	<meta name="viewport" content="width=device-width, initial-scale=1" />
	<meta name="theme-color" content="#10285c" />
	<title><g:message code="fx.error.title" /></title>
	<link rel="icon" href="${resource(dir: 'img/logo', file: 'flexygames-icon-32x32.png')}" type="image/png" />
	<script src="${resource(dir: 'js', file: 'theme.js')}"></script>
	<link rel="stylesheet"
		href="${resource(dir: 'css', file: 'flexygames.css')}?v=${flexy.fileVersion(path: '/css/flexygames.css')}" />
</head>
<body>
	<header class="site-header">
		<div class="container header-bar">
			<a class="brand" href="${createLink(controller: 'site', action: 'home')}">
				<img src="${resource(dir: 'img/logo', file: 'flexygames-logo-274x80.png')}" alt="FlexyGames" width="137"
					height="40" />
			</a>
		</div>
	</header>
	<main class="container site-main">
		<div class="card form-card status-card">
			<p class="status-code">${request.'jakarta.servlet.error.status_code' ?: 500}</p>
			<h1><g:message code="fx.error.heading" /></h1>
			<p class="muted"><g:message code="fx.error.text" /></p>
			<div class="form-actions">
				<g:link controller="site" action="home" class="btn btn-primary"><g:message code="layout.backToHome"/></g:link>
			</div>
		</div>
		<%-- Exception details are for developers only: they reveal code and server paths. --%>
		<g:if env="development">
			<section class="card error-details">
				<h2>Error details</h2>
				<p>
					<strong>URI:</strong> ${request.'jakarta.servlet.error.request_uri'?.encodeAsHTML()}<br/>
					<strong>Message:</strong> ${request.'jakarta.servlet.error.message'?.encodeAsHTML()}
				</p>
				<g:if test="${exception}">
					<p>
						<strong>Exception:</strong> ${exception.message?.encodeAsHTML()}<br/>
						<strong>Caused by:</strong> ${exception.cause?.message?.encodeAsHTML()}<br/>
						<strong>Class:</strong> ${exception.className}, line ${exception.lineNumber}
					</p>
					<pre class="error-snippet"><g:each var="cs" in="${exception.codeSnippet}">${cs?.encodeAsHTML()}
</g:each></pre>
					<h3>Stack trace</h3>
					<pre class="error-stack"><g:each in="${exception.stackTraceLines}">${it.encodeAsHTML()}
</g:each></pre>
				</g:if>
			</section>
		</g:if>
	</main>
</body>
</html>
