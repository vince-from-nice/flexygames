<%-- Compositions: one pitch per composition, the players placed on it and the others on the bench. Managers place the
	players by dragging them, or on a phone by tapping a player then a spot of the pitch. Positions are stored per mille
	of the pitch width and height (0 to 1000); a player without a position in that range, such as one of the
	compositions made with the former editor, waits on the bench. --%>
	<%-- A 2nd pitch when players are accepted on it; it is proposed once the main pitch has its composition --%>
		<g:set var="hasSecondPitch"
			value="${sessionInstance.participations.any { it.statusCode == flexygames.Participation.Status.APPROVED_EXTRA.code }}" />
		<g:set var="secondPitchExpected"
			value="${hasSecondPitch && sessionInstance.compositions.any { (it.field ?: 1) == 1 } && !sessionInstance.compositions.any { it.field == 2 }}" />
		<%-- Default format: half of the players accepted on that pitch (or of the group's maximum). An official match
			(competition group) lines up one team, so the format follows the whole pool. Volleyball defaults to 4
			against 4; other sports stay between 5 and 11. --%>
			<g:set var="acceptedOnPitch"
				value="${sessionInstance.participations.count { it.statusCode in flexygames.Composition.eligibleStatusesFor(secondPitchExpected ? 2 : 1) }}" />
			<g:set var="isVolley" value="${sessionInstance.type?.name == 'Volleyball'}" />
			<g:set var="defaultSingleTeam" value="${sessionInstance.group?.competition == true}" />
			<g:set var="pool"
				value="${acceptedOnPitch >= 10 ? acceptedOnPitch : (sessionInstance.group.defaultMaxPlayerNbr ?: 10)}" />
			<g:set var="perTeam" value="${defaultSingleTeam ? pool : (int) (pool / 2)}" />
			<g:set var="defaultPlayersPerTeam" value="${isVolley ? 4 : Math.max(5, Math.min(11, perTeam))}" />
			<%-- A guest goes by the first name typed for him in this session ("Romain"), never by his shared account
				--%>
				<g:set var="guestNames"
					value="${sessionInstance.participations.findAll { it.player.guest }.collectEntries { [(it.player.id): it.playerName()] }}" />
				<section class="fx-card fx-compos" data-fx-fold>
					<div class="fx-section-head">
						<h2>
							<g:message code="session.show.compositions" />
						</h2>
						<g:if test="${sessionIsManagedByCurrentUser}">
							<details class="fx-compo-new">
								<summary class="btn btn-primary fx-btn-small">
									<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor"
										stroke-width="2.4" stroke-linecap="round" aria-hidden="true">
										<path d="M12 5v14M5 12h14" />
									</svg>
									<g:message code="fx.compo.add" />
								</summary>
								<g:form controller="manager" action="addComposition" method="post"
									class="fx-form fx-compo-new-form">
									<g:hiddenField name="id" value="${sessionInstance.id}" />
									<div class="fx-field">
										<label for="compoFormat${sessionInstance.id}">
											<g:message code="fx.compo.formatLabel" />
										</label>
										<select id="compoFormat${sessionInstance.id}" name="playersPerTeam">
											<g:each in="${4..11}" var="n">
												<option value="${n}" ${n==defaultPlayersPerTeam ? 'selected' : '' }>
													<g:message code="fx.compo.format" args="[n]" />
												</option>
											</g:each>
											<option value="">
												<g:message code="fx.compo.free" />
											</option>
										</select>
									</div>
									<div class="fx-field">
										<label for="compoSides${sessionInstance.id}">
											<g:message code="fx.compo.sides" />
										</label>
										<select id="compoSides${sessionInstance.id}" name="singleTeam">
											<option value="false" ${defaultSingleTeam ? '' : 'selected' }>
												<g:message code="fx.compo.twoTeams" />
											</option>
											<option value="true" ${defaultSingleTeam ? 'selected' : '' }>
												<g:message code="fx.compo.singleTeam" />
											</option>
										</select>
									</div>
									<g:if test="${hasSecondPitch}">
										<div class="fx-field">
											<label for="compoField${sessionInstance.id}">
												<g:message code="fx.compo.fieldLabel" />
											</label>
											<select id="compoField${sessionInstance.id}" name="field">
												<option value="1" ${secondPitchExpected ? '' : 'selected' }>
													<g:message code="fx.compo.field.1" />
												</option>
												<option value="2" ${secondPitchExpected ? 'selected' : '' }>
													<g:message code="fx.compo.field.2" />
												</option>
											</select>
										</div>
									</g:if>
									<label class="fx-check">
										<input type="checkbox" name="autoPlace" value="true" />
										<span>
											<g:message code="fx.compo.autoPlace" />
										</span>
									</label>
									<p class="fx-hint">
										<g:message code="fx.compo.createHint" />
									</p>
									<button type="submit" class="btn btn-primary">
										<g:message code="fx.compo.create" />
									</button>
								</g:form>
							</details>
						</g:if>
					</div>

					<g:if test="${!sessionInstance.compositions}">
						<p class="fx-hint">
							<g:message code="session.show.compositions.noComposition" />
						</p>
						<g:if test="${sessionIsManagedByCurrentUser}">
							<p class="fx-hint">
								<g:message code="fx.compo.howTo" />
							</p>
						</g:if>
					</g:if>

					<div class="fx-compo-list">
						<g:each in="${sessionInstance.compositions}" var="composition">
							<g:set var="eligiblePlayers" value="${composition.eligiblePlayers}" />
							<g:set var="placed"
								value="${composition.items.findAll { it.player in eligiblePlayers && it.x > 0 && it.x < 1000 && it.y > 0 && it.y < 1000 }}" />
							<g:set var="placedPlayers" value="${placed*.player}" />
							<g:set var="bench" value="${eligiblePlayers.findAll { !(it in placedPlayers) }}" />
							<article class="fx-compo" data-fx-compo id="compo-${composition.id}"
								data-single-team="${composition.singleTeam ? 'true' : 'false'}">
								<g:form controller="manager" action="updateComposition" method="post"
									class="fx-compo-form">
									<g:hiddenField name="id" value="${composition.id}" />
									<input type="hidden" name="data" value="" />
									<header class="fx-compo-head">
										<div class="fx-compo-name">
											<h3 data-fx-compo-title>${composition.description?.encodeAsHTML() ?:
												message(code: 'session.show.compositions')}</h3>
											<g:if test="${sessionIsManagedByCurrentUser}">
												<label class="fx-compo-rename">
													<span class="fx-visually-hidden">
														<g:message code="fx.compo.name" />
													</span>
													<input type="text" name="description" maxlength="100"
														value="${composition.description?.encodeAsHTML()}" />
												</label>
											</g:if>
											<span class="fx-hint">
												<g:message code="fx.compo.lastUpdate"
													args="[composition.lastUpdater, flexy.humanDate(date: composition.lastUpdate.time)]" />
											</span>
										</div>
										<g:if test="${sessionIsManagedByCurrentUser}">
											<button type="button" class="btn fx-btn-small fx-compo-edit"
												data-fx-compo-edit>
												<g:message code="fx.compo.edit" />
											</button>
										</g:if>
									</header>

									<p class="fx-compo-help fx-hint">
										<g:message code="fx.compo.help" />
									</p>

									<g:set var="teamALabel"
										value="${composition.teamAName?.trim() ?: message(code: 'fx.compo.teamA')}" />
									<g:set var="teamBLabel"
										value="${composition.teamBName?.trim() ?: message(code: 'fx.compo.teamB')}" />
									<div class="fx-board">
										<div class="fx-side fx-side--b">
											<strong class="fx-side-label">${teamBLabel.encodeAsHTML()}</strong>
											<g:if test="${sessionIsManagedByCurrentUser}">
												<label class="fx-side-edit">
													<span class="fx-visually-hidden">
														<g:message code="fx.compo.teamBName" />
													</span>
													<input type="text" name="teamBName" maxlength="40"
														autocomplete="off"
														value="${composition.teamBName?.encodeAsHTML()}"
														placeholder="${message(code: 'fx.compo.teamBPlaceholder').encodeAsHTML()}" />
												</label>
											</g:if>
											<g:if test="${composition.singleTeam}">
												<p class="fx-side-hint fx-hint">
													<g:message code="fx.compo.opponentHint" />
												</p>
											</g:if>
										</div>
										<div class="fx-pitch ${isVolley ? 'fx-pitch--volley' : 'fx-pitch--foot'}"
											data-fx-pitch>
											<svg class="fx-pitch-lines" viewBox="0 0 400 600" preserveAspectRatio="none"
												aria-hidden="true">
												<g fill="none" stroke="currentColor" stroke-width="2.5">
													<g:if test="${isVolley}">
														<rect x="40" y="30" width="320" height="540" />
														<line x1="20" y1="300" x2="380" y2="300" stroke-width="5" />
														<line x1="40" y1="210" x2="360" y2="210" />
														<line x1="40" y1="390" x2="360" y2="390" />
													</g:if>
													<g:else>
														<rect x="20" y="20" width="360" height="560" rx="4" />
														<line x1="20" y1="300" x2="380" y2="300" />
														<circle cx="200" cy="300" r="48" />
														<rect x="110" y="20" width="180" height="80" />
														<rect x="155" y="20" width="90" height="30" />
														<rect x="110" y="500" width="180" height="80" />
														<rect x="155" y="550" width="90" height="30" />
													</g:else>
												</g>
											</svg>
											<g:each in="${composition.spots}" var="spot">
												<span class="fx-spot fx-spot--team${spot[2]}" data-x="${spot[0]}"
													data-y="${spot[1]}" data-team="${spot[2]}"
													style="left: ${spot[0] / 10}%; top: ${spot[1] / 10}%;"
													title="${message(code: 'fx.compo.spot')}"></span>
											</g:each>
											<g:each in="${placed}" var="item">
												<g:render template="compositionToken"
													model="[player: item.player, x: item.x, y: item.y, teamA: item.onTeamA, label: guestNames[item.player.id]]" />
											</g:each>
										</div>
										<div class="fx-side fx-side--a">
											<strong class="fx-side-label">${teamALabel.encodeAsHTML()}</strong>
											<g:if test="${sessionIsManagedByCurrentUser}">
												<label class="fx-side-edit">
													<span class="fx-visually-hidden">
														<g:message code="fx.compo.teamAName" />
													</span>
													<input type="text" name="teamAName" maxlength="40"
														autocomplete="off"
														value="${composition.teamAName?.encodeAsHTML()}"
														placeholder="${message(code: 'fx.compo.teamAPlaceholder').encodeAsHTML()}" />
												</label>
											</g:if>
										</div>
									</div>

									<div class="fx-bench" data-fx-bench>
										<h4>
											<g:message code="session.show.compositions.bench" /> <span
												class="fx-tab-count">${bench.size()}</span>
										</h4>
										<div class="fx-bench-players">
											<g:each in="${bench}" var="player">
												<g:render template="compositionToken"
													model="[player: player, x: null, y: null, label: guestNames[player.id]]" />
											</g:each>
										</div>
									</div>

									<g:if test="${sessionIsManagedByCurrentUser}">
										<div class="fx-compo-actions">
											<button type="submit" class="btn btn-primary">
												<g:message code="save" />
											</button>
											<button type="button" class="btn" data-fx-compo-cancel>
												<g:message code="cancel" />
											</button>
										</div>
									</g:if>
								</g:form>
								<g:if test="${sessionIsManagedByCurrentUser}">
									<g:form controller="manager" action="deleteComposition" method="post"
										class="fx-compo-delete"
										data-fx-confirm="${message(code: 'management.compositions.areYouSureToDelete')}">
										<g:hiddenField name="id" value="${composition.id}" />
										<button type="submit" class="fx-link-danger">
											<g:message code="fx.compo.delete" />
										</button>
									</g:form>
								</g:if>
							</article>
						</g:each>
					</div>
				</section>