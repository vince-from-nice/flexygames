<g:if test="${value}">
	<ul>
		<g:each in="${value}" var="item">
			<li>
				<g:link controller="${persistentProperty.associatedEntity.decapitalizedName}"
						namespace="${grailsApplication.controllerClasses.find { it.logicalPropertyName == persistentProperty.associatedEntity.decapitalizedName }?.namespace}"
						action="show"
						id="${item.id}">${item}</g:link>
			</li>
		</g:each>
	</ul>
</g:if>
