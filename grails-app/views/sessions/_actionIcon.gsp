<%-- A goal for football and handball, a point for every other sport. --%>
	<g:if test="${goal}">
		<svg class="fx-action-icon" viewBox="0 0 24 24" aria-hidden="true">
			<circle cx="12" cy="12" r="8.2" fill="none" stroke="currentColor" stroke-width="1.8" />
			<path fill="currentColor" d="M12 7.2 13.5 8.35l.55 1.7H10.9l.55-1.7z" />
			<path fill="none" stroke="currentColor" stroke-width="1.3" stroke-linejoin="round"
				d="M8.4 12.2 9.55 14.9M15.6 12.2 14.45 14.9M9.6 10.9 7.8 9.4M14.4 10.9l1.8-1.5" />
		</svg>
	</g:if>
	<g:else>
		<svg class="fx-action-icon" viewBox="0 0 24 24" aria-hidden="true">
			<circle cx="12" cy="12" r="7.2" fill="none" stroke="currentColor" stroke-width="1.8" />
			<circle cx="12" cy="12" r="2.6" fill="currentColor" />
		</svg>
	</g:else>