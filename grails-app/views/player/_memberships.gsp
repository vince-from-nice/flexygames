<g:if test="${playerInstance.memberships}">
    <ul class="fx-player-teams">
        <g:each in="${playerInstance.getSortedMemberships()}" var="m">
            <li class="fx-linkcard">
                <flexy:teamLogo team="${m.team}" />
                <span class="fx-player-team-text">
                    <g:link controller="teams" action="show" id="${m.team.id}" class="fx-stretch">${m.team.encodeAsHTML()}</g:link>
                    <span class="fx-member-tags">
                        <span class="fx-tag ${m.regularForTraining ? 'is-regular' : ''}"><g:message code="training" /> · <g:message code="${m.regularForTraining ? 'regular' : 'tourist'}" /></span>
                        <span class="fx-tag ${m.regularForCompetition ? 'is-regular' : ''}"><g:message code="competition" /> · <g:message code="${m.regularForCompetition ? 'regular' : 'tourist'}" /></span>
                    </span>
                </span>
            </li>
        </g:each>
    </ul>
</g:if>
<g:else>
    <p class="fx-hint"><g:message code="player.show.noTeams" /></p>
</g:else>
