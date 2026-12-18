<%-- Weather at the playground for the session's start hour, filled in by flexygames-v2.js from Open-Meteo (free, no
	key), from the playground's coordinates. Only for a session in the next 7 days. --%>
	<g:set var="pg" value="${sessionInstance.playground}" />
	<g:if
		test="${pg?.latitude != null && pg?.longitude != null && sessionInstance.date > new Date() && sessionInstance.date < new Date() + 7}">
		<g:set var="weatherLabels" value="${[
		clear: message(code: 'fx.weather.clear'), partly: message(code: 'fx.weather.partly'), cloudy: message(code: 'fx.weather.cloudy'),
		fog: message(code: 'fx.weather.fog'), drizzle: message(code: 'fx.weather.drizzle'), rain: message(code: 'fx.weather.rain'),
		snow: message(code: 'fx.weather.snow'), showers: message(code: 'fx.weather.showers'), storm: message(code: 'fx.weather.storm'),
		gusts: message(code: 'fx.weather.gusts'), dirs: message(code: 'fx.weather.directions'),
		max: message(code: 'fx.weather.max'), min: message(code: 'fx.weather.min')
	]}" />
		<div class="forecast-panel">
			<h3>
				<g:message code="forecast" default="Forecast" />
			</h3>
			<div class="fx-weather" aria-live="polite" data-lat="${pg.latitude}" data-lng="${pg.longitude}"
				data-day="<g:formatDate date=" ${sessionInstance.date}" format="yyyy-MM-dd" />"
			data-hour="
			<g:formatDate date="${sessionInstance.date}" format="HH" />"
			data-labels="${(weatherLabels as grails.converters.JSON).toString().encodeAsHTML()}">
			<p class="fx-weather-place">${(pg.city ?: pg.name).encodeAsHTML()}</p>
			<p class="fx-hint fx-weather-wait">
				<g:message code="fx.weather.loading" />
			</p>
		</div>
		</div>
	</g:if>