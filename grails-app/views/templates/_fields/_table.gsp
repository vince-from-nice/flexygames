<table<g:if test="${pageScope['class']}"> class="${pageScope['class']}"</g:if>>
    <thead>
         <tr>
            <g:sortableColumn property="id" title="${message(code: 'default.id.label', default: 'ID')}" />
            <g:each in="${columnProperties ?: domainProperties}" var="p" status="i">
                <g:sortableColumn property="${p.property}" title="${p.label}" />
            </g:each>
        </tr>
    </thead>
    <tbody>
        <g:each in="${collection}" var="bean" status="i">
            <tr class="${(i % 2) == 0 ? 'even' : 'odd'}">
                <td><g:link method="GET" resource="${bean}" controller="${controller}" namespace="${controllerNamespace}">${bean.id}</g:link></td>
                <g:each in="${columnProperties ?: domainProperties}" var="p" status="j">
                    <g:if test="${j==0}">
                        <td>
                            <g:link method="GET" resource="${bean}" controller="${controller}" namespace="${controllerNamespace}">
                                <g:if test="${bean[p.property] != null && grailsApplication.domainClasses.any { it.clazz.isInstance(bean[p.property]) }}">${bean[p.property].toString().encodeAsHTML()}</g:if>
                                <g:else><f:display bean="${bean}" property="${p.property}" displayStyle="${displayStyle?:'table'}" theme="${theme}"/></g:else>
                            </g:link>
                        </td>
                    </g:if>
                    <g:else>
                        <td><f:display bean="${bean}" property="${p.property}" displayStyle="${displayStyle?:'table'}" theme="${theme}"/></td>
                    </g:else>
                </g:each>
            </tr>
        </g:each>
    </tbody>
</table>
