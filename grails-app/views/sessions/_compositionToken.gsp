<%-- One player of a composition: on the pitch at x / y per mille, or on the bench without them; label replaces the username (a guest's first name) --%>
<g:set var="onPitch" value="${x != null}" />
<button type="button" class="fx-token" data-player="${player.id}"
	<g:if test="${onPitch}">data-x="${x}" data-y="${y}" style="left: ${x / 10}%; top: ${y / 10}%;"</g:if>>
	<img src="${resource(dir: 'images/user', file: player.avatarName)}" alt="" loading="lazy" draggable="false" />
	<span>${(label ?: player.username).encodeAsHTML()}</span>
</button>
