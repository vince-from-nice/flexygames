<html>
<head>
	<title><g:message code="admin.mergePlayers.previewTitle" /></title>
</head>
<body>
	<div class="fx-admin-page">
		<section class="fx-welcome fx-admin-hero">
			<h1><g:message code="admin.mergePlayers.previewTitle" /></h1>
		</section>

		<g:if test="${flash.message}">
			<div class="message">${flash.message}</div>
		</g:if>
		<g:if test="${flash.error}">
			<div class="errors">${flash.error}</div>
		</g:if>

		<section class="fx-card">
			<p class="fx-hint"><g:message code="admin.mergePlayers.previewHint" args="[keep.username, absorb.username]" /></p>
			<g:if test="${absorbAdmin}">
				<p class="fx-hint"><g:message code="admin.mergePlayers.absorbAdminKept" /></p>
			</g:if>

			<div class="fx-admin-merge-players">
				<article>
					<h2><g:message code="admin.mergePlayers.keepTitle" /></h2>
					<g:render template="mergePlayerCard" model="[player: keep, participations: keepParticipations]" />
				</article>
				<article>
					<h2><g:message code="admin.mergePlayers.absorbTitle" /></h2>
					<g:render template="mergePlayerCard" model="[player: absorb, participations: absorbParticipations]" />
				</article>
			</div>

			<h2 class="fx-admin-merge-subtitle"><g:message code="admin.mergePlayers.movesTitle" /></h2>
			<ul class="fx-admin-merge-moves">
				<li><g:message code="admin.mergePlayers.move.participations" args="[absorbParticipations]" /></li>
				<li><g:message code="admin.mergePlayers.move.comments" args="[sessionComments + blogComments]" /></li>
				<li><g:message code="admin.mergePlayers.move.blogEntries" args="[blogEntries]" /></li>
				<li><g:message code="admin.mergePlayers.move.votes" args="[votesCast, votesReceived]" /></li>
				<li><g:message code="admin.mergePlayers.move.memberships" args="[memberships]" /></li>
				<li><g:message code="admin.mergePlayers.move.actions" args="[actions]" /></li>
			</ul>

			<g:if test="${conflicts}">
				<h2 class="fx-admin-merge-subtitle"><g:message code="admin.mergePlayers.conflictsTitle" /></h2>
				<p class="fx-hint"><g:message code="admin.mergePlayers.conflictsHint" /></p>
				<div class="table-wrap fx-admin-inactive-list">
					<table class="flexyTab">
						<thead>
							<tr>
								<th><g:message code="session" default="Session" /></th>
								<th><g:message code="admin.mergePlayers.keepTitle" /></th>
								<th><g:message code="admin.mergePlayers.absorbTitle" /></th>
								<th><g:message code="admin.mergePlayers.keptStatus" /></th>
							</tr>
						</thead>
						<tbody>
							<g:each in="${conflicts}" var="conflict">
								<tr>
									<td>
										<g:link controller="session" action="show" id="${conflict.session.id}">
											${conflict.session.toString()?.encodeAsHTML()}
										</g:link>
									</td>
									<td><g:message code="participation.status.${conflict.keepStatus}" /></td>
									<td><g:message code="participation.status.${conflict.absorbStatus}" /></td>
									<td><g:message code="participation.status.${conflict.keptStatus}" /></td>
								</tr>
							</g:each>
						</tbody>
					</table>
				</div>
			</g:if>

			<div class="fx-admin-inactive-actions">
				<g:link controller="admin" action="index" class="btn">
					<g:message code="admin.mergePlayers.back" />
				</g:link>
				<g:form controller="admin" action="mergePlayers" method="post" class="fx-form">
					<g:hiddenField name="keepId" value="${keep.id}" />
					<g:hiddenField name="absorbId" value="${absorb.id}" />
					<button type="submit" class="btn fx-btn-danger"
						onclick="return confirm('${message(code: 'admin.mergePlayers.confirm', args: [absorb.username, keep.username]).encodeAsJavaScript()}');">
						<g:message code="admin.mergePlayers.submit" args="[absorb.username, keep.username]" />
					</button>
				</g:form>
			</div>
		</section>
	</div>
</body>
</html>
