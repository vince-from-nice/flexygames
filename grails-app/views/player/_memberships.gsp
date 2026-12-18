<g:if test="${playerInstance.memberships}">
    <g:set var="memberships" value="${playerInstance.getSortedMemberships()}" />
    <div class="fx-teams-fold">
        <ul class="fx-player-teams">
            <g:each in="${memberships}" var="m" status="i">
                <li class="fx-linkcard ${i >= 3 ? 'is-extra' : ''}">
                    <flexy:teamLogo team="${m.team}" />
                    <span class="fx-player-team-text">
                        <g:link controller="teams" action="show" id="${m.team.id}" class="fx-stretch">
                            ${m.team.encodeAsHTML()}</g:link>
                        <span class="fx-member-tags">
                            <span class="fx-tag ${m.regularForTraining ? 'is-regular' : ''}">
                                <g:message code="training" /> ·
                                <g:message code="${m.regularForTraining ? 'regular' : 'tourist'}" />
                            </span>
                            <span class="fx-tag ${m.regularForCompetition ? 'is-regular' : ''}">
                                <g:message code="competition" /> ·
                                <g:message code="${m.regularForCompetition ? 'regular' : 'tourist'}" />
                            </span>
                        </span>
                    </span>
                </li>
            </g:each>
        </ul>
        <g:if test="${memberships.size() > 3}">
            <details class="fx-player-more">
                <summary>
                    <span class="fx-more-closed">
                        <g:message code="fx.player.moreTeams" args="${[memberships.size() - 3]}" />
                    </span>
                    <span class="fx-more-open">
                        <g:message code="fx.player.lessTeams" />
                    </span>
                </summary>
            </details>
        </g:if>
    </div>
</g:if>
<g:else>
    <p class="fx-hint">
        <g:message code="player.show.noTeams" />
    </p>
</g:else>