<%-- Sessions grouped by day. Model: days (sessions in display order), showActions. --%>
    <g:each in="${days.groupBy { it.date.format('yyyy-MM-dd') }}" var="day">
        <%-- What the day holds, so that a session list can hide the whole day when it hides its past or canceled
            sessions --%>
            <g:set var="dayNow" value="${new Date()}" />
            <g:set var="dayKinds"
                value="${[day.value.every { it.date < dayNow } ? 'only-past' : '', day.value.every { it.canceled } ? 'only-canceled' : '', day.value.every { it.canceled || it.date < dayNow } ? 'only-done' : ''].join(' ').trim()}" />
            <h3 class="fx-day ${dayKinds}">
                <flexy:icon name="calendar" /><span class="capitalize">
                    <g:formatDate date="${day.value.first().date}" format="EEEE dd MMMM yyyy" />
                </span>
            </h3>
            <ul class="fx-sessions ${dayKinds}">
                <g:each in="${day.value}" var="s">
                    <g:set var="team" value="${s.group.defaultTeams ? s.group.defaultTeams.first() : null}" />
                    <g:set var="part"
                        value="${request.currentUser ? s.getParticipationOf(request.currentUser.username) : null}" />
                    <g:set var="isPast" value="${s.date < new Date()}" />
                    <%-- Card: logo, group, hour; then the places; then my status and the last message. Wide screens put
                        them in one row: logo, group and status, hour, places --%>
                        <li class="fx-session ${s.canceled ? 'is-canceled' : ''} ${isPast ? 'is-past' : ''}">
                            <div class="fx-session-head">
                                <g:if test="${team}"><span class="fx-session-logo">
                                        <flexy:teamLogo team="${team}" />
                                    </span></g:if>
                                <div class="fx-session-main">
                                    <g:link controller="sessions" action="show" id="${s.id}"
                                        class="fx-stretch fx-session-group" title="${s.group?.encodeAsHTML()}">
                                        ${s.group?.encodeAsHTML()}</g:link>
                                    <g:if
                                        test="${((s.group.competition || s.group.social) && s.name) || (s.group.competition && s.rounds)}">
                                        <div class="fx-session-meta">
                                            <g:if test="${(s.group.competition || s.group.social) && s.name}"><span
                                                    class="fx-session-name">${s.name.encodeAsHTML()}</span></g:if>
                                            <g:if test="${s.group.competition && s.rounds}">
                                                <span class="fx-scores">
                                                    <g:each in="${s.rounds}" var="round">
                                                        <g:set var="scoreForTeamA"
                                                            value="${round.getActionsByTeam(true).size()}" />
                                                        <g:set var="scoreForTeamB"
                                                            value="${round.getActionsByTeam(false).size()}" />
                                                        <span
                                                            class="${scoreForTeamA > scoreForTeamB ? 'is-win' : (scoreForTeamA < scoreForTeamB ? 'is-loss' : 'is-draw')}">${scoreForTeamA}-${scoreForTeamB}</span>
                                                    </g:each>
                                                </span>
                                            </g:if>
                                        </div>
                                    </g:if>
                                </div>
                                <strong class="fx-session-hour">
                                    <flexy:icon name="clock" size="20" />
                                    <g:formatDate date="${s.date}" format="HH:mm" />
                                </strong>
                            </div>
                            <flexy:gauge session="${s}" compact="${true}" />
                            <%-- My status, and the last message posted on the session (straight to it). Phones: one
                                row; wide lists: the message gets its own column --%>
                                <div class="fx-session-foot">
                                    <shiro:user>
                                        <flexy:statusMenu participation="${part}"
                                            editable="${showActions && !isPast && !s.canceled}" />
                                    </shiro:user>
                                    <g:if test="${s.comments}">
                                        <g:set var="lastComment" value="${s.comments.first()}" />
                                        <%-- Phones: a bubble "toto · il y a 1 h" ; wide
                                            lists: "toto a commenté il y a 1 h" in its own column --%>
                                            <g:link uri="/sessions/show/${s.id}#comment${lastComment.id}"
                                                class="fx-comment-pill"
                                                title="${message(code: 'fx.comments.count', args: [s.comments.size()])}">
                                                <svg viewBox="0 0 24 24" width="15" height="15" aria-hidden="true">
                                                    <path fill="currentColor"
                                                        d="M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-5 4v-4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z" />
                                                </svg>
                                                <span class="fx-comment-line"><span
                                                        class="fx-comment-who">${lastComment.user.encodeAsHTML()}</span><span
                                                        class="fx-comment-sep"> · </span><span class="fx-comment-verb">
                                                        <g:message code="fx.comments.commented" />
                                                    </span>
                                                    <flexy:shortAgo date="${lastComment.date}" />
                                                </span>
                                            </g:link>
                                    </g:if>
                                    <g:else>
                                        <span class="fx-comment-pill is-empty">
                                            <g:message code="fx.comments.none" />
                                        </span><%-- shown on wide lists only --%>
                                    </g:else>
                                </div>
                                <g:if test="${showActions && part && !isPast && !s.canceled}">
                                    <flexy:statusActions participation="${part}" />
                                </g:if>
                        </li>
                </g:each>
            </ul>
    </g:each>