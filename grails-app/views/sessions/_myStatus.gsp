<%-- Current user's status, next to the places gauge: the chip opens the statuses he may switch to, and an unanswered
	invitation shows the Disponible / Forfait buttons --%>
	<g:set var="myPart" value="${sessionInstance.getParticipationOf(request.currentUser?.username)}" />
	<g:set var="isPast" value="${sessionInstance.date < new Date()}" />
	<section class="fx-card fx-mystatus" aria-labelledby="fxMyStatusTitle" data-fx-fold=".fx-mystatus-title">
		<div class="fx-mystatus-side">
			<div class="fx-mystatus-title">
				<span id="fxMyStatusTitle">
					<g:message code="fx.session.myStatus" />
				</span>
				<shiro:user>
					<fx:statusMenu participation="${myPart}" editable="${!isPast && !sessionInstance.canceled}"
						size="large" />
				</shiro:user>
			</div>
			<shiro:user>
				<g:if test="${myPart}">
					<g:if test="${!isPast && !sessionInstance.canceled}">
						<fx:statusActions participation="${myPart}" size="large" />
					</g:if>
					<g:set var="myMembership" value="${myPart.player.membershipInCurrentSession}" />
					<g:if test="${myMembership}">
						<span class="fx-fees ${myMembership.feesUpToDate ? 'is-ok' : 'is-ko'}">
							<g:message
								code="${myMembership.feesUpToDate ? 'team.show.membership.feesUpToDate' : 'team.show.membership.feesNotUpToDate'}" />
						</span>
					</g:if>
					<span class="fx-hint">
						<g:if test="${isPast}">
							<g:message code="fx.session.ended" />
						</g:if>
						<g:elseif test="${sessionInstance.lockingDate < new Date()}">
							<g:message code="fx.session.locked"
								args="[formatDate(date: sessionInstance.lockingDate, format: 'HH:mm')]" />
						</g:elseif>
						<g:else>
							<g:message code="fx.session.lockNote"
								args="[formatDate(date: sessionInstance.lockingDate, format: 'HH:mm')]" />
						</g:else>
					</span>
				</g:if>
				<g:else>
					<div class="fx-join">
						<span class="fx-hint">
							<g:message code="fx.session.notJoined" />
						</span>
						<g:form controller="sessions" action="join" method="post"
							data-fx-confirm="${message(code: 'session.show.participants.join.alert')}">
							<g:hiddenField name="id" value="${sessionInstance?.id}" />
							<button type="submit" class="btn btn-primary">
								<g:message code="session.show.participants.join" />
							</button>
						</g:form>
					</div>
				</g:else>
			</shiro:user>
			<shiro:notUser>
				<p class="fx-hint">
					<g:message code="fx.session.needLogin" />
				</p>
				<g:link controller="auth" action="login" class="btn btn-primary">
					<g:message code="logbox.login" />
				</g:link>
			</shiro:notUser>
		</div>
		<fx:gauge session="${sessionInstance}" />
	</section>