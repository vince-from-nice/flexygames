<%--
    Sessions as cards grouped by day, with the places gauge and the current user's status.
    Model: sessionInstanceList, collapsePast (past sessions first in a quieter style, then a "now" marker), showActions (Disponible / Forfait buttons).
--%>
<g:set var="nowDate" value="${new Date()}" />
<g:set var="visibleSessions" value="${sessionInstanceList.findAll { it.group.isVisibleByUsername(request.currentUser?.username) }}" />
<g:if test="${collapsePast}">
    <g:set var="pastSessions" value="${visibleSessions.findAll { it.date < nowDate }}" />
    <g:set var="comingSessions" value="${visibleSessions.findAll { it.date >= nowDate }}" />
    <g:if test="${pastSessions}">
        <div class="fx-past">
            <g:render template="/common/sessionDays" model="[days: pastSessions, showActions: false]" />
        </div>
    </g:if>
    <p class="fx-now"><fx:icon name="calendar" /><span><strong><g:message code="fx.home.now" /></strong> · <g:formatDate date="${nowDate}" format="EEEE dd MMMM, HH:mm" /></span></p>
    <g:render template="/common/sessionDays" model="[days: comingSessions, showActions: showActions]" />
</g:if>
<g:else>
    <g:render template="/common/sessionDays" model="[days: visibleSessions, showActions: showActions]" />
</g:else>
