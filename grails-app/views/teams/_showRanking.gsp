<%-- Members ranking: the criteria and group chosen in a form, then the members from the best value down; equal values
	share a rank --%>
	<div class="fx-ranking-layout">
		<g:form name="statsForm" action="show" method="get" class="fx-card fx-form fx-ranking-form">
			<g:hiddenField name="id" value="${teamInstance.id}" />
			<g:hiddenField name="mode" value="${params.mode}" />
			<div class="fx-field">
				<label for="criteria">
					<g:message code="stats.selectCriteria" />
				</label>
				<g:select name="criteria" value="${currentCriteria}" valueMessagePrefix="stats.criteria" from="[
					'statuses.present',
					'statuses.doneGood',
					'statuses.doneLate',
					'statuses.doneBad',
					'statuses.undone',
					'statuses.removed',
					'actionScore',
					'actionByRound',
					'votingScore',
					'successRatio',
					'tasks.BALLS',
					'tasks.JERSEY',
					'tasks.CAMERAMAN',
					'tasks.BEERS',
					'tasks.COACHING',
					'tasks.REFEREE']" />
			</div>
			<div class="fx-field">
				<label for="sessionGroupId">
					<g:message code="stats.selectSessionGroup" />
				</label>
				<g:select name="sessionGroupId" value="${currentSessionGroupId}" from="${teamInstance.sessionGroups}"
					optionKey="id" noSelection="['0': message(code:'session.list.filter.allSessionGroups')]" />
			</div>
			<button type="submit" class="btn btn-primary">
				<g:message code="stats.clickAndWait" />
			</button>
			<p class="fx-hint">
				<g:message code="stats.clickAndWaitExplanation" />
			</p>
		</g:form>

		<section class="fx-card fx-ranking-card">
			<div class="fx-section-head">
				<h2>
					<g:message code="stats.criteria.${currentCriteria}" />
				</h2>
			</div>
			<g:if test="${currentCriteria == 'actionByRound' || currentCriteria == 'successRatio'}">
				<p class="fx-hint">
					<g:message code="stats.minPartsForAverage" />
				</p>
			</g:if>
			<g:if test="${membersRanking}">
				<ol class="fx-ranking">
					<g:set var="rank" value="${1}" />
					<g:set var="lastValue" value="${null}" />
					<g:each var="item" in="${membersRanking}" status="i">
						<g:set var="newRank" value="${item.value != lastValue}" />
						<g:if test="${newRank}">
							<g:set var="rank" value="${i + 1}" />
						</g:if>
						<li
							class="fx-rank fx-linkcard ${rank <= 3 && item.value > 0 ? 'is-podium is-rank' + rank : ''} ${item.key.id == request.currentUser?.id ? 'is-me' : ''}">
							<span class="fx-rank-num ${newRank ? '' : 'is-tie'}">${rank}</span>
							<img class="fx-rank-avatar" src="${resource(dir: 'images/user', file: item.key.avatarName)}"
								alt="" loading="lazy" />
							<g:link controller="player" action="show" id="${item.key.id}"
								class="fx-stretch fx-rank-name">${fieldValue(bean: item.key, field: "username")}
							</g:link>
							<g:if test="${item.key.id == request.currentUser?.id}"><span class="fx-me-badge">
									<g:message code="fx.participants.me" />
								</span></g:if>
							<strong class="fx-rank-value">
								<g:formatNumber number="${item.value}" maxFractionDigits="2"
									minFractionDigits="${item.value == Math.floor(item.value as double) ? 0 : 2}" />
							</strong>
						</li>
						<g:set var="lastValue" value="${item.value}" />
					</g:each>
				</ol>
			</g:if>
			<g:else>
				<p class="fx-empty">
					<g:message code="fx.ranking.none" />
				</p>
			</g:else>
		</section>
	</div>