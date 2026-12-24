<!doctype html>
<html lang="${org.springframework.context.i18n.LocaleContextHolder.locale.language}">

<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1" />
    <meta name="theme-color" content="#10285c" />
    <meta name="mobile-web-app-capable" content="yes" />
    <meta name="apple-mobile-web-app-capable" content="yes" />
    <meta name="apple-mobile-web-app-title" content="FlexyGames" />

    <title><g:layoutTitle default="FlexyGames" /></title>

    <script src="${resource(dir: 'js', file: 'common.js')}?v=${flexy.fileVersion(path: '/js/common.js')}" defer></script>
    <script src="${resource(dir: 'js', file: 'theme.js')}"></script>
    <script src="${resource(dir: 'js', file: 'forms.js')}" defer></script>

    <link rel="icon" href="${resource(dir: 'img/logo', file: 'flexygames-icon-32x32.png')}" type="image/png" />
    <link rel="apple-touch-icon" sizes="114x114" href="${resource(dir: 'img/logo', file: 'flexygames-icon-114x114.png')}" />
    <link rel="manifest" href="${createLink(controller: 'push', action: 'manifest')}" />
    <link rel="stylesheet" href="${resource(dir: 'css', file: 'flexygames.css')}?v=${flexy.fileVersion(path: '/css/flexygames.css')}" />

    <g:set var="now" value="${System.currentTimeMillis()}" />
    
    <g:layoutHead />
</head>

