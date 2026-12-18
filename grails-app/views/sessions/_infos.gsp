<g:if test="${sessionInstance.canceled}">
	<div class="cancel-banner">
		<strong>
			<g:message code="management.session.canceledByOn"
				args="[sessionInstance.cancelationUser, sessionInstance.cancelationDate]" />
		</strong>
		<g:if test="${sessionInstance.cancelationLog}">
			<p>${sessionInstance.cancelationLog}</p>
		</g:if>
	</div>
</g:if>

<div class="sessionZone">
	<div class="sessionZoneHeader"
		onclick="toggleDisplay('infosSummaryZone'); toggleDisplay('infosDetailedZone'); return false">
		<h2>
			<g:message code="informations" />
		</h2>
		<span class="zone-hint">
			<g:message code="clickForShowOrHideDetails" />
		</span>
	</div>
	<div class="sessionZoneContent">
		<div id="infosSummaryZone" style="display: none;"></div>
		<div id="infosDetailedZone" style="display: block;">
			<div class="info-grid">
				<dl class="facts">
					<div>
						<dt>
							<g:message code="session.show.date" />
						</dt>
						<dd>
							<strong class="capitalize">
								<g:formatDate date="${sessionInstance?.date}" format="EEEE dd MMMM yyyy" />
							</strong>
							<ol class="timeline">
								<%-- Each time with its icon: locking (with its explanation), meeting of the players,
									kick-off whistle, end --%>
									<li class="is-lock">
										<svg class="timeline-icon" viewBox="0 0 24 24" width="20" height="20"
											fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
											stroke-linejoin="round" aria-hidden="true">
											<rect width="18" height="11" x="3" y="11" rx="2" />
											<path d="M7 11V7a5 5 0 0 1 10 0v4" />
										</svg>
										<span>
											<g:message code="session.show.date.locking" />
											<span class="tooltip" tabindex="0" role="button"
												aria-label="${message(code: 'session.show.date.locking.whatisit')}">
												<span class="info-dot" aria-hidden="true">i</span><span
													class="tooltiptext">
													<g:message code="session.show.date.locking.infos" />
												</span>
											</span>
										</span>
										<strong>
											<g:formatDate date="${sessionInstance.lockingDate}" format="HH:mm" />
										</strong>
									</li>
									<li>
										<svg class="timeline-icon" viewBox="0 0 24 24" width="20" height="20"
											fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
											stroke-linejoin="round" aria-hidden="true">
											<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
											<circle cx="9" cy="7" r="4" />
											<path d="M22 21v-2a4 4 0 0 0-3-3.87" />
											<path d="M16 3.13a4 4 0 0 1 0 7.75" />
										</svg>
										<span>
											<g:message code="session.show.date.rdv" />
										</span> <strong>
											<g:formatDate date="${sessionInstance.rdvDate}" format="HH:mm" />
										</strong>
									</li>
									<li>
										<svg class="timeline-icon" viewBox="0 0 24 24" width="20" height="20"
											fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
											stroke-linejoin="round" aria-hidden="true">
											<circle cx="9" cy="14" r="7" />
											<path d="M9 7h13v5h-6.3" />
											<circle cx="9" cy="14" r="2" />
										</svg>
										<span>
											<g:message code="session.show.date.start" />
										</span> <strong>
											<g:formatDate date="${sessionInstance?.date}" format="HH:mm" />
										</strong>
									</li>
									<li>
										<svg class="timeline-icon" viewBox="0 0 24 24" width="20" height="20"
											fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
											stroke-linejoin="round" aria-hidden="true">
											<path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z" />
											<path d="M4 22v-7" />
										</svg>
										<span>
											<g:message code="session.show.date.end" />
										</span> <strong>
											<g:formatDate date="${sessionInstance.endDate}" format="HH:mm" />
										</strong>
									</li>
							</ol>
						</dd>
					</div>
					<div>
						<dt>
							<g:message code="${sessionInstance.group.social ? 'session.location' : 'playground'}"
								default="Playground" />
						</dt>
						<dd>
							<g:if test="${sessionInstance?.playground}">
								<strong>${sessionInstance.playground.encodeAsHTML()}</strong><br />
								<g:link controller="playgrounds" action="show" id="${sessionInstance.playground.id}">
									<g:message code="session.show.viewPlayground" />
								</g:link>
								<g:if test="${sessionInstance.customLocation}">
									<br /><span>${sessionInstance.customLocation.encodeAsHTML()}</span>
								</g:if>
							</g:if>
							<g:elseif test="${sessionInstance?.customLocation}">
								<g:if
									test="${sessionInstance.customLocation.startsWith('http://') || sessionInstance.customLocation.startsWith('https://')}">
									<a href="${sessionInstance.customLocation.encodeAsHTML()}" target="_blank"
										rel="noopener">${sessionInstance.customLocation.encodeAsHTML()}</a>
								</g:if>
								<g:else>
									<strong>${sessionInstance.customLocation.encodeAsHTML()}</strong><br />
									<a href="https://www.google.com/maps/search/?api=1&amp;query=${java.net.URLEncoder.encode(sessionInstance.customLocation, 'UTF-8')}"
										target="_blank" rel="noopener">
										<g:message code="session.show.viewOnMap" />
									</a>
								</g:else>
							</g:elseif>
							<g:else>
								<span class="muted">
									<g:message code="session.location.tbd" />
								</span>
							</g:else>
						</dd>
					</div>
					<div>
						<dt>
							<g:message code="managers" default="Manager(s)" />
						</dt>
						<dd>
							<g:each in="${sessionInstance.managers}" var="manager" status="i">${i > 0 ? ', ' : ''}
								<g:link controller="player" action="show" id="${manager.id}">${manager.encodeAsHTML()}
								</g:link>
							</g:each>
						</dd>
					</div>
					<g:if test="${sessionInstance.description}">
						<div>
							<dt>
								<g:message code="session.description" default="Description" />
							</dt>
							<dd>${fieldValue(bean: sessionInstance, field: "description")}</dd>
						</div>
					</g:if>
					<g:if test="${sessionInstance.extraFieldName && sessionInstance.extraFieldValue}">
						<div>
							<dt>${sessionInstance.extraFieldName}</dt>
							<dd>
								<g:set var="shortedExtraFieldValue"
									value="${sessionInstance.extraFieldValue.substring(0, Math.min(sessionInstance.extraFieldValue.length(), 50))}" />
								<g:if
									test="${sessionInstance.extraFieldValue.startsWith('http://') || sessionInstance.extraFieldValue.startsWith('https://')}">
									<a href="${fieldValue(bean: sessionInstance, field: "
										extraFieldValue")}">${shortedExtraFieldValue}</a>
								</g:if>
								<g:else>${shortedExtraFieldValue}</g:else>
							</dd>
						</div>
					</g:if>
				</dl>

				<div class="team-panel">
					<g:set var="defaultFirstTeam" value="${sessionInstance.group.defaultTeams?.first()}"
						scope="request" />
					<h3>
						<g:message code="session.show.relatedTeams" />
					</h3>
					<g:link controller="teams" action="show" id="${defaultFirstTeam.id}" class="fx-session-team">
						<flexy:teamLogo team="${defaultFirstTeam}" size="large" />
						<span class="fx-session-team-name">${defaultFirstTeam.encodeAsHTML()}</span>
					</g:link>
				</div>

				<g:render template="forecast" />

				<g:if test="${sessionInstance.imageUrl}">
					<div class="team-panel">
						<h3>
							<g:message code="session.show.gallery" />
						</h3>
						<a href="${sessionInstance.imageUrl}"><img class="gallery-image"
								src="${sessionInstance.imageUrl}" alt="Image" /></a>
						<g:if test="${sessionInstance.galleryUrl}">
							<p><a href="${sessionInstance.galleryUrl}">
									<g:message code="session.show.viewGallery" />
								</a></p>
						</g:if>
					</div>
				</g:if>
			</div>

			<g:if test="${sessionIsManagedByCurrentUser}">
				<g:form controller="manager" class="manager-actions">
					<g:hiddenField name="id" value="${sessionInstance?.id}" />
					<%-- Edit, duplicate (asks in how many days), cancel (asks for a message): phones get three equal
						tiles --%>
						<div class="buttons fx-session-actions">
							<button type="submit" class="fx-session-action is-primary" name="_action_editSession"
								value="editSession">
								<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
									stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
									<path d="M12 20h9" />
									<path d="M16.4 3.6a2.1 2.1 0 1 1 3 3L7 19l-4 1 1-4z" />
								</svg>
								<span>
									<g:message code="management.session.edit" />
								</span>
							</button>
							<button type="button" class="fx-session-action" aria-controls="duplicationForm"
								onclick="toggleDisplay('duplicationForm'); return false;">
								<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
									stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
									<rect width="14" height="14" x="8" y="8" rx="2" />
									<path d="M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2" />
								</svg>
								<span>
									<g:message code="management.session.duplicate" />
								</span>
							</button>
							<g:if test="${!sessionInstance.canceled}">
								<button type="button" class="fx-session-action is-danger"
									aria-controls="cancelationForm"
									onclick="toggleDisplay('cancelationForm'); return false;">
									<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
										stroke-width="2" stroke-linecap="round" stroke-linejoin="round"
										aria-hidden="true">
										<circle cx="12" cy="12" r="10" />
										<path d="m15 9-6 6M9 9l6 6" />
									</svg>
									<span>
										<g:message code="management.session.cancel" />
									</span>
								</button>
							</g:if>
						</div>
						<div id="duplicationForm" class="inline-form fx-session-action-form" style="display: none;">
							<label for="duplicationOffset">
								<g:message code="management.session.duplicationOffset" />
							</label>
							<div class="fx-session-action-row">
								<g:field type="number" name="duplicationOffset" value="7" />
								<button type="submit" class="btn btn-primary" name="_action_duplicateSession"
									value="duplicateSession">OK</button>
							</div>
						</div>
						<div id="cancelationForm" class="inline-form fx-session-action-form" style="display: none;">
							<label for="cancelationLog">
								<g:message code="management.session.cancelInfos" />
							</label>
							<g:textArea name="cancelationLog" rows="3"></g:textArea>
							<button type="submit" class="btn fx-btn-danger" name="_action_cancelSession"
								value="cancelSession">OK</button>
						</div>
				</g:form>
			</g:if>
		</div>
	</div>
</div>

<g:set scope="request" var="timeAfterInfos" value="${java.lang.System.currentTimeMillis()}" />