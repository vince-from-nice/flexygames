<%@ page import="flexygames.Participation" %>
    <%-- Manager tools under the participants: invitations, messages and status updates, as three groups of actions. One
        form for all of them (each button names its action); the players ticked in the list above belong to it. A
        sub-panel (a team member to invite, the customized message) opens under its button. --%>
        <summary class="fx-manage-title">
            <g:message code="management.title" />
            <svg class="fx-chevron" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="m6 9 6 6 6-6" />
            </svg>
        </summary>
        <g:form name="managementForm" controller="manager" class="fx-manage-form">
            <g:hiddenField name="id" value="${sessionInstance?.id}" />
            <g:hiddenField name="messageType" value="email" />

            <%-- Invitations --%>
                <section class="fx-manage-group">
                    <h4>
                        <g:message code="management.participations.invite" />
                    </h4>
                    <div class="fx-manage-actions">
                        <details class="fx-manage-more">
                            <summary class="fx-manage-btn">
                                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                    stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                    <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                                    <circle cx="9" cy="7" r="4" />
                                    <path d="M19 8v6M22 11h-6" />
                                </svg>
                                <span>
                                    <g:message code="management.participations.requestInternalPlayer" />
                                </span>
                            </summary>
                            <div class="fx-manage-panel fx-manage-inline">
                                <label class="fx-field">
                                    <span>
                                        <g:message code="player" />
                                    </span>
                                    <g:select name="internalUserId"
                                        from="${sessionInstance.group.defaultTeams.first().members}" optionKey="id"
                                        noSelection="['': '']" />
                                </label>
                                <button type="submit" class="btn btn-primary" name="_action_requestExtraPlayer"
                                    value="requestExtraPlayer">
                                    <g:message code="fx.manage.invite" />
                                </button>
                            </div>
                        </details>
                        <button type="submit" class="fx-manage-btn" name="_action_requestAllRegulars"
                            value="requestAllRegulars">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                                <circle cx="9" cy="7" r="4" />
                                <path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" />
                                <path d="M19 8v6M22 11h-6" />
                            </svg>
                            <span>
                                <g:message code="management.participations.requestAllRegulars" />
                            </span>
                        </button>
                        <button type="submit" class="fx-manage-btn" name="_action_requestAllTourists"
                            value="requestAllTourists">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                                <circle cx="9" cy="7" r="4" />
                                <path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" />
                                <path d="M19 8v6M22 11h-6" />
                            </svg>
                            <span>
                                <g:message code="management.participations.requestAllTourists" />
                            </span>
                        </button>
                    </div>
                </section>

                <%-- Messages --%>
                    <section class="fx-manage-group">
                        <h4>
                            <g:message code="management.participations.send" />
                        </h4>
                        <div class="fx-manage-actions">
                            <details class="fx-manage-more">
                                <summary class="fx-manage-btn">
                                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                        stroke-width="2" stroke-linecap="round" stroke-linejoin="round"
                                        aria-hidden="true">
                                        <rect width="20" height="16" x="2" y="4" rx="2" />
                                        <path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7" />
                                    </svg>
                                    <span>
                                        <g:message code="management.participations.sendCustomizedMessage" />
                                    </span>
                                </summary>
                                <div class="fx-manage-panel">
                                    <fieldset class="fx-manage-recipients">
                                        <legend>
                                            <g:message code="fx.manage.recipients" />
                                        </legend>
                                        <label class="fx-check"><input type="radio" name="recipients"
                                                value="ONE_PARTICIPANT" checked> <span>
                                                <g:message code="management.participations.sendToSpecificParticipant" />
                                            </span></label>
                                        <g:select name="recipientId"
                                            from="${sessionInstance.participations*.player.findAll { !it.guest }}"
                                            optionKey="id" aria-label="${message(code: 'player')}"
                                            class="fx-manage-recipient" />
                                        <label class="fx-check"><input type="radio" name="recipients"
                                                value="AVAILABLE_PARTICIPANTS"> <span>
                                                <g:message
                                                    code="management.participations.sendToAllParticipantsAvailable" />
                                            </span></label>
                                        <label class="fx-check"><input type="radio" name="recipients"
                                                value="ALL_PARTICIPANTS"> <span>
                                                <g:message code="management.participations.sendToAllParticipants" />
                                            </span></label>
                                    </fieldset>
                                    <label class="fx-field">
                                        <span>
                                            <g:message code="fx.manage.message" />
                                        </span>
                                        <g:textArea name="message" rows="4" />
                                    </label>
                                    <button type="submit" class="btn btn-primary" name="_action_sendMessage"
                                        value="sendMessage">
                                        <g:message code="fx.manage.sendMessage" />
                                    </button>
                                </div>
                            </details>
                            <button type="submit" class="fx-manage-btn" name="_action_sendGoGoGoMessage"
                                value="sendGoGoGoMessage"
                                data-fx-confirm="${message(code: 'management.participations.areYouSureToSendGoGoGo')}">
                                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                    stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                                    <path d="m3 11 18-5v12L3 14v-3z" />
                                    <path d="M11.6 16.8a3 3 0 1 1-5.8-1.6" />
                                </svg>
                                <span>
                                    <g:message code="management.participations.sendGoGoGoMessage" />
                                </span>
                            </button>
                        </div>
                    </section>

                    <%-- Statuses: everybody at once, or the players ticked in the list above --%>
                        <section class="fx-manage-group">
                            <h4>
                                <g:message code="management.participations.update" />
                            </h4>
                            <div class="fx-manage-actions">
                                <button type="submit" class="fx-manage-btn" name="_action_approveAvailableParticipants"
                                    value="approveAvailableParticipants">
                                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                        stroke-width="2" stroke-linecap="round" stroke-linejoin="round"
                                        aria-hidden="true">
                                        <path d="M20 6 9 17l-5-5" />
                                    </svg>
                                    <span>
                                        <g:message code="management.participations.approveAvailableParticipants" />
                                    </span>
                                </button>
                                <button type="submit" class="fx-manage-btn" name="_action_validateApprovedParticipants"
                                    value="validateApprovedParticipants">
                                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                                        stroke-width="2" stroke-linecap="round" stroke-linejoin="round"
                                        aria-hidden="true">
                                        <path d="M18 6 7 17l-5-5" />
                                        <path d="m22 10-7.5 7.5L13 16" />
                                    </svg>
                                    <span>
                                        <g:message code="management.participations.validateApprovedParticipants" />
                                    </span>
                                </button>
                            </div>
                            <div class="fx-manage-selected">
                                <p class="fx-manage-sub">
                                    <g:message code="management.participations.multiUpdate" />
                                </p>
                                <p class="fx-hint">
                                    <g:message code="fx.manage.tickHint" />
                                </p>
                                <div class="fx-manage-inline">
                                    <label class="fx-field">
                                        <span>
                                            <g:message code="fx.manage.newStatus" />
                                        </span>
                                        <g:select id="multiStatusCode" name="statusCode"
                                            from="${flexygames.Participation.constrainedProperties.statusCode.inList}"
                                            valueMessagePrefix="participation.status" />
                                    </label>
                                    <label class="fx-field fx-manage-grow">
                                        <span>
                                            <g:message code="optionalText" />
                                        </span>
                                        <g:textField id="multiUserLog" name="userLog" />
                                    </label>
                                    <button type="submit" class="btn btn-primary"
                                        name="_action_updateParticipationStatus" value="updateParticipationStatus">
                                        <g:message code="update" />
                                    </button>
                                </div>
                            </div>
                        </section>
        </g:form>