<!-- Load the participation only if required -->
<g:if test="${part == null}">
    <g:set var="part" value="${sessionInstance.getParticipationOf(request.currentUser?.username)}" />
</g:if>
<g:if test="${part!=null}">
    <td class="status-cell">
        <div class="status-pill" style="background-color: ${flexygames.Participation.Status.color(part?.statusCode)};">
            <g:form name="participationStatusForm${part.id}" method="get" controller="sessions" action="update">
                <g:hiddenField name="id" value="${part.id}" />
                <g:hiddenField name="userLog" value="" />
                <g:set var="possibleStatus" value="${[part.statusCode]}" />
                <!-- Check if session is managed by current user only if required -->
                <g:if test="${allStatusesArePossible || sessionIsManagedByCurrentUser}">
                    <g:set var="possibleStatus"
                        value="${flexygames.Participation.constrainedProperties.statusCode.inList}" />
                </g:if>
                <g:else>
                    <g:if test="${request.currentUser?.username == part.player.username}">
                        <g:if test="${part.statusCode == flexygames.Participation.Status.REQUESTED.code}">
                            <g:set var="possibleStatus"
                                value="${[flexygames.Participation.Status.REQUESTED.code, flexygames.Participation.Status.AVAILABLE.code, flexygames.Participation.Status.DECLINED.code]}" />
                        </g:if>
                        <g:if
                            test="${part.statusCode == flexygames.Participation.Status.AVAILABLE.code || part.statusCode == flexygames.Participation.Status.DECLINED.code}">
                            <g:set var="possibleStatus"
                                value="${[flexygames.Participation.Status.AVAILABLE.code, flexygames.Participation.Status.DECLINED.code]}" />
                        </g:if>
                        <g:if test="${part.statusCode == flexygames.Participation.Status.APPROVED.code}">
                            <g:set var="possibleStatus"
                                value="${[flexygames.Participation.Status.APPROVED.code, flexygames.Participation.Status.DECLINED.code]}" />
                        </g:if>
                        <g:if test="${part.statusCode == flexygames.Participation.Status.APPROVED_EXTRA.code}">
                            <g:set var="possibleStatus"
                                value="${[flexygames.Participation.Status.APPROVED_EXTRA.code, flexygames.Participation.Status.DECLINED.code]}" />
                        </g:if>
                        <g:if test="${part.statusCode == flexygames.Participation.Status.WAITING_LIST.code}">
                            <g:set var="possibleStatus"
                                value="${[flexygames.Participation.Status.WAITING_LIST.code, flexygames.Participation.Status.DECLINED.code]}" />
                        </g:if>
                    </g:if>
                </g:else>
                <g:if test="${possibleStatus.size() > 1}">
                    <g:if test="${allStatusesArePossible || sessionIsManagedByCurrentUser}">
                        <select data-fx-status-select name="statusCode" aria-label="${message(code: 'status')}">
                            <g:each in="${possibleStatus}" var="status">
                                <g:if test="${status == flexygames.Participation.Status.REQUESTED.code}">
                                    <option disabled>──
                                        <g:message code="availability" /> ──
                                    </option>
                                </g:if>
                                <g:if test="${status == flexygames.Participation.Status. APPROVED.code}">
                                    <option disabled>──
                                        <g:message code="selection" /> ──
                                    </option>
                                </g:if>
                                <g:if test="${status == flexygames.Participation.Status.DONE_GOOD.code}">
                                    <option disabled>──
                                        <g:message code="reporting" /> ──
                                    </option>
                                </g:if>
                                <g:set var="selected" value="" />
                                <g:if test="${status == part.statusCode}">
                                    <g:set var="selected" value="selected" />
                                </g:if>
                                <option ${selected} value="${status}">
                                    <g:message code="participation.status.${status}" />
                                </option>
                            </g:each>
                        </select>
                    </g:if>
                    <g:else>
                        <g:select data-fx-status-select="" name="statusCode" from="${possibleStatus}"
                            value="${part.statusCode}" valueMessagePrefix="participation.status"
                            aria-label="${message(code: 'status')}" />
                    </g:else>
                </g:if>
                <g:else>
                    <b>
                        <g:message code="participation.status.${part.statusCode}" />
                    </b>
                </g:else>
            </g:form>
        </div>
    </td>
</g:if>
<g:else>
    <td class="status-cell">
        <span class="status-pill status-none">
            <g:message code="notJoined" />
        </span>
    </td>
</g:else>