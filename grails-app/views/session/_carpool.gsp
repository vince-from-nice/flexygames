<div class="sessionZone">
	<div class="sessionZoneHeader" onclick="toggleDisplay('carpoolSummaryZone'); toggleDisplay('carpoolDetailedZone'); return false">
		<h2>
			<g:message code="session.show.carpool" />
		</h2>
		<span class="zone-hint"><g:message code="clickForShowOrHideDetails" /></span>
	</div>
	<div class="sessionZoneContent">
		<g:set var="defaultDisplayForSummaryZone" value="block" />
		<g:set var="defaultDisplayForDetailedZone" value="none" />
		<g:if test="${sessionInstance.date.getTime() > System.currentTimeMillis() || sessionInstance.carpoolProposals.size() > 0}">
			<g:set var="defaultDisplayForSummaryZone" value="none" />
			<g:set var="defaultDisplayForDetailedZone" value="block" />
		</g:if>
		<div id="carpoolSummaryZone" style="display: ${defaultDisplayForSummaryZone};">
			<table class="carpool-layout">
				<tr>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolProposals.size() > 0}" >
							<g:message code="session.show.carpool.carpoolProposalsNbr" args="[sessionInstance.carpoolProposals.size()]"/>:
							<g:each in="${sessionInstance.carpoolProposals}" var="proposal">
								<g:link controller="players">
									${proposal.driver.username}
								</g:link>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolProposal"/>
						</g:else>
					</td>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolRequests.size() > 0}" >
							<g:message code="session.show.carpool.carpoolRequestsNbr" args="[sessionInstance.getNumberOfNonApprovedCarpoolRequest(), sessionInstance.carpoolRequests.size()]"/>:
							<g:each in="${sessionInstance.carpoolRequests}" var="r">
								<g:link controller="players">
									${r.enquirer.username}
								</g:link>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolRequest"/>
						</g:else>
					</td>
				</tr>
			</table>
		</div>
		<div id="carpoolDetailedZone" style="display: ${defaultDisplayForDetailedZone};">
			<table class="carpool-layout">
				<tr>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolProposals.size() > 0}" >
							<g:message code="session.show.carpool.carpoolProposalsNbr" args="[sessionInstance.carpoolProposals.size()]"/> :
							<br>
							<br>
							<g:each in="${sessionInstance.carpoolProposals}" var="proposal">
								<g:form name="formOfCarpoolProposal${proposal.id}" class="carpool-card">
									<g:hiddenField name="id" value="${proposal.id}" />
									<g:hiddenField name="approvedRequestIds" value="" />
									<g:hiddenField name="seatIndexes" value="" />
									<div class="carpool-driver">
										<span class="avatar-cell"><g:render template="/common/avatar" model="[player:proposal.driver]" /></span>
										<span>
											<g:message code="session.show.carpool.proposal.userXCanTakeY" args="[proposal.driver.username, proposal.freePlaceNbr]"/>
											<g:if test="${proposal.carDescription}"><span class="muted">(${proposal.carDescription.encodeAsHTML()})</span></g:if>
										</span>
									</div>
									<div class="carpool-seats">
										<g:each in="${(1..proposal.freePlaceNbr).toList()}" var="i">
											<div class="carpool-seat">
												<div id="dropZoneForProposal${proposal.id}Seat${i}" class="carpoolProposalDropZone">
													<g:message code="session.show.carpool.proposal.seatNbr" args="[i]"/>
												</div>
												<label class="small muted" for="pickupTimeForProposal${proposal.id}Seat${i}"><g:message code="session.show.carpool.request.pickupTime"/></label>
												<g:field name="pickupTimeForProposal${proposal.id}Seat${i}" placeholder="" class="seat-time" />
											</div>
										</g:each>
									</div>
									<g:if test="${sessionIsManagedByCurrentUser || proposal.driver == request.currentUser}">
										<div class="buttons">
											<g:actionSubmit class="save" id="updateButtonForProposal${proposal.id}" action="updateCarpoolProposal" value="${message(code:'update')}" />
											<g:actionSubmit class="create" action="cancelAllCarpoolAcceptances" value="${message(code:'session.show.carpool.proposal.seatCancel')}"
													data-fx-confirm="${message(code:'session.show.carpool.proposal.areYouSureToReset')}"/>
											<g:actionSubmit class="delete" action="removeCarpoolProposal" value="${message(code:'delete')}"
													data-fx-confirm="${message(code:'session.show.carpool.proposal.areYouSureToDelete')}" />
										</div>
									</g:if>
								</g:form>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolProposal"/>
						</g:else>
					</td>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolRequests.size() > 0}" >
							<g:message code="session.show.carpool.carpoolRequestsNbr"
									   args="[sessionInstance.getNumberOfNonApprovedCarpoolRequest(), sessionInstance.carpoolRequests.size()]"/> :
							<br>
							<br>
							<g:set var="currentUserHasFreePlace" value="${sessionInstance.carpoolProposals.find { it.driver == request.currentUser }?.hasFreePlace()}" />
							<div class="carpoolRequestDropZone">
								<g:each in="${sessionInstance.carpoolRequests}" var="r">
									<div class="carpool-request-item">
										<div id="carpoolRequestOf${r.id}" class="draggableCarpoolRequest drag-drop carpool-request-card"
											<g:if test="${r.driver}">data-proposal="${r.driver.id}" data-pickup-time="${r.pickupTime?.encodeAsHTML()}"</g:if>>
											<img src="${resource(dir:'img/user',file:r.enquirer.avatarName)}" alt="Player avatar" />
											<g:set var="username" value="${r.enquirer.username}" />
											<g:if test="${username.length() > 8}">
												<g:set var="username" value="${username.substring(0, 7)}.." />
											</g:if>
											<br>
											<span class="carpool-request-name">${username}</span>
											<g:if test="${sessionIsManagedByCurrentUser || r.enquirer == request.currentUser}">
												<g:form action="removeCarpoolRequest" id="${r.id}" class="carpool-request-delete"
														data-fx-confirm="${message(code:'session.show.carpool.request.areYouSureToDelete')}">
													<button type="submit" class="fx-x" title="${message(code: 'delete')}" aria-label="${message(code: 'delete')}"><span aria-hidden="true">×</span></button>
												</g:form>
											</g:if>
											<g:if test="${r.pickupLocation}">
												<br>
												<span class="carpool-request-place">${r.pickupLocation.encodeAsHTML()}</span>
											</g:if>
										</div>
										<g:if test="${currentUserHasFreePlace && !r.driver}">
											<g:form action="acceptCarpoolRequest" id="${r.id}" class="carpool-request-accept">
												<button type="submit" class="fx-btn fx-btn--confirm" aria-label="${message(code: 'fx.carpool.acceptUser', args: [r.enquirer.username])}"><g:message code="fx.carpool.accept" /></button>
											</g:form>
										</g:if>
									</div>
								</g:each>
							</div>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolRequest"/>
						</g:else>
					</td>
				</tr>
				<tr>
					<td class="carpool-action carpool-offer">
						<shiro:notUser>
							<p><b><g:message code="session.show.carpool.proposal.needLogin" /></b></p>
						</shiro:notUser>
						<shiro:user>
						<g:form action="proposeCarpool" class="fx-form">
							<h3><g:message code="session.show.carpool.proposal.title" /></h3>
							<g:hiddenField name="id" value="${sessionInstance.id}" />
							<div class="fx-field">
								<label for="freePlaceNbr"><g:message code="fx.carpool.seats" /></label>
								<g:field name="freePlaceNbr" type="number" inputmode="numeric" value="3" required="" min="1" max="9" />
							</div>
							<div class="fx-field">
								<label for="carDescription"><g:message code="session.show.carpool.proposal.carDescription" /></label>
								<g:field name="carDescription" placeholder="ex : 307 grise" required="" maxlength="50" />
							</div>
							<g:actionSubmit class="save" action="addCarpoolProposal" value="${message(code:'session.show.carpool.proposal.validate')}"/>
						</g:form>
						</shiro:user>
					</td>
					<td class="carpool-action carpool-request">
						<shiro:notUser>
							<p><b><g:message code="session.show.carpool.request.needLogin" /></b></p>
						</shiro:notUser>
						<shiro:user>
						<g:form action="proposeCarpool" class="fx-form">
							<h3><g:message code="session.show.carpool.request.title" /></h3>
							<g:hiddenField name="id" value="${sessionInstance.id}" />
							<div class="fx-field">
								<label for="pickupLocation"><g:message code="session.show.carpool.request.pickupLocation" /></label>
								<g:field name="pickupLocation" placeholder="ex : devant le portail d'Air France" required="" maxlength="30" />
							</div>
							<g:actionSubmit class="save" action="addCarpoolRequest" value="${message(code:'session.show.carpool.request.validate')}" />
						</g:form>
						</shiro:user>
					</td>
				</tr>
			</table>
		</div>
	</div>
</div>