<body class="fx-has-bottom-nav ${pageProperty(name: 'body.class')}" onload="${pageProperty(name: 'body.onload')}">
    <header class="site-header">
        <div class="container header-bar">
            <a class="brand" href="${createLink(controller: 'site', action: 'home')}">
                <img src="${resource(dir: 'img/logo', file: 'flexygames-logo-274x80.png')}" alt="FlexyGames" width="137"
                    height="40" />
            </a>

            <input type="checkbox" id="nav-toggle" class="nav-toggle" />
            <label for="nav-toggle" class="nav-toggle-label" aria-label="${message(code: 'layout.mainMenu')}">
                <span></span><span></span><span></span>
            </label>

            <nav id="mainNav" class="main-nav" aria-label="${message(code: 'layout.mainMenu')}">
                <g:link controller="site" action="home"
                    class="${controllerName == 'site' && actionName in ['home', null] ? 'active' : ''}">
                    <g:message code="mainMenu.home" />
                </g:link>
                <g:link controller="session" action="list" class="${controllerName == 'session' ? 'active' : ''}">
                    <g:message code="mainMenu.sessions" />
                </g:link>
                <g:link controller="team" action="list" class="${controllerName == 'team' ? 'active' : ''}">
                    <g:message code="mainMenu.teams" />
                </g:link>
                <g:link controller="player" action="list" class="${controllerName == 'player' ? 'active' : ''}">
                    <g:message code="mainMenu.players" />
                </g:link>
                <g:link controller="playground" action="list"
                    class="${controllerName == 'playground' ? 'active' : ''}">
                    <g:message code="mainMenu.playgrounds" />
                </g:link>
                <g:link controller="site" action="stats"
                    class="${controllerName == 'site' && actionName == 'stats' ? 'active' : ''}">
                    <g:message code="mainMenu.stats" />
                </g:link>
                <g:link controller="site" action="about"
                    class="${controllerName == 'site' && actionName == 'about' ? 'active' : ''}">
                    <g:message code="mainMenu.about" />
                </g:link>
                <g:link controller="site" action="contact"
                    class="${controllerName == 'site' && actionName == 'contact' ? 'active' : ''}">
                    <g:message code="mainMenu.contact" />
                </g:link>
            </nav>

            <div class="account">
                <g:set var="fxLang" value="${org.springframework.context.i18n.LocaleContextHolder.locale?.language}" />
                <g:set var="fxLangCode" value="${fxLang == 'en' ? 'EN' : (fxLang == 'fr' ? 'FR' : (fxLang ?: 'FR').toUpperCase())}" />
                <details class="lang-menu" id="langMenu">
                    <summary class="lang-toggle" aria-label="${message(code: 'language.menu')}"
                        title="${message(code: 'language.menu')}">${fxLangCode}</summary>
                    <div class="lang-menu-panel">
                        <a href="${createLink(controller: 'site', action: 'language', params: [lang: 'fr'])}"
                            class="lang-choice" lang="fr" hreflang="fr" ${fxLang == 'fr' ? 'aria-current="true"' : ''}>
                            <g:message code="language.fr" />
                        </a>
                        <a href="${createLink(controller: 'site', action: 'language', params: [lang: 'en'])}"
                            class="lang-choice" lang="en" hreflang="en" ${fxLang == 'en' ? 'aria-current="true"' : ''}>
                            <g:message code="language.en" />
                        </a>
                    </div>
                </details>
                <details class="theme-menu" id="themeMenu">
                    <summary id="themeToggle" class="theme-toggle" data-label-auto="${message(code: 'theme.auto')}"
                        data-label-light="${message(code: 'theme.light')}"
                        data-label-dark="${message(code: 'theme.dark')}" data-label-psg="${message(code: 'theme.psg')}"
                        data-label-om="${message(code: 'theme.om')}" data-label-nice="${message(code: 'theme.nice')}"
                        data-label-asm="${message(code: 'theme.asm')}" aria-label="${message(code: 'theme.auto')}"
                        title="${message(code: 'theme.auto')}">
                        <svg class="theme-icon theme-icon-auto" viewBox="0 0 24 24" aria-hidden="true">
                            <circle cx="12" cy="12" r="8.5" fill="none" stroke="currentColor" stroke-width="2" />
                            <path d="M12 3.5a8.5 8.5 0 0 1 0 17z" fill="currentColor" />
                        </svg>
                        <svg class="theme-icon theme-icon-light" viewBox="0 0 24 24" aria-hidden="true">
                            <circle cx="12" cy="12" r="4.5" fill="currentColor" />
                            <g stroke="currentColor" stroke-width="2" stroke-linecap="round">
                                <path
                                    d="M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8" />
                            </g>
                        </svg>
                        <svg class="theme-icon theme-icon-dark" viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M20.5 14.5A8.5 8.5 0 0 1 9.5 3.5a8.5 8.5 0 1 0 11 11z" fill="currentColor" />
                        </svg>
                        <span class="theme-icon theme-icon-psg theme-swatch theme-swatch-psg" aria-hidden="true"></span>
                        <span class="theme-icon theme-icon-om theme-swatch theme-swatch-om" aria-hidden="true"></span>
                        <span class="theme-icon theme-icon-nice theme-swatch theme-swatch-nice"
                            aria-hidden="true"></span>
                        <span class="theme-icon theme-icon-asm theme-swatch theme-swatch-asm" aria-hidden="true"></span>
                    </summary>
                    <div class="theme-menu-panel">
                        <button type="button" class="theme-choice" data-choice="auto"><span
                                class="theme-swatch theme-swatch-auto" aria-hidden="true"></span>
                            <g:message code="theme.menu.auto" />
                        </button>
                        <button type="button" class="theme-choice" data-choice="light"><span
                                class="theme-swatch theme-swatch-light" aria-hidden="true"></span>
                            <g:message code="theme.menu.light" />
                        </button>
                        <button type="button" class="theme-choice" data-choice="dark"><span
                                class="theme-swatch theme-swatch-dark" aria-hidden="true"></span>
                            <g:message code="theme.menu.dark" />
                        </button>
                        <hr class="theme-menu-sep" />
                        <button type="button" class="theme-choice" data-choice="psg"><span
                                class="theme-swatch theme-swatch-psg" aria-hidden="true"></span>
                            <g:message code="theme.menu.psg" />
                        </button>
                        <button type="button" class="theme-choice" data-choice="om"><span
                                class="theme-swatch theme-swatch-om" aria-hidden="true"></span>
                            <g:message code="theme.menu.om" />
                        </button>
                        <button type="button" class="theme-choice" data-choice="nice"><span
                                class="theme-swatch theme-swatch-nice" aria-hidden="true"></span>
                            <g:message code="theme.menu.nice" />
                        </button>
                        <button type="button" class="theme-choice" data-choice="asm"><span
                                class="theme-swatch theme-swatch-asm" aria-hidden="true"></span>
                            <g:message code="theme.menu.asm" />
                        </button>
                    </div>
                </details>
                <shiro:user>
                    <%-- Phones: the player's initials show they are signed in, and open the sheet with their own links
                        --%>
                        <g:set var="fxMe" value="${request.currentUser}" />
                        <g:set var="fxMeName"
                            value="${fxMe?.username ?: org.apache.shiro.SecurityUtils.subject.principal?.toString() ?: ''}" />
                        <g:set var="fxInitials"
                            value="${(fxMe?.firstName?.trim() && fxMe?.lastName?.trim() ? fxMe.firstName.trim().take(1) + fxMe.lastName.trim().take(1) : fxMeName.take(2)).toUpperCase()}" />
                        <button type="button" class="fx-me-avatar ${controllerName == 'myself' ? 'active' : ''}"
                            aria-haspopup="dialog" aria-expanded="false" aria-controls="fxMeSheet"
                            aria-label="${fxMeName.encodeAsHTML()}"
                            title="${fxMeName.encodeAsHTML()}">${fxInitials.encodeAsHTML()}</button>
                        <details class="dropdown">
                            <summary><span class="account-greeting">
                                    <g:message code="logbox.welcome" />
                                </span> <strong>
                                    <shiro:principal />
                                </strong></summary>
                            <ul class="dropdown-menu">
                                <li>
                                    <g:link controller="myself" action="mySessions">
                                        <g:message code="logbox.mySessions" />
                                    </g:link>
                                </li>
                                <li>
                                    <g:link controller="myself" action="myStats">
                                        <g:message code="logbox.myStats" />
                                    </g:link>
                                </li>
                                <li>
                                    <g:link controller="myself" action="myAccount">
                                        <g:message code="logbox.myAccount" />
                                    </g:link>
                                </li>
                                <shiro:hasRole name="Administrator">
                                    <li>
                                        <g:link controller="admin" action="index">
                                            <g:message code="logbox.adminLink" />
                                        </g:link>
                                    </li>
                                </shiro:hasRole>
                                <li>
                                    <g:link controller="authentification" action="signOut">
                                        <g:message code="logbox.logout" />
                                    </g:link>
                                </li>
                            </ul>
                        </details>
                </shiro:user>
                <shiro:notUser>
                    <g:link controller="authentification" action="login" class="btn btn-ghost">
                        <g:message code="logbox.login" />
                    </g:link>
                    <g:link controller="player" action="register" class="btn btn-primary account-register">
                        <g:message code="logbox.newAccount" />
                    </g:link>
                </shiro:notUser>
            </div>
        </div>
    </header>

    <shiro:user>
        <div id="fxPushAsk" class="fx-push-ask" hidden>
            <div class="container">
                <p><g:message code="push.ask.text" /></p>
                <div class="fx-push-ask-actions">
                    <button type="button" class="btn btn-primary" id="fxPushAskYes"><g:message code="push.ask.enable" /></button>
                    <button type="button" class="btn" id="fxPushAskLater"><g:message code="push.ask.later" /></button>
                </div>
            </div>
        </div>
    </shiro:user>

    <main id="mainBody" class="container site-main">
        <g:layoutBody />
    </main>

    <%-- Footer: who is online, then the credits --%>
        <footer class="site-footer fx-footer">
            <div class="container fx-footer-top">
                <%-- Who is online: the same texts and list as on the former site --%>
                    <section class="fx-footer-online">
                        <h2 class="fx-footer-title">
                            <g:message code="layout.whoIsOnline" />
                        </h2>
                        <g:set var="onlineUsers"
                            value="${grails.web.context.ServletContextHolder.getServletContext().onlineUsers}" />
                        <g:if test="${onlineUsers && !onlineUsers.isEmpty()}">
                            <p>
                                <g:if test="${onlineUsers.size() < 2}">
                                    <g:message code="layout.whoIsOnline.text.onePlayer" args="[onlineUsers.size()]" />
                                </g:if>
                                <g:else>
                                    <g:message code="layout.whoIsOnline.text.multiPlayers"
                                        args="[onlineUsers.size()]" />
                                </g:else>
                            </p>
                            <ul class="inline-list">
                                <g:each in="${onlineUsers}" var="user">
                                    <g:if test="${user != null}">
                                        <li>
                                            <g:link controller="player" action="show" id="${user.id}">${user}</g:link>
                                        </li>
                                    </g:if>
                                    <g:else>
                                        <li>${user}</li>
                                    </g:else>
                                </g:each>
                            </ul>
                        </g:if>
                        <g:else>
                            <p>
                                <g:message code="layout.whoIsOnline.text.noPlayer" />
                            </p>
                        </g:else>
                    </section>
            </div>

            <div class="container fx-footer-bottom">
                <%-- <span>©
                    <g:formatDate date="${new Date()}" format="yyyy" /> FlexyGames</span> --%>
                    <span class="fx-footer-powered">
                        <span>
                            <g:message code="fx.footer.poweredBy" />
                        </span>
                        <a href="https://grails.apache.org"><img
                                src="${resource(dir: 'img', file: 'misc/powered-by-grails.gif')}"
                                alt="Grails" /></a>
                        <%-- <a href="https://groovy-lang.org"><img
                                src="${resource(dir: 'img', file: 'misc/powered-by-groovy.jpg')}"
                                alt="Groovy" /></a> --%>
                            <a href="https://tomcat.apache.org"><img
                                    src="${resource(dir: 'img', file: 'misc/powered-by-tomcat.jpg')}"
                                    alt="Tomcat" /></a>
                            <a href="https://www.debian.org"><img
                                    src="${resource(dir: 'img', file: 'misc/powered-by-debian.jpg')}"
                                    alt="Debian" /></a>
                    </span>
            </div>

            <shiro:hasRole name="Administrator">
                <g:set var="rt" value="${java.lang.Runtime.getRuntime()}" />
                <p class="container page-stats">
                    <g:if test="${timeBeforeController && timeAfterController}">
                        Rendered in ${now - timeBeforeController} ms (controller: ${timeAfterController -
                        timeBeforeController} ms,
                        view: ${now - timeAfterController} ms) ·
                    </g:if>
                    Memory used ${(int) ((rt.totalMemory() - rt.freeMemory()) / 1024)} kB of ${(int) (rt.maxMemory() /
                    1024)} kB
                </p>
            </shiro:hasRole>
        </footer>

        <%-- Phones: bottom navigation, with the other links in the "Plus" sheet --%>
            <nav class="fx-bottom-nav" aria-label="${message(code: 'layout.mainMenu')}">
                <g:link controller="site" action="home"
                    class="${controllerName == 'site' && actionName in ['home', null] ? 'active' : ''}"
                    aria-current="${controllerName == 'site' && actionName in ['home', null] ? 'page' : 'false'}">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                        stroke-linejoin="round" aria-hidden="true">
                        <path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z" />
                    </svg>
                    <g:message code="mainMenu.home" />
                </g:link>
                <g:link controller="session" action="list" class="${controllerName == 'session' ? 'active' : ''}"
                    aria-current="${controllerName == 'session' ? 'page' : 'false'}">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                        stroke-linejoin="round" aria-hidden="true">
                        <rect x="3" y="4" width="18" height="17" rx="2" />
                        <path d="M16 2v4M8 2v4M3 10h18" />
                    </svg>
                    <g:message code="mainMenu.sessions" />
                </g:link>
                <g:link controller="team" action="list" class="${controllerName == 'team' ? 'active' : ''}"
                    aria-current="${controllerName == 'team' ? 'page' : 'false'}">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
                        stroke-linejoin="round" aria-hidden="true">
                        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                        <circle cx="9" cy="7" r="4" />
                        <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
                        <path d="M16 3.13a4 4 0 0 1 0 7.75" />
                    </svg>
                    <g:message code="mainMenu.teams" />
                </g:link>
                <%-- Players and the other pages are in the "Plus" sheet, which lights up while one of them is
                    shown --%>
                    <g:set var="inMoreSheet"
                        value="${controllerName in ['player', 'playground'] || (controllerName == 'site' && actionName in ['stats', 'about', 'contact'])}" />
                    <button type="button" id="fxMoreButton" class="${inMoreSheet ? 'active' : ''}"
                        aria-haspopup="dialog" aria-expanded="false" aria-controls="fxMoreSheet">
                        <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                            <circle cx="5" cy="12" r="2" />
                            <circle cx="12" cy="12" r="2" />
                            <circle cx="19" cy="12" r="2" />
                        </svg>
                        <g:message code="fx.nav.more" />
                    </button>
            </nav>

            <%-- Phones: the signed-in player's own links, opened by their initials in the header --%>
                <shiro:user>
                    <dialog id="fxMeSheet" class="fx-sheet fx-sheet--top"
                        aria-label="${(fxMeName ?: '').encodeAsHTML()}">
                        <h2>
                            <shiro:principal />
                        </h2>
                        <ul>
                            <li>
                                <g:link controller="myself" action="mySessions">
                                    <g:message code="logbox.mySessions" />
                                </g:link>
                            </li>
                            <li>
                                <g:link controller="myself" action="myStats">
                                    <g:message code="logbox.myStats" />
                                </g:link>
                            </li>
                            <li>
                                <g:link controller="myself" action="myAccount">
                                    <g:message code="logbox.myAccount" />
                                </g:link>
                            </li>
                            <shiro:hasRole name="Administrator">
                                <li>
                                    <g:link controller="admin" action="index">
                                        <g:message code="logbox.adminLink" />
                                    </g:link>
                                </li>
                            </shiro:hasRole>
                            <li>
                                <g:link controller="authentification" action="signOut">
                                    <g:message code="logbox.logout" />
                                </g:link>
                            </li>
                        </ul>
                        <form method="dialog"><button class="fx-sheet-close">
                                <g:message code="fx.nav.close" />
                            </button></form>
                        <span class="fx-sheet-handle" aria-hidden="true"></span>
                    </dialog>
                </shiro:user>

                <dialog id="fxMoreSheet" class="fx-sheet" aria-label="${message(code: 'fx.nav.more')}">
                    <span class="fx-sheet-handle" aria-hidden="true"></span>
                    <shiro:notUser>
                        <ul>
                            <li>
                                <g:link controller="player" action="register">
                                    <g:message code="logbox.newAccount" />
                                </g:link>
                            </li>
                            <li>
                                <g:link controller="authentification" action="login">
                                    <g:message code="logbox.login" />
                                </g:link>
                            </li>
                        </ul>
                    </shiro:notUser>
                    <h2>
                        <g:message code="fx.nav.site" />
                    </h2>
                    <ul>
                        <li>
                            <g:link controller="player" action="list">
                                <g:message code="mainMenu.players" />
                            </g:link>
                        </li>
                        <li>
                            <g:link controller="playground" action="list">
                                <g:message code="mainMenu.playgrounds" />
                            </g:link>
                        </li>
                        <li>
                            <g:link controller="site" action="stats">
                                <g:message code="mainMenu.stats" />
                            </g:link>
                        </li>
                        <li>
                            <g:link controller="site" action="about">
                                <g:message code="mainMenu.about" />
                            </g:link>
                        </li>
                        <li>
                            <g:link controller="site" action="contact">
                                <g:message code="mainMenu.contact" />
                            </g:link>
                        </li>
                    </ul>
                    <form method="dialog"><button class="fx-sheet-close">
                            <g:message code="fx.nav.close" />
                        </button></form>
                </dialog>

                <%-- Message asked before a Forfait (the reason, shown in the participants log), instead of the
                    browser's prompt --%>
                    <dialog id="fxMessageDialog" class="fx-dialog" aria-labelledby="fxMessageTitle"
                        data-title-declined="${message(code: 'fx.message.title.DECLINED')}"
                        data-title-other="${message(code: 'fx.message.title.other')}"
                        data-confirm-declined="${message(code: 'fx.message.confirm.DECLINED')}"
                        data-confirm-other="${message(code: 'fx.message.confirm.other')}"
                        data-title-manager="${message(code: 'fx.message.title.other')}"
                        data-confirm-manager="${message(code: 'fx.message.confirm.manager')}"
                        data-label-manager="${message(code: 'fx.message.label.manager')}"
                        data-placeholder-manager="${message(code: 'fx.message.placeholder.manager')}">
                        <form method="dialog">
                            <h2 id="fxMessageTitle"></h2>
                            <p class="fx-dialog-text" id="fxMessageWhat" hidden></p>
                            <label for="fxMessageText">
                                <g:message code="fx.message.label" />
                            </label>
                            <textarea id="fxMessageText" rows="3" maxlength="200"
                                placeholder="${message(code: 'fx.message.placeholder')}"></textarea>
                            <div class="fx-dialog-actions">
                                <button type="submit" value="cancel" class="fx-btn fx-btn--ghost" formnovalidate>
                                    <g:message code="fx.message.cancel" />
                                </button>
                                <button type="submit" value="confirm" class="fx-btn fx-btn--primary"
                                    id="fxMessageConfirm"></button>
                            </div>
                        </form>
                    </dialog>

                    <%-- Confirmation of a form marked data-fx-confirm, instead of the browser's confirm --%>
                        <dialog id="fxConfirmDialog" class="fx-dialog" aria-labelledby="fxConfirmText">
                            <form method="dialog">
                                <p id="fxConfirmText" class="fx-dialog-text"></p>
                                <div class="fx-dialog-actions">
                                    <button type="submit" value="cancel" class="fx-btn fx-btn--ghost">
                                        <g:message code="fx.message.cancel" />
                                    </button>
                                    <button type="submit" value="confirm" class="fx-btn fx-btn--confirm">
                                        <g:message code="fx.confirm.ok" />
                                    </button>
                                </div>
                            </form>
                        </dialog>

                        <shiro:user>
                            <div id="fxPushConfig" hidden
                                data-key-url="${createLink(controller: 'push', action: 'publicKey')}"
                                data-subscribe-url="${createLink(controller: 'push', action: 'subscribe')}"
                                data-unsubscribe-url="${createLink(controller: 'push', action: 'unsubscribe')}"
                                data-sw-url="${createLink(controller: 'push', action: 'serviceWorker')}"></div>
                            <script src="${resource(dir: 'js', file: 'push.js')}?v=${flexy.fileVersion(path: '/js/push.js')}"></script>
                        </shiro:user>

</body>

</html>
