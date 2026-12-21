<!DOCTYPE html>
<html>
    <head>
        <g:set var="entityName" value="${message(code: 'pushSubscription.label', default: 'PushSubscription')}" />
        <title><g:message code="default.list.label" args="[entityName]" /></title>
    </head>
    <body>
        <a href="#list-pushSubscription" class="skip" tabindex="-1"><g:message code="default.link.skip.label" default="Skip to content&hellip;"/></a>
        <div class="nav" role="navigation">
            <ul>
                <g:render template="/admin/navLinks"/>
                <li><g:link class="create" action="create"><g:message code="default.new.label" args="[entityName]" /></g:link></li>
            </ul>
        </div>
        <div id="list-pushSubscription" class="content scaffold-list" role="main">
            <h1><g:message code="default.list.label" args="[entityName]" /></h1>
            <g:if test="${flash.message}">
                <div class="message" role="status">${flash.message}</div>
            </g:if>
            <f:table collection="${pushSubscriptionList}" properties="user,lastSeen,endpoint,p256dh,auth" />

            <div class="pagination">
                <g:paginate total="${pushSubscriptionCount ?: 0}" />
            </div>
        </div>
    </body>
</html>
