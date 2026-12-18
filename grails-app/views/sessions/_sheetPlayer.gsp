<%-- One player of a scoresheet row: score is the number of goals or points already saved. --%>
	<li class="fx-sheet-player" data-player="${player.id}" data-score="${score}">
		<img src="${resource(dir: 'images/user', file: player.avatarName)}" alt="" loading="lazy" draggable="false" />
		<span class="fx-sheet-player-name">${(label ?: player.username).encodeAsHTML()}</span>
		<span class="fx-sheet-points" ${score ? '' : 'hidden' }>
			<g:render template="actionIcon" model="[goal: goal]" />
			<span data-fx-score>${score}</span>
		</span>
		<span class="fx-sheet-stepper">
			<button type="button" data-fx-minus
				aria-label="${message(code: goal ? 'fx.sheet.removeGoal' : 'fx.sheet.removePoint')}">−</button>
			<span data-fx-score>${score}</span>
			<button type="button" data-fx-plus
				aria-label="${message(code: goal ? 'fx.sheet.addGoal' : 'fx.sheet.addPoint')}">+</button>
		</span>
	</li>