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

        <section class="fx-card fx-home-main">
            <div class="fx-section-head fx-sessions-head">
                <div>
                    <h2><g:message code="fx.home.public" /></h2>
                    <p class="fx-hint"><g:message code="home.session.closedXDays" args="[2, 6]" /></p>
                </div>
                <g:link controller="sessions" action="list" class="btn btn-primary fx-all-sessions"><g:message code="home.sessions.all" /><fx:icon name="arrow" /></g:link>
            </div>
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
