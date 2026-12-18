<%@ page import="flexygames.Playground" %>
	<html>

	<head>
		<meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
		<g:render template="/common/layout" />
		<g:render template="mapAssets" />
	</head>

	<body>
		<div class="page-header">
			<h1>
				<g:message code="playground.list.title" />
			</h1>
		</div>
		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<p class="fx-hint fx-page-intro">
			<g:message code="playground.list.intro" />
		</p>

		<div class="map-layout">
			<section class="card map-card">
				<div id="map_canvas" class="map"></div>
			</section>
			<section>
				<nav class="fx-sort" aria-label="${message(code: 'fx.sort.by')}">
					<span class="fx-sort-label">
						<g:message code="fx.sort.by" />
					</span>
					<div class="fx-chips">
						<g:each in="${['city', 'name']}" var="property">
							<g:set var="isCurrent" value="${params.sort == property}" />
							<g:link action="list"
								params="[sort: property, order: (isCurrent && params.order != 'desc') ? 'desc' : 'asc']"
								class="fx-chip-link" aria-current="${isCurrent}">
								<g:message code="${property}" />
								<g:if test="${isCurrent}"><span aria-hidden="true">${params.order == 'desc' ? '↓' :
										'↑'}</span></g:if>
							</g:link>
						</g:each>
					</div>
				</nav>
				<ul class="fx-places">
					<g:each in="${playgroundInstanceList}" var="playgroundInstance">
						<li class="fx-place fx-linkcard">
							<span class="fx-place-main">
								<g:link action="show" id="${playgroundInstance.id}" class="fx-stretch fx-place-name">
									${fieldValue(bean: playgroundInstance, field: "name")}</g:link>
								<span class="fx-hint">${playgroundInstance.city}</span>
							</span>
							<span class="fx-place-count"><strong>${playgroundInstance.sessionsNbr}</strong>
								<g:message code="sessions" />
							</span>
						</li>
					</g:each>
				</ul>
				<g:if test="${playgroundInstanceTotal > params.int('max')}">
					<div class="pagination">
						<g:paginate total="${playgroundInstanceTotal}" />
					</div>
				</g:if>
			</section>
		</div>

		<script>
			flexyPlaygroundMap('map_canvas', [
				<g:each in="${playgroundInstanceList.findAll { it.latitude != null && it.longitude != null }}" var="p">
					{name: '${p.name?.encodeAsJavaScript()}', address: '${p.postalAddress?.encodeAsJavaScript()}', url: '${createLink(controller: 'playgrounds', action: 'show', id: p.id).encodeAsJavaScript()}', lon: ${p.longitude}, lat: ${p.latitude}},
				</g:each>
			]);
		</script>
	</body>

	</html>