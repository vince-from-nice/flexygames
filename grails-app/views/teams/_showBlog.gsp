<%@ page import="java.text.DateFormat" %>

    <div class="fx-upcoming-grid">
        <g:render template="blogEntryFromSession" bean="${nextTraining}" var="blogEntry" model="[kind: 'training']" />
        <g:render template="blogEntryFromSession" bean="${nextCompetition}" var="blogEntry"
            model="[kind: 'competition']" />
        <g:if test="${nextSocial}">
            <g:render template="blogEntryFromSession" bean="${nextSocial}" var="blogEntry" model="[kind: 'social']" />
        </g:if>
    </div>

    <g:if test="${teamIsManagedByCurrentUser}">
        <g:form controller="manager" action="editBlogEntry" method="post" class="fx-blog-new">
            <g:hiddenField name="teamId" value="${teamInstance.id}" />
            <button type="submit" name="_action_editBlogEntry" class="btn btn-primary">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4"
                    stroke-linecap="round" aria-hidden="true">
                    <path d="M12 5v14M5 12h14" />
                </svg>
                <g:message code="team.show.blog.create" />
            </button>
        </g:form>
    </g:if>

    <g:if test="${!stickyUserBlogEntries && !normalUserBlogEntries}">
        <p class="fx-empty">
            <g:message code="team.show.blog.nothing" />
        </p>
    </g:if>

    <g:each in="${stickyUserBlogEntries}" var="blogEntry">
        <article class="fx-card fx-post is-sticky">
            <g:render template="blogEntryFromUser" bean="${blogEntry}" var="blogEntry" />
        </article>
    </g:each>

    <g:each in="${normalUserBlogEntries}" var="blogEntry">
        <article class="fx-card fx-post">
            <g:render template="blogEntryFromUser" bean="${blogEntry}" var="blogEntry" />
        </article>
    </g:each>

    <g:if test="${normalBlogEntriesTotal > (params.int('max') ?: 10)}">
        <div class="pagination">
            <g:paginate id="${params.teamId}" total="${normalBlogEntriesTotal}" />
        </div>
    </g:if>