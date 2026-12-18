<html>

<head>
	<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
	<g:render template="/common/layout" />
</head>

<body>
	<div class="page-header">
		<h1>
			<g:message code="about.title" />
		</h1>
	</div>
	<section class="card prose">
		<p>
			<g:message code="about.text1" />
		</p>
		<p>
			<g:message code="about.text2" args="[createLink(controller: 'site', action: 'features')]" />
		</p>
		<br />
		<h1>
			<g:message code="about.managers" />
		</h1>
		<p>
			<g:message code="about.managers.text1" args="[createLink(controller: 'site', action: 'tutorial')]" />
		</p>
		<br />
		<h1>
			<g:message code="about.developers" />
		</h1>
		<p>
			<g:message code="about.developers.text1" />
		</p>
		<p>
			<g:message code="about.developers.text2" />
		</p>
		<p>
			<g:message code="about.developers.text3" />
		</p>
	</section>
</body>

</html>