<%-- The team's next training, match or social event, as a card opening the session --%>
    <g:set var="code"
        value="${kind == 'competition' ? 'nextCompetition' : (kind == 'social' ? 'nextSocial' : 'nextTraining')}" />
    <g:if test="${blogEntry}">
        <article
            class="fx-card fx-upcoming fx-linkcard ${kind == 'competition' ? 'is-competition' : (kind == 'social' ? 'is-social' : '')}">
            <p class="fx-eyebrow">
                <g:message code="team.show.blog.${code}" />
            </p>
            <h3>
                <g:link controller="sessions" action="show" id="${blogEntry.id}" class="fx-stretch">
                    <g:formatDate date="${blogEntry.date}" format="EEEE dd MMMM · HH:mm" />
                </g:link>
            </h3>
            <g:if test="${blogEntry.name}">
                <p class="fx-upcoming-name">${blogEntry.name.encodeAsHTML()}</p>
            </g:if>
            <fx:gauge session="${blogEntry}" compact="${true}" />
            <ul class="fx-upcoming-meta">
                <g:if test="${blogEntry.playground || blogEntry.customLocation}">
                    <li>
                        <span>
                            <g:message code="${blogEntry.group.social ? 'session.location' : 'playground'}" />
                        </span>
                        <g:if test="${blogEntry.playground}">
                            <g:link controller="playgrounds" action="show" id="${blogEntry.playground.id}">
                                ${blogEntry.playground.encodeAsHTML()}</g:link>
                        </g:if>
                        <g:else>
                            <span>${blogEntry.customLocation.encodeAsHTML()}</span>
                        </g:else>
                    </li>
                </g:if>
                <li>
                    <span>
                        <g:message code="group" default="Group" />
                    </span>
                    <g:link controller="teams" action="show" id="${blogEntry.group.defaultTeams?.first().id}"
                        params="${['mode': blogEntry.group.sessionType(), 'group': blogEntry.group.id]}">
                        ${blogEntry.group?.encodeAsHTML()}</g:link>
                </li>
                <li>
                    <span>
                        <g:message code="lastComment" />
                    </span>
                    <g:if test="${blogEntry.comments}">
                        <g:set var="lastComment" value="${blogEntry.comments.first()}" />
                        <g:set var="text"
                            value="${org.springframework.web.util.HtmlUtils.htmlUnescape((lastComment.text ?: '').replaceAll('(?s)<[^>]+>', ' ')).replaceAll('\\s+', ' ').trim()}" />
                        <span class="fx-upcoming-comment">
                            <span>
                                <g:link controller="player" action="show" id="${lastComment.user.id}">
                                    ${lastComment.user.encodeAsHTML()}</g:link>,
                                <g:link uri="/sessions/show/${blogEntry.id}#comment${lastComment.id}">
                                    <flexy:humanDate date="${lastComment.date.time}" />
                                </g:link>
                            </span>
                            <g:if test="${text}">
                                <span class="fx-upcoming-comment-text">${(text.size() > 100 ? text.substring(0, 100) +
                                    '…' : text).encodeAsHTML()}</span>
                            </g:if>
                        </span>
                    </g:if>
                    <g:else>
                        <span class="fx-hint">
                            <g:message code="noComment" />
                        </span>
                    </g:else>
                </li>
            </ul>
        </article>
    </g:if>
    <g:else>
        <article class="fx-card fx-upcoming is-empty">
            <p class="fx-eyebrow">
                <g:message code="team.show.blog.${code}" />
            </p>
            <p class="fx-hint">
                <g:message code="team.show.blog.${code}.nothing" />
            </p>
        </article>
    </g:else>