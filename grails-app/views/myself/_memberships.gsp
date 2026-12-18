<%-- One card per team, each with its own form (a form cannot wrap a table row) --%>
    <g:if test="${playerInstance.memberships.size() > 0}">
        <ul class="fx-memberships">
            <g:each in="${playerInstance.getSortedMemberships()}" var="m">
                <li>
                    <g:form class="fx-membership">
                        <g:hiddenField name="id" value="${m.id}" />
                        <div class="fx-membership-team">
                            <flexy:teamLogo team="${m.team}" />
                            <g:link controller="teams" action="show" id="${m.team.id}">${m.team.encodeAsHTML()}</g:link>
                        </div>
                        <div class="fx-field">
                            <label for="training${m.id}">
                                <g:message code="training" />
                            </label>
                            <g:select id="training${m.id}" name="regularForTraining"
                                from="[message(code:'regular'), message(code:'tourist')]"
                                value="${m.regularForTraining ? message(code:'regular') : message(code:'tourist')}" />
                        </div>
                        <div class="fx-field">
                            <label for="competition${m.id}">
                                <g:message code="competition" />
                            </label>
                            <g:select id="competition${m.id}" name="regularForCompetition"
                                from="[message(code:'regular'), message(code:'tourist')]"
                                value="${m.regularForCompetition ? message(code:'regular') : message(code:'tourist')}" />
                        </div>
                        <div class="fx-membership-actions">
                            <g:actionSubmit class="edit" action="updateMembership" value="${message(code:'update')}" />
                            <g:actionSubmit class="remove" action="leaveTeam" value="${message(code:'leave')}"
                                data-fx-confirm="${message(code: 'fx.membership.leaveConfirm', args: [m.team.toString()])}" />
                        </div>
                    </g:form>
                </li>
            </g:each>
        </ul>
    </g:if>
    <g:else>
        <p class="muted">
            <g:message code="myAccount.noTeams" />
        </p>
    </g:else>

    <h3>
        <g:message code="myAccount.joinNewTeam" />
    </h3>
    <g:form class="fx-membership fx-membership--join">
        <div class="fx-field fx-membership-team">
            <label for="joinTeamId">
                <g:message code="team" />
            </label>
            <g:select id="joinTeamId" name="id" from="${flexygames.Team.list(sort:'name', order:'asc')}"
                optionKey="id" />
        </div>
        <div class="fx-field">
            <label for="joinTraining">
                <g:message code="training" />
            </label>
            <g:select id="joinTraining" name="regularForTraining"
                from="[message(code:'regular'), message(code:'tourist')]" />
        </div>
        <div class="fx-field">
            <label for="joinCompetition">
                <g:message code="competition" />
            </label>
            <g:select id="joinCompetition" name="regularForCompetition"
                from="[message(code:'regular'), message(code:'tourist')]" />
        </div>
        <div class="fx-membership-actions">
            <g:actionSubmit class="create" action="joinTeam" value="${message(code:'join')}" />
        </div>
    </g:form>

    <h3>
        <g:message code="myAccount.membershipExplanation.title" />
    </h3>
    <p class="muted small">
        <g:message code="myAccount.membershipExplanation.text" />
    </p>