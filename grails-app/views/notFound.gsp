<!doctype html>
<html lang="${org.springframework.context.i18n.LocaleContextHolder.locale.language}">
<head>
	<meta name="layout" content="_none_" />
	<meta charset="UTF-8" />
	<meta name="viewport" content="width=device-width, initial-scale=1" />
	<meta name="theme-color" content="#10285c" />
	<title><g:message code="fx.error.notFound" /></title>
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
			<p class="status-code">404</p>
			<h1><g:message code="fx.error.notFound" /></h1>
			<p class="muted">${request.forwardURI?.encodeAsHTML()}</p>
			<div class="form-actions">
				<g:link controller="site" action="home" class="btn btn-primary"><g:message code="layout.backToHome"/></g:link>
			</div>
		</div>
	</main>
</body>
</html>
