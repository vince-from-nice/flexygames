<%-- One team of a scoresheet: its name, its players and the goals or points with no player. --%>
	<section class="fx-sheet-team fx-sheet-team--${side} ${ahead ? 'is-ahead' : ''} ${behind ? 'is-behind' : ''}">
		<h4>
			<span class="fx-sheet-team-label">${defaultLabel.encodeAsHTML()}</span>
			<g:if test="${managed}">
				<label class="fx-sheet-team-edit">
					<span class="fx-visually-hidden">
						<g:message code="${side == 'a' ? 'fx.sheet.teamAName' : 'fx.sheet.teamBName'}" />
					</span>
					<input type="text" name="${side == 'a' ? 'teamAName' : 'teamBName'}" maxlength="40"
						autocomplete="off" value="${storedName?.encodeAsHTML()}"
						placeholder="${defaultLabel.encodeAsHTML()}" />
				</label>
			</g:if>
			<span class="fx-sheet-team-score" data-fx-total="${side}">${total}</span>
		</h4>
		<ul class="fx-sheet-players ${players ? '' : 'is-empty'}" data-fx-zone="${side}">
			<g:each in="${players}" var="player">
				<g:render template="sheetPlayer"
					model="[player: player, score: scores[player.id] ?: 0, label: guestNames[player.id], goal: goal]" />
			</g:each>
		</ul>
		<p class="fx-sheet-empty">
			<g:message code="fx.sheet.empty" />
		</p>
		<div class="fx-sheet-team-actions ${unattributed ? 'is-scored' : ''}">
			<span class="fx-sheet-team-actions-label">
				<g:message code="${goal ? 'fx.sheet.teamGoals' : 'fx.sheet.teamPoints'}" />
			</span>
			<span class="fx-sheet-points">
				<g:render template="actionIcon" model="[goal: goal]" /><span data-fx-score>${unattributed}</span>
			</span>
			<span class="fx-sheet-stepper" data-fx-unattributed="${side}" data-score="${unattributed}">
				<button type="button" data-fx-minus
					aria-label="${message(code: goal ? 'fx.sheet.removeGoal' : 'fx.sheet.removePoint')}">−</button>
				<span data-fx-score>${unattributed}</span>
				<button type="button" data-fx-plus
					aria-label="${message(code: goal ? 'fx.sheet.addGoal' : 'fx.sheet.addPoint')}">+</button>
			</span>
		</div>
	</section>