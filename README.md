# FlexyGames

FlexyGames is community website for gentlemen allowing easy management of sportive sessions.

Concretly it is a web site developped with the Groovy language and with the Grails framework.

## Build and run

- **Stack:** Grails `7.2.4`, Groovy 4, Spring Boot 3, Hibernate 5.6 and Apache Shiro 3.
- **Java:** Java 17 or later; the Gradle wrapper downloads Gradle `8.14.5`, so no local Grails or Gradle install is needed.
- **Sample data:** `./gradlew bootRun -Dgrails.env=test` starts the site on `http://localhost:8080` with an in-memory H2
  database that `BootStrap.groovy` fills with sample teams, users and sessions.
- **Development database:** `./gradlew bootRun` expects a PostgreSQL database `flexygames` on `localhost:5432`.
- **Docker, without installing Java:** `docker compose up` starts the site on `http://localhost:8080` in the development
  environment, on an in-memory H2 database filled by `BootStrap.groovy`: `turman` (administrator and team manager),
  `joueur` (plain player) and `user1` to `user14`, all with password `gluar`, and a match with 16 accepted players.
  GSP views, CSS and JS changes show on reload; Groovy changes need `docker compose restart app`.
- **Production package:** `./gradlew bootWar` builds `build/libs/flexygames.war`.  
  It runs with `java -jar`, or in an external Tomcat `10.1` or later, because the app uses the Jakarta EE 10 servlet API.

## Database changes

- **Schema updates:** every environment runs with `dbCreate: update`, so Hibernate adds new tables and columns
  at the first start of a new version. It never drops or renames anything.
- **Remember me:** the Shiro cipher key is generated at the first start and kept in the `setting` table, so a restart
  keeps players signed in. `FLEXYGAMES_REMEMBER_ME_KEY` is optional and overrides that stored key.
- **Scripts:** `db/` holds one SQL script per change of the schema, for PostgreSQL.  
  Each script says what it changes, can run more than once, and ends with its rollback.
- **2026-12, guest players:** `db/2026-12-guest-players.sql` adds `uzer.guest`, `participation.invited_by_id` and `participation.guest_name`.  
  There are 5 shared guest accounts, `Guest01` to `Guest05`. Production already has `Guest01` and `Guest02`: the script marks them as guests, and the app creates the 3 missing ones itself at its first start.
- **2026-12, comment reactions:** `db/2026-12-comment-reactions.sql` adds the table `session_comment_reaction`.

## Front end

- **One layout:** every page uses the responsive `main` layout, on phones too.  
  There is no separate mobile site.
- **Stylesheets:** `src/main/webapp/css/flexygames.css` holds every rule of the site:
  tokens and page frame, then the responsive layout, then the OpenLayers popups, then the former feature rules.
- **Images:** `src/main/webapp/img` holds the site pictures: `logo` for the FlexyGames logos and icons,
  `user` for avatars, `team` for team logos, and `misc` for the footer badges.
- **Scripts:** `common.js` runs on every page (theme sheets, status dialogs, player search, playground maps).
  `session.js` runs on a session page (weather, compositions, scoresheets, participants).
  `reaction.js` runs on a session page (emoji reactions of the comments).
  OpenLayers, interact.js, CKEditor and the emoji picker come from a CDN; the project stores no external library.
- **Shared blocks:** `FlexyTagLib` (`flexy:gauge`, `flexy:statusChip`, `flexy:statusActions`) draws the places gauge and the
  Disponible / Forfait buttons used by the home page, the session list and the session page.
- **Rich-text editor:** the blog entries and the session comments use CKEditor 5 from jsDelivr.  
  Its address is `flexygames.ckeditor.*` in `application.yml`.  
  `comment.js` loads it only when a player clicks in a comment box, and the plain box stays usable without it.  
  A page in French also loads the French texts of the editor.
- **Mentions:** `@username` in a session comment tells that player, by push when one of their browsers is subscribed, else by mail.
  The mention is plain text in the comment: `ForumService` reads it when the comment is saved and turns it into a link when it is shown.
- **Message files:** a running `bootRun` copies an edited `messages*.properties` file into `build/classes/groovy/main`,
  and that copy wins over the source file.  
  After editing a message file while the server is stopped, delete those copies before the next `bootRun`.

## Tests

- **Unit tests:** `./gradlew test`.  
  They live in `src/test/unit/groovy`.
- **Integration tests:** `./gradlew integrationTest` starts the whole site on H2.  
  They live in `src/test/integration/groovy`.  
  `LoginSpec` and `PagesSpec` check the login, the access control and the main pages.
- **Generated stubs:** most `*ControllerSpec` and `*ServiceSpec` classes are generated stubs that end with
  `assert false, "TODO ..."`, so they fail until someone writes their test data.
