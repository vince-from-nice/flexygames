<%-- Emoji reactions of a comment: a tap on an emoji adds the player's own reaction, or removes it. reaction.js opens the picker. --%>
<g:set var="reactions" value="${comment.playersByEmoji()}" />
<g:form action="react" id="${comment.id}" class="comment-reactions" data-fx-reactions="">
	<g:each var="reaction" in="${reactions}">
		<g:set var="mine" value="${request.currentUser && reaction.value.any { it.id == request.currentUser.id }}" />
		<button type="submit" name="emoji" value="${reaction.key.encodeAsHTML()}" class="comment-reaction" aria-pressed="${mine}"
				${request.currentUser ? '' : 'disabled'}><span class="comment-reaction-emoji">${reaction.key.encodeAsHTML()}</span> ${reaction.value.size()}</button>
	</g:each>
	<g:if test="${request.currentUser}">
		<button type="button" class="comment-reaction-add" data-fx-react-open="" hidden
				aria-label="${message(code: 'session.show.comments.react').encodeAsHTML()}" title="${message(code: 'session.show.comments.react').encodeAsHTML()}">
			<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true"><path d="M20.5 11a9 9 0 1 1-7.5-7.5M8.5 14.5a4.5 4.5 0 0 0 7 0M9 9.5h.01M15 9.5h.01M19 2v6M16 5h6"/></svg>
		</button>
	</g:if>
	<g:if test="${reactions}">
		<details class="comment-reaction-who">
			<summary><g:message code="session.show.comments.react.who" /></summary>
			<ul>
				<g:each var="reaction" in="${reactions}">
					<li>${reaction.key.encodeAsHTML()} ${reaction.value*.toString().join(', ').encodeAsHTML()}</li>
				</g:each>
			</ul>
		</details>
	</g:if>
</g:form>
