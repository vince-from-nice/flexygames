<div class="sessionZone">
	<g:if test="${sessionInstance.carpoolProposals.size() > 0 && sessionInstance.carpoolRequests.size() > 0}">
		<script type="text/javascript">
			// On attend que tout le DOM soit complètement chargé afin que les éléments soient bien trouvables
			document.addEventListener("DOMContentLoaded", function (event) {
				//console.log("DOM fully loaded and parsed, adding restriction for composition drag and drop");
				initCarpoolRequestDragging();
				initApprovedCarpoolRequests(${ approvedCarpoolRequestIds.encodeAsJson() }, ${ relatedCarpoolProposalIds.encodeAsJson() }, ${ relatedSeatIndexes.encodeAsJson() }, ${ relatedPickupTimes.encodeAsJson() });
			});

			function initApprovedCarpoolRequests(approvedCarpoolRequestIds, relatedCarpoolProposalIds, relatedSeatIndex, relatedPickupTimes) {
				var nextFreeSeatNbr = new Map()
				for (var i = 0; i < approvedCarpoolRequestIds.length; i++) {
					var approvedCarpoolRequestId = approvedCarpoolRequestIds[i];
					var approvedCarpoolRequestElement = document.getElementById('carpoolRequestOf' + approvedCarpoolRequestId);
					var approvedCarpoolProposalId = relatedCarpoolProposalIds[i];
					var seatIndex = relatedSeatIndex[i];

					// Reset the approved request id into the form
					var proposalForm = document.forms['formOfCarpoolProposal' + approvedCarpoolProposalId];
					proposalForm['approvedRequestIds'].value = proposalForm['approvedRequestIds'].value + approvedCarpoolRequestId + ',';
					proposalForm['seatIndexes'].value = proposalForm['seatIndexes'].value + seatIndex + ',';

					// Determine a seat for that approved request
					if (nextFreeSeatNbr.get(approvedCarpoolProposalId)) {
						nextFreeSeatNbr.set(approvedCarpoolProposalId, nextFreeSeatNbr.get(approvedCarpoolProposalId) + 1);
					} else {
						nextFreeSeatNbr.set(approvedCarpoolProposalId, 1);
					}
					var seatNbr = nextFreeSeatNbr.get(approvedCarpoolProposalId);
					var seatElement = document.getElementById('dropZoneForProposal' + approvedCarpoolProposalId + 'Seat' + seatNbr);

					// Set the approved request position by moving it to its related seat
					var initialPosition = approvedCarpoolRequestElement.getBoundingClientRect();
					//console.log('position of carpool request ' + approvedCarpoolRequestId + ': ', initialPosition.top, initialPosition.right, initialPosition.bottom, initialPosition.left);
					var seatPosition = seatElement.getBoundingClientRect();
					//console.log('position of seat ' + seatNbr + ' of carpool approval ' + approvedCarpoolProposalId + ': ', seatPosition.top, seatPosition.right, seatPosition.bottom, seatPosition.left);
					moveCarpoolRequestElement(approvedCarpoolRequestElement, seatPosition.left - initialPosition.left + 9, seatPosition.top - initialPosition.top + 6)
					approvedCarpoolRequestElement.classList.remove('draggableCarpoolRequest');

					// Set the pickup time of the request inside the proposal form
					proposalForm['pickupTimeForProposal' + approvedCarpoolProposalId + 'Seat' + seatNbr].value = relatedPickupTimes[i];
				}
			}

			function initCarpoolRequestDragging() {
				interact('.draggableCarpoolRequest')
					.draggable({
						inertia: true,
						restrict: {
							endOnly: true,
							elementRect: { top: 0, left: 0, bottom: 1, right: 1 },
							restriction: '#carpoolZone',
						},
						onmove: carpoolRequestDragMoveListener,
						onend: function (event) {
							//var textEl = event.target.querySelector('p');
						}
					});
			}

			function carpoolRequestDragMoveListener(event, x, y) {
				moveCarpoolRequestElement(event.target, event.dx, event.dy);
			}

			function moveCarpoolRequestElement(target, x, y) {
				var x = (parseFloat(target.getAttribute('data-x')) || 0) + x;
				var y = (parseFloat(target.getAttribute('data-y')) || 0) + y;
				target.style.webkitTransform = target.style.transform = 'translate(' + x + 'px, ' + y + 'px)';
				target.setAttribute('data-x', x);
				target.setAttribute('data-y', y);
			}

			interact('.carpoolProposalDropZone').dropzone({
				accept: '.draggableCarpoolRequest',
				overlap: 1.0,
				ondropactivate: function (event) {
					event.target.classList.add('drop-active');
				},
				ondragenter: function (event) {
					var draggableElement = event.relatedTarget,
						dropzoneElement = event.target;
					dropzoneElement.classList.add('drop-target');
					draggableElement.classList.add('can-drop');
				},
				ondragleave: function (event) {
					event.target.classList.remove('drop-target');
					event.relatedTarget.classList.remove('can-drop');
				},
				ondrop: function (event) {
					var temp = event.target.id.substring('dropZoneForProposal'.length);
					var proposalId = temp.substring(0, temp.indexOf('Seat'))
					var seatIndex = event.target.id.substring(event.target.id.length - 1, event.target.id.length);
					var requestId = event.relatedTarget.id.substring('carpoolRequestOf'.length);
					var proposalForm = document.forms['formOfCarpoolProposal' + proposalId];
					// can be null if user drop on a non authorized proposal (button is not instancied)
					if (proposalForm == null) return
					proposalForm['approvedRequestIds'].value = proposalForm['approvedRequestIds'].value + requestId + ',';
					proposalForm['seatIndexes'].value = proposalForm['seatIndexes'].value + seatIndex + ',';
					//document.getElementById('updateButtonForProposal' + proposalId).style.display = "inline";;
				},
				ondropdeactivate: function (event) {
					event.target.classList.remove('drop-active');
					event.target.classList.remove('drop-target');
				}
			});

			// http://stackoverflow.com/questions/8840580/force-dom-redraw-refresh-on-chrome-mac
			var forceRedraw = function (element) {
				if (!element) { return; }
				var n = document.createTextNode(' ');
				var disp = element.style.display;  // don't worry about previous display style
				element.appendChild(n);
				element.style.display = 'none';
				setTimeout(function () {
					element.style.display = disp;
					n.parentNode.removeChild(n);
				}, 20); // you can play with this timeout to make it as short as possible
			}
		</script>
	</g:if>
	<div class="sessionZoneHeader"
		onclick="toggleDisplay('carpoolSummaryZone'); toggleDisplay('carpoolDetailedZone'); return false">
		<h2>
			<g:message code="session.show.carpool" />
		</h2>
		<span class="zone-hint">
			<g:message code="clickForShowOrHideDetails" />
		</span>
	</div>
	<div class="sessionZoneContent">
		<g:set var="defaultDisplayForSummaryZone" value="block" />
		<g:set var="defaultDisplayForDetailedZone" value="none" />
		<g:if
			test="${sessionInstance.date.getTime() > System.currentTimeMillis() || sessionInstance.carpoolProposals.size() > 0}">
			<g:set var="defaultDisplayForSummaryZone" value="none" />
			<g:set var="defaultDisplayForDetailedZone" value="block" />
		</g:if>
		<div id="carpoolSummaryZone" style="display: ${defaultDisplayForSummaryZone};">
			<table class="carpool-layout">
				<tr>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolProposals.size() > 0}">
							<g:message code="session.show.carpool.carpoolProposalsNbr"
								args="[sessionInstance.carpoolProposals.size()]" />:
							<g:each in="${sessionInstance.carpoolProposals}" var="proposal">
								<g:link controller="players">
									${proposal.driver.username}
								</g:link>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolProposal" />
						</g:else>
					</td>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolRequests.size() > 0}">
							<g:message code="session.show.carpool.carpoolRequestsNbr"
								args="[sessionInstance.getNumberOfNonApprovedCarpoolRequest(), sessionInstance.carpoolRequests.size()]" />
							:
							<g:each in="${sessionInstance.carpoolRequests}" var="r">
								<g:link controller="players">
									${r.enquirer.username}
								</g:link>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolRequest" />
						</g:else>
					</td>
				</tr>
			</table>
		</div>
		<div id="carpoolDetailedZone" style="display: ${defaultDisplayForDetailedZone};">
			<table class="carpool-layout">
				<tr>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolProposals.size() > 0}">
							<g:message code="session.show.carpool.carpoolProposalsNbr"
								args="[sessionInstance.carpoolProposals.size()]" /> :
							<br>
							<br>
							<g:each in="${sessionInstance.carpoolProposals}" var="proposal">
								<g:form name="formOfCarpoolProposal${proposal.id}" class="carpool-card">
									<g:hiddenField name="id" value="${proposal.id}" />
									<g:hiddenField name="approvedRequestIds" value="" />
									<g:hiddenField name="seatIndexes" value="" />
									<div class="carpool-driver">
										<span class="avatar-cell">
											<g:render template="/common/avatar" model="[player:proposal.driver]" />
										</span>
										<span>
											<g:message code="session.show.carpool.proposal.userXCanTakeY"
												args="[proposal.driver.username, proposal.freePlaceNbr]" />
											<g:if test="${proposal.carDescription}"><span
													class="muted">(${proposal.carDescription.encodeAsHTML()})</span>
											</g:if>
										</span>
									</div>
									<div class="carpool-seats">
										<g:each in="${(1..proposal.freePlaceNbr).toList()}" var="i">
											<div class="carpool-seat">
												<div id="dropZoneForProposal${proposal.id}Seat${i}"
													class="carpoolProposalDropZone">
													<g:message code="session.show.carpool.proposal.seatNbr"
														args="[i]" />
												</div>
												<label class="small muted"
													for="pickupTimeForProposal${proposal.id}Seat${i}">
													<g:message code="session.show.carpool.request.pickupTime" />
												</label>
												<g:field name="pickupTimeForProposal${proposal.id}Seat${i}"
													placeholder="" class="seat-time" />
											</div>
										</g:each>
									</div>
									<g:if
										test="${sessionIsManagedByCurrentUser || proposal.driver == request.currentUser}">
										<div class="buttons">
											<g:actionSubmit class="save" id="updateButtonForProposal${proposal.id}"
												action="updateCarpoolProposal" value="${message(code:'update')}" />
											<g:actionSubmit class="create" action="cancelAllCarpoolAcceptances"
												value="${message(code:'session.show.carpool.proposal.seatCancel')}"
												data-fx-confirm="${message(code:'session.show.carpool.proposal.areYouSureToReset')}" />
											<g:actionSubmit class="delete" action="removeCarpoolProposal"
												value="${message(code:'delete')}"
												data-fx-confirm="${message(code:'session.show.carpool.proposal.areYouSureToDelete')}" />
										</div>
									</g:if>
								</g:form>
							</g:each>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolProposal" />
						</g:else>
					</td>
					<td style="width: 50%">
						<g:if test="${sessionInstance.carpoolRequests.size() > 0}">
							<g:message code="session.show.carpool.carpoolRequestsNbr"
								args="[sessionInstance.getNumberOfNonApprovedCarpoolRequest(), sessionInstance.carpoolRequests.size()]" />
							:
							<br>
							<br>
							<div class="carpoolRequestDropZone">
								<g:each in="${sessionInstance.carpoolRequests}" var="r">
									<div id="carpoolRequestOf${r.id}"
										class="draggableCarpoolRequest drag-drop carpool-request-card">
										<img src="${resource(dir:'images/user',file:r.enquirer.avatarName)}"
											alt="Player avatar" />
										<g:set var="username" value="${r.enquirer.username}" />
										<g:if test="${username.length() > 8}">
											<g:set var="username" value="${username.substring(0, 7)}.." />
										</g:if>
										<br>
										<span class="carpool-request-name">${username}</span>
										<g:if
											test="${sessionIsManagedByCurrentUser || r.enquirer == request.currentUser}">
											<g:link action="removeCarpoolRequest" id="${r.id}" class="fx-x"
												title="${message(code: 'delete')}"
												aria-label="${message(code: 'delete')}"
												data-fx-confirm="${message(code:'session.show.carpool.request.areYouSureToDelete')}">
												<span aria-hidden="true">×</span>
											</g:link>
										</g:if>
										<g:if test="${r.pickupLocation}">
											<br>
											<span
												class="carpool-request-place">${r.pickupLocation.encodeAsHTML()}</span>
										</g:if>
									</div>
								</g:each>
							</div>
						</g:if>
						<g:else>
							<g:message code="session.show.carpool.noCarpoolRequest" />
						</g:else>
					</td>
				</tr>
				<tr>
					<td class="carpool-action carpool-offer">
						<shiro:notUser>
							<p><b>
									<g:message code="session.show.carpool.proposal.needLogin" />
								</b></p>
						</shiro:notUser>
						<shiro:user>
							<g:form action="proposeCarpool" class="fx-form">
								<h3>
									<g:message code="session.show.carpool.proposal.title" />
								</h3>
								<g:hiddenField name="id" value="${sessionInstance.id}" />
								<div class="fx-field">
									<label for="freePlaceNbr">
										<g:message code="fx.carpool.seats" />
									</label>
									<g:field name="freePlaceNbr" type="number" inputmode="numeric" value="3" required=""
										min="1" max="9" />
								</div>
								<div class="fx-field">
									<label for="carDescription">
										<g:message code="session.show.carpool.proposal.carDescription" />
									</label>
									<g:field name="carDescription" placeholder="ex : 307 grise" required=""
										maxlength="50" />
								</div>
								<g:actionSubmit class="save" action="addCarpoolProposal"
									value="${message(code:'session.show.carpool.proposal.validate')}" />
							</g:form>
						</shiro:user>
					</td>
					<td class="carpool-action carpool-request">
						<shiro:notUser>
							<p><b>
									<g:message code="session.show.carpool.request.needLogin" />
								</b></p>
						</shiro:notUser>
						<shiro:user>
							<g:form action="proposeCarpool" class="fx-form">
								<h3>
									<g:message code="session.show.carpool.request.title" />
								</h3>
								<g:hiddenField name="id" value="${sessionInstance.id}" />
								<div class="fx-field">
									<label for="pickupLocation">
										<g:message code="session.show.carpool.request.pickupLocation" />
									</label>
									<g:field name="pickupLocation" placeholder="ex : devant le portail d'Air France"
										required="" maxlength="30" />
								</div>
								<g:actionSubmit class="save" action="addCarpoolRequest"
									value="${message(code:'session.show.carpool.request.validate')}" />
							</g:form>
						</shiro:user>
					</td>
				</tr>
			</table>
		</div>
	</div>
</div>