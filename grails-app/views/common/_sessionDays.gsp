<%-- Sessions grouped by day. Model: days (sessions in display order), showActions. --%>
<g:each in="${days.groupBy { it.date.format('yyyy-MM-dd') }}" var="day">
    <h3 class="fx-day"><fx:icon name="calendar" /><span class="capitalize"><g:formatDate date="${day.value.first().date}" format="EEEE dd MMMM" /></span></h3>
    <ul class="fx-sessions">
        <g:each in="${day.value}" var="s">
            <g:set var="team" value="${s.group.defaultTeams ? s.group.defaultTeams.first() : null}" />
            <g:set var="part" value="${request.currentUser ? s.getParticipationOf(request.currentUser.username) : null}" />
            <g:set var="isPast" value="${s.date < new Date()}" />
            <%-- Card: logo, group, hour; then the places; then my status and the last message. Wide screens put them in one row: logo, group and status, hour, places --%>
            <li class="fx-session ${s.canceled ? 'is-canceled' : ''}">
                <div class="fx-session-head">
                    <g:if test="${team}"><span class="fx-session-logo"><flexy:teamLogo team="${team}" /></span></g:if>
                    <div class="fx-session-main">
                        <g:link controller="sessions" action="show" id="${s.id}" class="fx-stretch fx-session-group">${s.group?.encodeAsHTML()}</g:link>
                        <g:if test="${s.group.competition && (s.name || s.rounds)}"><div class="fx-session-meta">
                            <g:if test="${s.group.competition && s.name}"><span class="fx-session-name">${s.name.encodeAsHTML()}</span></g:if>
                            <g:if test="${s.group.competition && s.rounds}">
                                <span class="fx-scores">
                                    <g:each in="${s.rounds}" var="round">
                                        <g:set var="scoreForTeamA" value="${round.getActionsByTeam(true).size()}" />
                                        <g:set var="scoreForTeamB" value="${round.getActionsByTeam(false).size()}" />
                                        <span class="${scoreForTeamA > scoreForTeamB ? 'is-win' : (scoreForTeamA < scoreForTeamB ? 'is-loss' : 'is-draw')}">${scoreForTeamA}-${scoreForTeamB}</span>
                                    </g:each>
                                </span>
                            </g:if>
                        </div></g:if>
                    </div>
                    <strong class="fx-session-hour"><fx:icon name="clock" size="20" /><g:formatDate date="${s.date}" format="HH:mm" /></strong>
                </div>
                <fx:gauge session="${s}" compact="${true}" />
                <g:set var="hasStatus" value="${request.currentUser != null}" />
                <g:if test="${hasStatus || s.comments}">
                    <div class="fx-session-foot">
                        <shiro:user><fx:statusMenu participation="${part}" editable="${showActions && !isPast && !s.canceled}" /></shiro:user>
                        <g:if test="${s.comments}">
                            <%-- Messages posted on the session: a bubble with their number and the last author, straight to the last one --%>
                            <g:set var="lastComment" value="${s.comments.first()}" />
                            <g:link uri="/sessions/show/${s.id}#comment${lastComment.id}" class="fx-comment-pill"
                                title="${message(code: 'fx.comments.count', args: [s.comments.size()])}">
                                <svg viewBox="0 0 24 24" width="15" height="15" aria-hidden="true"><path fill="currentColor" d="M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-5 4v-4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"/></svg>
                                <b>${s.comments.size()}</b>
                                <span>${lastComment.user.encodeAsHTML()} · <fx:shortAgo date="${lastComment.date}" /></span>
                            </g:link>
                        </g:if>
                    </div>
                </g:if>
                <g:if test="${showActions && part && !isPast && !s.canceled}">
                    <fx:statusActions participation="${part}" />
                </g:if>
            </li>
        </g:each>
    </ul>
</g:each>
