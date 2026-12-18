<%-- Members of the team: one card per member, then the managers' tools --%>
	<ul class="fx-members">
		<g:each in="${teamInstance.memberships}" var="ms">
			<g:set var="u" value="${ms.user}" />
			<li class="fx-member fx-linkcard ${u.id == request.currentUser?.id ? 'is-me' : ''}">
				<img class="fx-member-avatar" src="${resource(dir: 'images/user', file: u.avatarName)}" alt=""
					loading="lazy" />
				<div class="fx-member-main">
					<div class="fx-member-top">
						<g:link controller="player" action="show" id="${u.id}" class="fx-stretch fx-member-name">
							${fieldValue(bean: u, field: "username")}</g:link>
						<g:if test="${u.id == request.currentUser?.id}"><span class="fx-me-badge">
								<g:message code="fx.participants.me" />
							</span></g:if>
						<span class="fx-tag ${ms.feesUpToDate ? 'is-ok' : 'is-ko'}">
							<g:message
								code="${ms.feesUpToDate ? 'team.show.membership.feesUpToDate' : 'team.show.membership.feesNotUpToDate'}" />
						</span>
					</div>
					<div class="fx-member-tags">
						<span class="fx-tag ${ms.regularForTraining ? 'is-regular' : ''}">
							<g:message code="training" /> ·
							<g:message code="${ms.regularForTraining ? 'regular' : 'tourist'}" />
						</span>
						<span class="fx-tag ${ms.regularForCompetition ? 'is-regular' : ''}">
							<g:message code="competition" /> ·
							<g:message code="${ms.regularForCompetition ? 'regular' : 'tourist'}" />
						</span>
					</div>
					<p class="fx-member-counters">
						<span><b>${u.participationCounter}</b>
							<g:message code="${u.participationCounter > 1 ? 'participations' : 'participation'}" />
						</span>
						<g:if test="${u.absenceCounter > 0}">
							<span class="fx-counter" style="--c: var(--s-UNDONE)"><b>${u.absenceCounter}</b>
								<g:message code="${u.absenceCounter > 1 ? 'absences' : 'absence'}" />
							</span>
						</g:if>
						<g:if test="${u.gateCrashCounter > 0}">
							<span class="fx-counter" style="--c: var(--s-DONE_BAD)"><b>${u.gateCrashCounter}</b>
								<g:message code="${u.gateCrashCounter > 1 ? 'gatecrashes' : 'gatecrash'}" />
							</span>
						</g:if>
						<g:if test="${u.delayCounter > 0}">
							<span class="fx-counter" style="--c: var(--s-DONE_LATE)"><b>${u.delayCounter}</b>
								<g:message code="${u.delayCounter > 1 ? 'delays' : 'delay'}" />
							</span>
						</g:if>
						<g:if test="${u.waitingListCounter > 0}">
							<span class="fx-counter" style="--c: var(--s-WAITING_LIST)"><b>${u.waitingListCounter}</b>
								<g:message code="waitinglists" />
							</span>
						</g:if>
						<span>
							<g:message code="player.show.scores.votes" /> <b>${u.voteCounter}</b>
						</span>
					</p>
				</div>
				<g:if test="${u.lastLogin}">
					<span class="fx-member-login" title="${message(code: 'lastLogin')}">
						<span class="fx-visually-hidden">
							<g:message code="lastLogin" /> :
						</span>
						<g:formatDate date="${u.lastLogin}" format="dd/MM/yyyy" />
					</span>
				</g:if>
			</li>
		</g:each>
	</ul>

	<g:if test="${teamIsManagedByCurrentUser}">
		<section class="fx-card fx-team-manage">
			<h2>
				<g:message code="management.membership.title" />
			</h2>

			<g:form controller="manager" class="fx-form">
				<p class="fx-hint">
					<g:message code="management.membership.updateMember.text" />
				</p>
				<div class="fx-form-grid">
					<div class="fx-field">
						<label for="membershipId">
							<g:message code="username" />
						</label>
						<g:select id="membershipId" name="id"
							from="${teamInstance.memberships.sort(false) { it.user.username.toLowerCase() }}"
							optionKey="id" optionValue="user" />
					</div>
					<div class="fx-field">
						<label for="regularForTraining">
							<g:message code="training" />
						</label>
						<select id="regularForTraining" name="regularForTraining">
							<option value="Regular">
								<g:message code="regular" />
							</option>
							<option value="Tourist">
								<g:message code="tourist" />
							</option>
						</select>
					</div>
					<div class="fx-field">
						<label for="regularForCompetition">
							<g:message code="competition" />
						</label>
						<select id="regularForCompetition" name="regularForCompetition">
							<option value="Regular">
								<g:message code="regular" />
							</option>
							<option value="Tourist">
								<g:message code="tourist" />
							</option>
						</select>
					</div>
					<div class="fx-field">
						<label for="feesUpToDate">
							<g:message code="subscription" />
						</label>
						<select id="feesUpToDate" name="feesUpToDate">
							<option value="UpToDate">
								<g:message code="management.membership.updateAllMembers.cotizOk" />
							</option>
							<option value="NotUpToDate">
								<g:message code="management.membership.updateAllMembers.cotizKo" />
							</option>
						</select>
					</div>
				</div>
				<div class="fx-form-actions">
					<g:actionSubmit action="updateMembership" class="btn btn-primary"
						value="${message(code:'update')}" />
					<g:actionSubmit action="removeMembership" class="fx-link-danger" value="${message(code:'delete')}"
						data-fx-confirm="${message(code:'management.membership.remove.warning')}" />
				</div>
			</g:form>

			<g:form controller="manager" class="fx-form">
				<g:hiddenField name="id" value="${teamInstance.id}" />
				<div class="fx-field">
					<label for="updateAllWith">
						<g:message code="management.membership.updateAllMembers.text" />
					</label>
					<select id="updateAllWith" name="with">
						<option value="cotizOk">
							<g:message code="management.membership.updateAllMembers.cotizOk" />
						</option>
						<option value="cotizKo">
							<g:message code="management.membership.updateAllMembers.cotizKo" />
						</option>
						<option value="regularForCompetition">
							<g:message code="management.membership.updateAllMembers.regularForCompetition" />
						</option>
						<option value="regularForTraining">
							<g:message code="management.membership.updateAllMembers.regularForTraining" />
						</option>
						<option value="touristForCompetition">
							<g:message code="management.membership.updateAllMembers.touristForCompetition" />
						</option>
						<option value="touristForTraining">
							<g:message code="management.membership.updateAllMembers.touristForTraining" />
						</option>
					</select>
				</div>
				<div class="fx-form-actions">
					<g:actionSubmit class="btn" action="updateAllMemberships"
						value="${message(code:'management.membership.updateAllMembers')}" />
				</div>
			</g:form>

			<div class="fx-form-actions">
				<g:link controller="manager" action="showAttendanceSheet" id="${teamInstance.id}" class="btn">
					<g:message code="management.attendenceSheets.showAttendanceSheets" />
				</g:link>
			</div>
		</section>
	</g:if>