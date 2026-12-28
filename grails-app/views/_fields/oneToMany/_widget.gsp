<g:set var="controllerName" value="${persistentProperty.associatedEntity.decapitalizedName}" />
<g:set var="controllerNamespace" value="${grailsApplication.controllerClasses.find { it.logicalPropertyName == controllerName }?.namespace}" />
<ul>
	<g:each in="${value ?: []}" var="item">
		<li>
			<g:link controller="${controllerName}" namespace="${controllerNamespace}" action="show" id="${item.id}">${item}</g:link>
		</li>
	</g:each>
</ul>
<g:link controller="${controllerName}" namespace="${controllerNamespace}" action="create" params="${[(beanClass.decapitalizedName + '.id'): bean.id]}">
	<g:message code="default.add.label" args="[message(code: controllerName + '.label', default: persistentProperty.associatedEntity.javaClass.simpleName)]" />
</g:link>
