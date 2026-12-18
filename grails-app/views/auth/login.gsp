<html>

<head>
  <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
  <g:render template="/common/layout" />
  <title>
    <g:message code="logbox.login" />
  </title>
</head>

<body>
  <div class="fx-card fx-auth">
    <h1>
      <g:message code="logbox.login" />
    </h1>
    <p class="fx-hint">
      <g:message code="fx.login.intro" />
    </p>
    <g:if test="${flash.message}">
      <div class="message">${flash.message}</div>
    </g:if>
    <g:form action="signIn" class="fx-form">
      <input type="hidden" name="targetUri" value="${targetUri?.encodeAsHTML()}" />
      <div class="fx-field">
        <label for="username">
          <g:message code="username" />
        </label>
        <input type="text" id="username" name="username" value="${username?.encodeAsHTML()}" autocomplete="username"
          autocapitalize="none" spellcheck="false" required />
      </div>
      <div class="fx-field">
        <label for="password">
          <g:message code="logbox.password" />
        </label>
        <input type="password" id="password" name="password" value="" autocomplete="current-password" required />
      </div>
      <label class="fx-check">
        <g:checkBox name="rememberMe" value="${rememberMe}" /> <span>
          <g:message code="logbox.rememberMe" />
        </span>
      </label>
      <button type="submit" class="btn btn-primary fx-auth-submit">
        <g:message code="fx.login.submit" />
      </button>
    </g:form>
    <div class="fx-auth-links">
      <g:link controller="player" action="remindPassword">
        <g:message code="logbox.remindPassword" />
      </g:link>
      <g:link controller="player" action="register">
        <g:message code="logbox.newAccount" />
      </g:link>
    </div>
  </div>
</body>

</html>