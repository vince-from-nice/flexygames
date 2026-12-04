<html>
<head>
    <meta name="layout" content="modern" />
</head>
<body onload="if (detectBadBrowser()) alert('${message(code: "home.badBrowser")}');">
    <g:if test="${flash.message}">
        <div class="message">${flash.message}</div>
    </g:if>
    <g:if test="${flash.error}">
        <div class="errors">${flash.error}</div>
    </g:if>

    <div class="fx-home">
        <section class="fx-welcome fx-home-welcome">
            <h1><g:message code="home.title" /></h1>
            <p class="lead"><g:message code="home.whatisit.text1" /></p>
            <shiro:notUser>
                <p><g:message code="home.whatisit.text2" args="[createLink(controller: 'player', action: 'register')]" /></p>
            </shiro:notUser>
            <p><g:message code="home.whatisit.text3" args="[createLink(controller: 'site', action: 'contact')]" /></p>
        </section>

        <g:if test="${nextSession}">
            <section class="fx-next fx-home-next" aria-labelledby="fxNextTitle">
                <p class="fx-eyebrow"><g:message code="fx.home.next" /></p>
                <h2 id="fxNextTitle"><g:link controller="sessions" action="show" id="${nextSession.id}" class="fx-stretch">${nextSession.group?.encodeAsHTML()}</g:link></h2>
                <p>
                    <span class="capitalize"><g:formatDate date="${nextSession.date}" format="EEEE dd MMMM · HH:mm" /></span>
                    <g:if test="${nextSession.playground}"> · ${nextSession.playground.encodeAsHTML()}</g:if>
                </p>
                <fx:gauge session="${nextSession}" compact="${true}" />
            </section>
        </g:if>

        <section class="fx-card fx-home-main">
            <div class="fx-section-head">
                <h2><g:message code="fx.home.public" /></h2>
                <g:link controller="sessions" action="list"><g:message code="home.sessions.all" /> &rarr;</g:link>
            </div>
            <p class="fx-hint" style="margin-bottom: 14px;"><g:message code="home.session.closedXDays" args="[2, 6]" /></p>
            <g:if test="${sessions}">
                <g:render template="/common/sessionCards" model="[sessionInstanceList: sessions, collapsePast: true, showActions: true]" />
            </g:if>
            <g:else>
                <p><g:message code="home.sessions.none" /></p>
            </g:else>
        </section>

    </div>
</body>
</html>
