<div class="sessionZone" id="comments" data-ckeditor-script="${grailsApplication.config.flexygames.ckeditor.script}"
		data-ckeditor-stylesheet="${grailsApplication.config.flexygames.ckeditor.stylesheet}"
		<g:if test="${org.springframework.context.i18n.LocaleContextHolder.locale.language == 'fr'}">data-ckeditor-translation="${grailsApplication.config.flexygames.ckeditor.frenchTexts}"</g:if>
		<g:if test="${request.currentUser}">data-mention-url="${createLink(controller: 'player', action: 'search')}"
		data-mention-players="${sessionInstance.participations*.player.findAll { !it.guest && it.id != request.currentUser.id }*.username.unique().join(' ').encodeAsHTML()}"</g:if>>
	<script src="${resource(dir: 'js', file: 'comment.js')}?v=${flexy.fileVersion(path: '/js/comment.js')}" defer></script>
	<script src="${resource(dir: 'js', file: 'reaction.js')}?v=${flexy.fileVersion(path: '/js/reaction.js')}" defer></script>
	<g:if test="${request.currentUser}">
		<dialog id="fxEmojiDialog" class="fx-emoji-dialog" aria-label="${message(code: 'session.show.comments.react').encodeAsHTML()}"
				data-library="${grailsApplication.config.flexygames.emojiPicker.library}" data-emojis="${grailsApplication.config.flexygames.emojiPicker.data}"
				data-error="${message(code: 'session.show.comments.react.error').encodeAsHTML()}">
			<div class="fx-emoji-dialog-content">
				<button type="button" class="fx-emoji-dialog-close" data-fx-emoji-close="" aria-label="${message(code: 'session.show.comments.react.close').encodeAsHTML()}">&times;</button>
				<div data-fx-emoji-host=""></div>
				<p data-fx-emoji-failure="" role="alert" hidden><g:message code="session.show.comments.react.unavailable" /></p>
			</div>
		</dialog>
	</g:if>
	<div class="sessionZoneHeader" onclick="toggleDisplay('commentsSummaryZone'); toggleDisplay('commentsDetailedZone'); return false">
		<h2>
			<g:message code="session.show.comments" />
		</h2>
		<span class="zone-hint"><g:message code="clickForShowOrHideDetails" /></span>
	</div>
	<div class="sessionZoneContent">
		<g:if test="${request.currentUser != null}">
			<g:form action="watch" name="watchForm" class="watch-row">
				<g:hiddenField name="id" value="${sessionInstance.id}" />
				<label class="check-row">
					<g:checkBox name="watch" value="${true}" checked="${request.currentUser.isWatchingSession(sessionInstance)}"
						onclick="this.form.requestSubmit ? this.form.requestSubmit() : this.form.submit();" />
					<g:message code="session.show.comments.checkToWatch" />
				</label>
			</g:form>
		</g:if>
		<shiro:notUser>
			<p class="muted"><g:message code="session.show.comments.needLogin" /></p>
		</shiro:notUser>
		<shiro:user>
			<g:form action="session" class="comment-form">
				<g:hiddenField name="id" value="${sessionInstance.id}" />
				<input type="hidden" name="format" value="" />
				<g:textArea name="comment" value="" rows="4" aria-label="${message(code: 'session.show.comments')}" data-rich-editor="" />
				<g:actionSubmit class="save" action="post" value="${message(code:'session.show.comments.postComment')}" />
			</g:form>
		</shiro:user>
		<g:set var="defaultDisplayForSummaryZone" value="block" />
		<g:set var="defaultDisplayForDetailedZone" value="none" />
		<g:if test="${sessionInstance.comments.size() > 0}">
			<g:set var="defaultDisplayForSummaryZone" value="none" />
			<g:set var="defaultDisplayForDetailedZone" value="block" />
		</g:if>
		<div id="commentsSummaryZone" style="display: ${defaultDisplayForSummaryZone};">
			<g:if test="${sessionInstance.comments.size() > 0}">
				<g:message code="session.show.comments.commentsNbr"/> : <strong>${sessionInstance.comments.size()}</strong>
			</g:if>
			<g:else>
				<span class="muted"><g:message code="session.show.comments.noComment"/></span>
			</g:else>
		</div>
		<div id="commentsDetailedZone" style="display: ${defaultDisplayForDetailedZone};">
			<g:if test="${sessionInstance.comments.size() > 0}">
				<ol class="comment-list">
					<g:each var="c" in="${sessionInstance.comments}">
						<li class="comment" id="comment${c.id}">
							<div class="avatar-cell"><g:render template="/common/avatar" model="[player: c.user]" /></div>
							<div class="comment-body">
								<p class="comment-meta">
									<g:link controller="player" action="show" id="${c.user.id}" class="player-name">${c.user}</g:link>
									<span class="muted"><g:message code="session.show.comments.hasPosted" /> <flexy:humanDate date="${c.date.time}" /></span>
									<g:if test="${c.lastEdit}">
										<span class="muted comment-edited">(<g:message code="session.show.comments.edited" /> <flexy:humanDate date="${c.lastEdit.time}" />)</span>
									</g:if>
								</p>
								<div class="comment-text">${c.enhancedText}</div>
								<g:render template="reactions" model="[comment: c]" />
								<g:if test="${c.isEditableBy(request.currentUser)}">
									<div class="comment-actions">
										<button type="button" class="comment-edit-toggle" aria-controls="commentEdit${c.id}"
												onclick="toggleDisplay('commentEdit${c.id}')"><g:message code="session.show.comments.edit" /></button>
										<g:form action="deleteComment" id="${c.id}" class="comment-delete"
												data-fx-confirm="${message(code: 'session.show.comments.delete.confirm')}">
											<input type="submit" class="delete" value="${message(code: 'session.show.comments.delete')}" />
										</g:form>
									</div>
									<div id="commentEdit${c.id}" class="comment-edit" style="display: none;">
										<g:form action="editComment" id="${c.id}" class="comment-form">
											<input type="hidden" name="format" value="html" />
											<textarea name="comment" rows="4" aria-label="${message(code: 'session.show.comments.edit')}" data-rich-editor="">${c.text.encodeAsHTML()}</textarea>
											<input type="submit" class="save" value="${message(code: 'session.show.comments.edit.save')}" />
										</g:form>
									</div>
								</g:if>
							</div>
						</li>
					</g:each>
				</ol>
			</g:if>
			<g:else>
				<p class="muted"><g:message code="session.show.comments.noComment" /></p>
			</g:else>
		</div>
	</div>
</div>
