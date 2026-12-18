<html>

<head>
    <meta name="layout" content="modern" />
</head>

<body onload="if (detectBadBrowser()) alert('${message(code: " home.badBrowser")}');">
    <g:if test="${flash.message}">
        <div class="message">${flash.message}</div>
    </g:if>
    <g:if test="${flash.error}">
        <div class="errors">${flash.error}</div>
    </g:if>

    <div class="fx-home">
        <%-- Welcome banner: full text + last players on desktop; lead sentence only on phones --%>
            <section class="fx-welcome fx-home-welcome">
                <div class="fx-welcome-text">
                    <h1>
                        <g:message code="home.title" />
                    </h1>
                    <p class="lead">
                        <g:message code="home.whatisit.text1" />
                    </p>
                    <shiro:notUser>
                        <p>
                            <g:message code="home.whatisit.text2"
                                args="[createLink(controller: 'player', action: 'register')]" />
                        </p>
                    </shiro:notUser>
                    <p>
                        <g:message code="home.whatisit.text3"
                            args="[createLink(controller: 'site', action: 'contact')]" />
                    </p>
                </div>
                <g:if test="${users}">
                    <aside class="hero-card fx-new-players">
                        <h2>
                            <g:message code="home.users.title" />
                        </h2>
                        <ul class="user-list">
                            <g:each in="${users}" var="playerInstance">
                                <li>
                                    <span class="avatar">
                                        <g:render template="/common/avatar" model="[player: playerInstance]" />
                                    </span>
                                    <span class="who">
                                        <g:link controller="player" action="show" id="${playerInstance.id}"
                                            class="name">${fieldValue(bean: playerInstance, field: "username")}</g:link>
                                        <span class="teams">
                                            <g:each in="${playerInstance.allSubscribedTeams}" var="t" status="i">${i > 0
                                                ? ', ' : ''}<g:link controller="teams" action="show" id="${t.id}">
                                                    ${t?.encodeAsHTML()}</g:link>
                                            </g:each>
                                        </span>
                                    </span>
                                    <span class="when">
                                        <flexy:humanDate date="${playerInstance.registrationDate.time}" />
                                    </span>
                                </li>
                            </g:each>
                        </ul>
                    </aside>
                </g:if>
            </section>

            <section class="fx-card fx-home-main">
                <div class="fx-section-head fx-sessions-head">
                    <div>
                        <h2>
                            <g:message code="fx.home.public" />
                        </h2>
                        <p class="fx-hint">
                            <g:message code="home.session.closedXDays" args="[1, 5]" />
                        </p>
                    </div>
                    <g:link controller="sessions" action="list" class="btn btn-primary fx-all-sessions">
                        <g:message code="home.sessions.all" />
                        <fx:icon name="arrow" />
                    </g:link>
                </div>
                <g:if test="${sessions}">
                    <g:render template="/common/sessionCards"
                        model="[sessionInstanceList: sessions, collapsePast: true, showActions: true, filters: true]" />
                </g:if>
                <g:else>
                    <p>
                        <g:message code="home.sessions.none" />
                    </p>
                </g:else>
            </section>

    </div>
</body>

</html>