<section class="card chart-card">
	<h2>${title}</h2>
	<g:if test="${items}">
		<g:set var="maxValue" value="${Math.max(items*.value.max() as int, 1)}" />
		<ol class="bar-chart">
			<g:set var="rank" value="${1}" />
			<g:set var="lastValue" value="${null}" />
			<g:each in="${items}" var="item" status="i">
				<g:set var="newRank" value="${item.value != lastValue}" />
				<g:if test="${newRank}"><g:set var="rank" value="${i + 1}" /></g:if>
				<li>
					<span class="bar-rank">${rank}</span>
					<span class="bar-label"><g:link controller="${item.link.controller}" action="${item.link.action}" id="${item.link.id}" params="${item.link.params}" title="${item.label}">${item.label}</g:link></span>
					<span class="bar-track"><span class="bar-fill" style="width: ${Math.round(item.value * 100 / maxValue)}%"></span></span>
					<span class="bar-value"><flexy:number value="${item.value}" /></span>
				</li>
				<g:set var="lastValue" value="${item.value}" />
			</g:each>
		</ol>
	</g:if>
	<g:else>
		<p class="muted"><g:message code="statistics.noData" /></p>
	</g:else>
</section>
