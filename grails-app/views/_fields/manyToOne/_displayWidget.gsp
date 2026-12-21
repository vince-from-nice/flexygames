<g:if test="${value}">
	<g:link controller="${persistentProperty.associatedEntity.decapitalizedName}"
			namespace="${grailsApplication.controllerClasses.find { it.logicalPropertyName == persistentProperty.associatedEntity.decapitalizedName }?.namespace}"
			action="show"
			id="${value.id}">${value}</g:link>
</g:if>
