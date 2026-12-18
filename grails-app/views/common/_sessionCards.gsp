<%-- Sessions as cards grouped by day, with the places gauge and the current user's status. Model: sessionInstanceList,
    collapsePast (past sessions first in a quieter style, then a "now" marker), showActions (Disponible / Forfait
    buttons), filters (buttons that hide the past and the canceled sessions; the choice is kept in a cookie for the next
    visits). --%>
    <%-- The visitor's choice, read from the cookies so that the page shows it from the start --%>
        <g:set var="hidePast" value="${filters && request.cookies?.find { it.name == 'fx-hide-past' }?.value == '1'}" />
        <g:set var="hideCanceled"
            value="${filters && request.cookies?.find { it.name == 'fx-hide-canceled' }?.value == '1'}" />
        <div class="fx-session-list ${hidePast ? 'hide-past' : ''} ${hideCanceled ? 'hide-canceled' : ''}">
            <g:if test="${filters}">
                <%-- "(o) Passées (o) Annulées" : a switch on shows them, off hides them; screen readers hear "Afficher"
                    for the group --%>
                    <div class="fx-session-filters" role="group" aria-label="${message(code: 'fx.sessions.show')}">
                        <button type="button" class="fx-switch" role="switch" data-fx-hide="past"
                            aria-checked="${!hidePast}">
                            <span class="fx-switch-track" aria-hidden="true"><span class="fx-switch-knob"></span></span>
                            <g:message code="fx.sessions.past" />
                        </button>
                        <button type="button" class="fx-switch" role="switch" data-fx-hide="canceled"
                            aria-checked="${!hideCanceled}">
                            <span class="fx-switch-track" aria-hidden="true"><span class="fx-switch-knob"></span></span>
                            <g:message code="fx.sessions.canceled" />
                        </button>
                    </div>
            </g:if>
            <g:set var="nowDate" value="${new Date()}" />
            <g:set var="visibleSessions"
                value="${sessionInstanceList.findAll { it.group.isVisibleByUsername(request.currentUser?.username) }}" />
            <g:if test="${collapsePast}">
                <g:set var="pastSessions" value="${visibleSessions.findAll { it.date < nowDate }}" />
                <g:set var="comingSessions" value="${visibleSessions.findAll { it.date >= nowDate }}" />
                <g:if test="${pastSessions}">
                    <div class="fx-past">
                        <g:render template="/common/sessionDays" model="[days: pastSessions, showActions: false]" />
                    </div>
                </g:if>
                <p class="fx-now">
                    <fx:icon name="calendar" /><span><strong>
                            <g:message code="fx.home.now" />
                        </strong> ·
                        <g:formatDate date="${nowDate}" format="EEEE dd MMMM, HH:mm" />
                    </span>
                </p>
                <g:render template="/common/sessionDays" model="[days: comingSessions, showActions: showActions]" />
            </g:if>
            <g:else>
                <g:render template="/common/sessionDays" model="[days: visibleSessions, showActions: showActions]" />
            </g:else>
            <p class="fx-hint fx-all-hidden">
                <g:message code="fx.sessions.allHidden" />
            </p>
        </div>