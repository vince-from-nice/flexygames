<header class="fx-post-head">
    <g:link controller="player" action="show" id="${blogEntry.user.id}" class="fx-post-avatar" tabindex="-1"
        aria-hidden="true">
        <img src="${resource(dir: 'images/user', file: blogEntry.user.avatarName)}" alt="" loading="lazy" />
    </g:link>
    <p class="fx-post-by">
        <g:message code="team.show.blog.postedBy" />
        <g:link controller="player" action="show" id="${blogEntry.user.id}">${blogEntry.user.encodeAsHTML()}</g:link>
        ·
        <flexy:humanDate date="${blogEntry.date.time}" />
    </p>
</header>
<h3 class="fx-post-title">
    <g:link controller="teams" action="displayBlogEntry" id="${blogEntry.id}">${blogEntry.title?.encodeAsHTML()}
    </g:link>
</h3>
<div class="fx-post-body">
    <g:if test="${blogEntry.body.length() > 10000}">
        ${blogEntry.body.substring(0, 10000)}...
        <p>
            <g:link controller="teams" action="displayBlogEntry" id="${blogEntry.id}">
                <g:message code="clickForDetails" />
            </g:link>
        </p>
    </g:if>
    <g:else>
        ${blogEntry.body}
    </g:else>
</div>
<footer class="fx-post-foot">
    <g:link controller="teams" action="displayBlogEntry" id="${blogEntry.id}" class="fx-post-comments">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
            stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
        </svg>
        <g:message code="team.show.blog.numberOfComments" args="[blogEntry.comments.size()]" />
    </g:link>
    <g:if test="${blogEntry.lastUpdater}">
        <span class="fx-hint">
            <g:message code="team.show.blog.updatedBy" />
            <g:link controller="player" action="show" id="${blogEntry.lastUpdater.id}">
                ${blogEntry.lastUpdater.encodeAsHTML()}</g:link>
            <flexy:humanDate date="${blogEntry.lastUpdate.time}" />
        </span>
    </g:if>
    <g:if test="${teamIsManagedByCurrentUser}">
        <g:form controller="manager" method="post" class="fx-post-actions">
            <g:hiddenField name="id" value="${blogEntry.id}" />
            <g:hiddenField name="teamId" value="${teamInstance.id}" />
            <g:actionSubmit class="btn fx-btn-small" action="editBlogEntry" value="${message(code:'update')}" />
            <g:actionSubmit class="fx-link-danger" action="deleteBlogEntry" value="${message(code:'delete')}"
                data-fx-confirm="${message(code:'team.show.blog.areYouSureToDelete')}" />
        </g:form>
    </g:if>
</footer>