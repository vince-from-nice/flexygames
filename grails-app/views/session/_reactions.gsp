<%-- Emoji reactions of a comment: a tap on an emoji adds the player's own reaction, or removes it. A bubble names the players
     behind each emoji. reaction.js opens the picker, and the bubble on a touch screen. --%>
<g:form action="react" id="${comment.id}" class="comment-reactions" data-fx-reactions="">
	<g:each var="reaction" in="${comment.groupPlayersByEmoji()}" status="i">
		<g:set var="emoji" value="${reaction.key.encodeAsHTML()}" />
		<g:set var="namesId" value="reaction-${comment.id}-${i}" />
		<span class="comment-reaction-item">
			<g:if test="${request.currentUser}">
				<button type="submit" name="emoji" value="${emoji}" class="comment-reaction" aria-describedby="${namesId}"
						aria-pressed="${reaction.value.any { it.id == request.currentUser.id }}"><span class="comment-reaction-emoji">${emoji}</span> ${reaction.value.size()}</button>
			</g:if>
			<g:else>
				<span class="comment-reaction" tabindex="0" aria-describedby="${namesId}"><span class="comment-reaction-emoji">${emoji}</span> ${reaction.value.size()}</span>
			</g:else>
			<span class="comment-reaction-names" id="${namesId}" role="tooltip"><span class="comment-reaction-names-emoji" aria-hidden="true">${emoji}</span> ${reaction.value*.toString().join(', ').encodeAsHTML()}</span>
		</span>
	</g:each>
	<g:if test="${request.currentUser}">
		<button type="button" class="comment-reaction-add" data-fx-react-open="" hidden
				aria-label="${message(code: 'session.show.comments.react').encodeAsHTML()}" title="${message(code: 'session.show.comments.react').encodeAsHTML()}">
			<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true"><path d="M20.5 11a9 9 0 1 1-7.5-7.5M8.5 14.5a4.5 4.5 0 0 0 7 0M9 9.5h.01M15 9.5h.01M19 2v6M16 5h6"/></svg>
		</button>
	</g:if>
</g:form>
