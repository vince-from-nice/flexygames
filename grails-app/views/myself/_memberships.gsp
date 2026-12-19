<%-- One card per team, each with its own form. Regular or tourist is a pair of radios, posted with the same words as before. --%>
<g:if test="${playerInstance.memberships.size() > 0}">
    <ul class="fx-memberships">
        <g:each in="${playerInstance.getSortedMemberships()}" var="m">
            <li>
                <g:form class="fx-membership">
                    <g:hiddenField name="id" value="${m.id}" />
                    <div class="fx-membership-head">
                        <flexy:teamLogo team="${m.team}" />
                        <div class="fx-membership-id">
                            <g:link controller="teams" action="show" id="${m.team.id}" class="fx-membership-name">${m.team.encodeAsHTML()}</g:link>
                            <g:if test="${m.team.city}">
                                <span class="fx-membership-city">${m.team.city.encodeAsHTML()}</span>
                            </g:if>
                        </div>
                        <div class="fx-membership-actions">
                            <g:actionSubmit class="edit" action="updateMembership" value="${message(code:'update')}" />
                            <g:actionSubmit class="remove" action="leaveTeam" value="${message(code:'leave')}"
                                data-fx-confirm="${message(code: 'fx.membership.leaveConfirm', args: [m.team.toString()])}" />
                        </div>
                    </div>
                    <div class="fx-membership-choices">
                        <div class="fx-membership-choice">
                            <span class="fx-membership-label" id="trainingLabel${m.id}"><g:message code="training" /></span>
                            <div class="fx-seg" role="radiogroup" aria-labelledby="trainingLabel${m.id}">
                                <label>
                                    <input type="radio" name="regularForTraining" value="${message(code:'regular')}" ${m.regularForTraining ? 'checked' : ''} />
                                    <span><g:message code="regular" /></span>
                                </label>
                                <label>
                                    <input type="radio" name="regularForTraining" value="${message(code:'tourist')}" ${m.regularForTraining ? '' : 'checked'} />
                                    <span><g:message code="tourist" /></span>
                                </label>
                            </div>
                        </div>
                        <div class="fx-membership-choice">
                            <span class="fx-membership-label" id="competitionLabel${m.id}"><g:message code="competition" /></span>
                            <div class="fx-seg" role="radiogroup" aria-labelledby="competitionLabel${m.id}">
                                <label>
                                    <input type="radio" name="regularForCompetition" value="${message(code:'regular')}" ${m.regularForCompetition ? 'checked' : ''} />
                                    <span><g:message code="regular" /></span>
                                </label>
                                <label>
                                    <input type="radio" name="regularForCompetition" value="${message(code:'tourist')}" ${m.regularForCompetition ? '' : 'checked'} />
                                    <span><g:message code="tourist" /></span>
                                </label>
                            </div>
                        </div>
                    </div>
                </g:form>
            </li>
        </g:each>
    </ul>
</g:if>
<g:else>
    <p class="fx-hint">
        <g:message code="myAccount.noTeams" />
    </p>
</g:else>

<div class="fx-membership-join">
    <h3>
        <g:message code="myAccount.joinNewTeam" />
    </h3>
    <g:form class="fx-membership fx-membership--join">
        <div class="fx-field">
            <label for="joinTeamId">
                <g:message code="team" />
            </label>
            <g:select id="joinTeamId" name="id" from="${flexygames.Team.list(sort:'name', order:'asc')}"
                optionKey="id" />
        </div>
        <div class="fx-membership-choices">
            <div class="fx-membership-choice">
                <span class="fx-membership-label" id="joinTrainingLabel"><g:message code="training" /></span>
                <div class="fx-seg" role="radiogroup" aria-labelledby="joinTrainingLabel">
                    <label>
                        <input type="radio" name="regularForTraining" value="${message(code:'regular')}" checked />
                        <span><g:message code="regular" /></span>
                    </label>
                    <label>
                        <input type="radio" name="regularForTraining" value="${message(code:'tourist')}" />
                        <span><g:message code="tourist" /></span>
                    </label>
                </div>
            </div>
            <div class="fx-membership-choice">
                <span class="fx-membership-label" id="joinCompetitionLabel"><g:message code="competition" /></span>
                <div class="fx-seg" role="radiogroup" aria-labelledby="joinCompetitionLabel">
                    <label>
                        <input type="radio" name="regularForCompetition" value="${message(code:'regular')}" checked />
                        <span><g:message code="regular" /></span>
                    </label>
                    <label>
                        <input type="radio" name="regularForCompetition" value="${message(code:'tourist')}" />
                        <span><g:message code="tourist" /></span>
                    </label>
                </div>
            </div>
        </div>
        <div class="fx-membership-actions">
            <g:actionSubmit class="create" action="joinTeam" value="${message(code:'join')}" />
        </div>
    </g:form>
</div>

<div class="fx-membership-note">
    <h3>
        <g:message code="myAccount.membershipExplanation.title" />
    </h3>
    <p>
        <g:message code="myAccount.membershipExplanation.text" />
    </p>
</div>
