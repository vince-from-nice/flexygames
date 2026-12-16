package flexygames

import java.text.SimpleDateFormat

import groovy.util.logging.Slf4j

import org.apache.shiro.crypto.hash.Sha512Hash

import flexygames.GameAction
import flexygames.GameSkill
import flexygames.GameType
import flexygames.Participation
import flexygames.User
import flexygames.Playground
import flexygames.Session
import flexygames.SessionGroup
import flexygames.SessionRound
import flexygames.Role
import flexygames.Team

//import flexygames.Player;

@Slf4j
class BootStrap {

    def sessionsService

    def init = { servletContext ->
        log.info "***** FlexyGames: ApplicationBootStrap.init() started..."
        Locale.setDefault(new Locale("en"))
        // GORM writes collections (roles, permissions, memberships) only when a transaction commits.
        Role.withTransaction {
            if (!Role.findByName("Administrator")) {
                createObjects()
            } else {
                log.info "Database seems to be already populated => no objects creation !"
            }
            // The shared guest accounts, in every environment (created once, the first time this version starts)
            sessionsService.ensureGuestPool()
        }
        log.info "***** FlexyGames: ApplicationBootStrap.init() returned..."
    }
    
    def destroy = {
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() started..."
        log.info "***** FlexyGames: ApplicationBootStrap.destroy() returned..."                   
    }
    
    // Sample sessions sit around today, so the home page and the session list show past and coming sessions.
    private static Date hoursFromNow(int hours) {
        new Date(System.currentTimeMillis() + hours * 3600000L)
    }

    private static Date at21h(int daysFromToday) {
        Calendar c = Calendar.instance
        c.add(Calendar.DAY_OF_MONTH, daysFromToday)
        c.set(Calendar.HOUR_OF_DAY, 21)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        c.time
    }

    def private createObjects() {
        log.info "Creating objects..."
        
        def adminRole = new Role(name: "Administrator")
        adminRole.addToPermissions("*:*")
        adminRole.save()
        
        def playerRole = new Role(name: "Player")
        playerRole.addToPermissions("sessions:*")
        playerRole.addToPermissions("myself:*")
		playerRole.addToPermissions("manager:*")
		playerRole.addToPermissions("fileUploader:*")
        playerRole.save()
        
        Team t1
        t1 = new Team(name:"ASAS UrbanFoot Team", city: "Paris", email: "asas@onlacherien.org", webUrl:"http://www.onlacherien.org")
        t1.save()
        
        Team t2
        t2 = new Team(name:"ASAS UrbanFoot Guests", city: "Paris", email: "asas@onlacherien.org", webUrl:"http://www.onlacherien.org")
        t2.save()
        
        Team t3
        t3 = new Team(name:"ASAS Volleyball Team", city: "Paris", email: "asas@onlacherien.org", webUrl:"http://www.onlacherien.org")
        t3.save()
        
        Team t4
        t4 = new Team(name:"ASAS Volleyball Guests", city: "Paris", email: "asas@onlacherien.org", webUrl:"http://www.onlacherien.org")
        t4.save()
        
        User u
        
        User turman = new User(username:"turman", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"vincent.frison@gmail.com")
        turman.addToRoles(playerRole)
        turman.addToRoles(adminRole)
        turman.addToMemberships(new Membership(user: turman, team: t1, manager: true, regularForTraining: true, regularForCompetition: false))
        turman.save()
        
        User user1 = new User(username:"user1", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"user1@example.com")
        user1.addToRoles(playerRole)
        user1.addToMemberships(new Membership(user: user1, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        user1.save()
        
        User user2 = new User(username:"user2", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"user2@example.com")
        user2.addToRoles(playerRole)
        user2.addToMemberships(new Membership(user: user2, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        user2.save()
        
        User user3 = new User(username:"user3", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"user3@example.com")
        user3.addToRoles(playerRole)
        user3.addToMemberships(new Membership(user: user3, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        user3.save()
        
        User user4 = new User(username:"user4", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"user4@example.com")
        user4.addToRoles(playerRole)
        user4.addToMemberships(new Membership(user: user4, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        user4.save()
        
        User user5 = new User(username:"user5", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email:"user5@example.com")
        user5.addToRoles(playerRole)
        user5.addToMemberships(new Membership(user: user5, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        user5.save()
       
        GameType foot
        foot = new GameType(name:"Football")
        foot.addToSkills(new GameSkill(code: "Goalkeeper", type: foot))
        foot.addToSkills(new GameSkill(code: "Defender", type: foot))
        foot.addToSkills(new GameSkill(code: "Midfielder", type: foot))
        foot.addToSkills(new GameSkill(code: "Forward", type: foot))
        foot.save()
        
        GameType volley
        volley = new GameType(name: "Volleyball")
        volley.addToSkills(new GameSkill(code: "Libero", type: volley))
        volley.addToSkills(new GameSkill(code: "Setter", type: volley))
        volley.addToSkills(new GameSkill(code: "Blocker", type: volley))
        volley.addToSkills(new GameSkill(code: "Hitter", type: volley))
        volley.save()
        
        Playground bonneuil = new Playground(name:"UrbanFoot de Bonneuil", zip: "94380", city: "Bonneuil-sur-Marne", latitude: 48.7712f, longitude: 2.4870f).save()
        Playground meudon = new Playground(name:"DreamFoot de Meudon", zip: "92190", city: "Meudon", latitude: 48.8127f, longitude: 2.2364f).save()
        Playground turgot = new Playground(name:"Lycée Turgot", street: "69 rue de Turbigo", zip: "75003", city: "Paris", latitude: 48.8662f, longitude: 2.3578f).save()
        Playground pv = new Playground(name:"Lycée Paul-Valérie", street: "38 boulevard Soult", zip: "75012", city: "Paris", latitude: 48.8402f, longitude: 2.4094f).save()
        
        SessionGroup sgFoot = new SessionGroup(name:"Entraînements de foot à 5 d'ASAS (2011-2012)", defaultType: foot, defaultPlayground:bonneuil, defaultMinPlayerNbr: 8, defaultMaxPlayerNbr: 10, defaultPreferredPlayerNbr: 10, defaultDuration: 60, defaultLockingTime: 0)
        sgFoot.addToDefaultTeams(t1)
        sgFoot.save()
        
        SessionGroup sgVolley = new SessionGroup(name:"Entraînements de volleyball d'ASAS (2011-2012)", defaultType: volley, defaultPlayground:turgot, defaultMinPlayerNbr: 4, defaultMaxPlayerNbr: 24, defaultPreferredPlayerNbr: 16, defaultDuration: 60, defaultLockingTime: 0)
        sgVolley.addToDefaultTeams(t3)
        sgVolley.save()
        
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm")
        
        Session s1 = new Session(date: at21h(-14), type: foot, playground: bonneuil, group:sgFoot)
        s1.save()
        Session s2 = new Session(date: at21h(-7), type: foot, playground: meudon, group:sgFoot)
        s2.save()
        Session s3 = new Session(date: at21h(-1), type: foot, playground: bonneuil, group:sgFoot)
        s3.save()
        Session s4 = new Session(date: at21h(2), type: foot, playground: bonneuil, group:sgFoot)
        s4.save()
        Session s5 = new Session(date: at21h(5), type: foot, playground: bonneuil, group:sgFoot)
        s5.save()
       
        df = new SimpleDateFormat("yyyy-MM-dd HH:mm")
        
        def activityLogRequest = df.format(new Date()) + " : participation has been  " + Participation.Status.REQUESTED.code
        def activityLogApproved= df.format(new Date()) + " : participation has been " + Participation.Status.APPROVED.code
        def activityLogDeclined= df.format(new Date()) + " : participation has been  " + Participation.Status.DECLINED.code
        
        new Participation(lastUpdate: new Date(), player: turman, session:s4, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user1, session:s4, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user2, session:s4, statusCode: Participation.Status.DECLINED.code, activityLog: activityLogDeclined).save()
        new Participation(lastUpdate: new Date(), player: user3, session:s4, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user4, session:s4, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user5, session:s4, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()
        
        new Participation(lastUpdate: new Date(), player: turman, session:s5, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest)
        new Participation(lastUpdate: new Date(), player: user1, session:s5, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user2, session:s5, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()
        new Participation(lastUpdate: new Date(), player: user3, session:s5, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()
        new Participation(lastUpdate: new Date(), player: user4, session:s5, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()
        new Participation(lastUpdate: new Date(), player: user5, session:s5, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()
        // Past sessions already played, so that the stats and the "did not play last time" mention have something to show
        [[s2, [turman, user1, user3, user4], [user2]], [s3, [turman, user1, user4, user5], [user3]]].each { played ->
            played[1].each { player ->
                new Participation(lastUpdate: new Date(), player: player, session: played[0], statusCode: Participation.Status.DONE_GOOD.code, activityLog: activityLogApproved).save()
            }
            played[2].each { player ->
                new Participation(lastUpdate: new Date(), player: player, session: played[0], statusCode: Participation.Status.UNDONE.code, activityLog: activityLogApproved).save()
            }
        }

        // Task types offered under "Je peux aider", and one ball already promised for the next session
        Map<String, TaskType> taskTypes = ["BALLS", "BEERS", "CAMERAMAN", "COACHING", "JERSEY", "REFEREE"].collectEntries { code ->
            [code, new TaskType(code: code).save()]
        }
        new Task(type: taskTypes.BALLS, session: s4, user: user1).save()

        // "joueur": a plain player, member of the foot team but neither manager nor administrator
        User joueur = new User(username: "joueur", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email: "joueur@example.com")
        joueur.addToRoles(playerRole)
        joueur.addToMemberships(new Membership(user: joueur, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
        joueur.save()

        // A match of 8 against 8 with 16 accepted players, to try the compositions
        List<User> sixteen = [turman, joueur, user1, user2, user3, user4, user5]
        (6..14).each { i ->
            User extra = new User(username: "user${i}", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email: "user${i}@example.com")
            extra.addToRoles(playerRole)
            extra.addToMemberships(new Membership(user: extra, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
            extra.save()
            sixteen << extra
        }
        SessionGroup sgMatch = new SessionGroup(name: "Matchs à 8 contre 8 d'ASAS", defaultType: foot, defaultPlayground: meudon, defaultMinPlayerNbr: 14, defaultMaxPlayerNbr: 16, defaultPreferredPlayerNbr: 16, defaultDuration: 90, defaultLockingTime: 0)
        sgMatch.addToDefaultTeams(t1)
        sgMatch.save()
        Session match = new Session(date: at21h(3), type: foot, playground: meudon, group: sgMatch)
        match.save()
        sixteen.each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: match, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        }

        // Players with a history, for the counters of the participants list: a regular with every kind of incident
        // (recent absence, old delay and gatecrash), another with old delays, and a message left by a manager.
        // Not user1 nor user2: the integration tests edit those.
        User regular = sixteen.find { it.username == 'user6' }
        regular.participationCounter = 576; regular.votingScoreCounter = 16
        regular.absenceCounter = 9; regular.absenceLastDate = new Date() - 3
        regular.delayCounter = 3; regular.delayLastDate = new Date() - 120
        regular.gateCrashCounter = 1; regular.gateCrashLastDate = new Date() - 200
        regular.memberships*.feesUpToDate = true
        regular.save()
        User late = sixteen.find { it.username == 'user7' }
        late.participationCounter = 42; late.votingScoreCounter = 5
        late.delayCounter = 2; late.delayLastDate = new Date() - 150
        late.save()
        Participation withMessage = Participation.findByPlayerAndSession(user3, match)
        withMessage.userLog = "J'arrive vers 21h15, je bloque au boulot"
        withMessage.lastUpdater = "turman"
        withMessage.save()

        // Two pitches: the same 16 accepted on the main pitch and 10 more accepted on the 2nd pitch
        List<User> secondPitch = (15..24).collect { i ->
            User extra = new User(username: "user${i}", passwordHash: new Sha512Hash("gluar").toHex(), registrationDate: new Date(), email: "user${i}@example.com")
            extra.addToRoles(playerRole)
            extra.addToMemberships(new Membership(user: extra, team: t1, manager: false, regularForTraining: true, regularForCompetition: false))
            extra.save()
        }
        SessionGroup sgTwoPitches = new SessionGroup(name: "Tournoi d'ASAS sur 2 terrains", defaultType: foot, defaultPlayground: bonneuil, defaultMinPlayerNbr: 20, defaultMaxPlayerNbr: 26, defaultPreferredPlayerNbr: 26, defaultDuration: 120, defaultLockingTime: 0)
        sgTwoPitches.addToDefaultTeams(t1)
        sgTwoPitches.save()
        Session tournament = new Session(date: at21h(8), type: foot, playground: bonneuil, group: sgTwoPitches)
        tournament.save()
        sixteen.each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: tournament, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        }
        secondPitch.each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: tournament, statusCode: Participation.Status.APPROVED_EXTRA.code, activityLog: activityLogApproved).save()
        }

        // The matches before the coming one, for "played / absent last time" (managers only): the last one, 2 days ago, was canceled,
        // so the one before it counts. Some played it (present, late, gatecrasher, or accepted and never reported), user6 and user15 were absent,
        // user10 had declined, the others were not in it: those get no mention. user15 is available for the coming match.
        // Created last, so the other sessions keep their ids.
        Map<String, User> byName = (sixteen + secondPitch).collectEntries { [(it.username): it] }
        Session lastMatch = new Session(date: at21h(-4), type: foot, playground: meudon, group: sgMatch)
        lastMatch.save()
        [turman: Participation.Status.DONE_GOOD, joueur: Participation.Status.DONE_GOOD, user3: Participation.Status.DONE_GOOD,
         user4: Participation.Status.DONE_GOOD, user5: Participation.Status.DONE_GOOD, user7: Participation.Status.DONE_LATE,
         user8: Participation.Status.DONE_BAD, user9: Participation.Status.APPROVED, user6: Participation.Status.UNDONE,
         user15: Participation.Status.UNDONE, user10: Participation.Status.DECLINED].each { name, status ->
            new Participation(lastUpdate: new Date(), player: byName[name], session: lastMatch, statusCode: status.code, activityLog: activityLogApproved).save()
        }
        Session canceledMatch = new Session(date: at21h(-2), type: foot, playground: meudon, group: sgMatch, canceled: true, cancelationUser: turman, cancelationDate: hoursFromNow(-80))
        canceledMatch.save()
        sixteen.each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: canceledMatch, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        }
        new Participation(lastUpdate: new Date(), player: byName.user15, session: match, statusCode: Participation.Status.AVAILABLE.code, activityLog: activityLogApproved).save()

        // Played and canceled sessions in the last hours and the coming days, so that the home page (yesterday to 5 days
        // ahead) shows some of each, for the "hide past / canceled sessions" buttons
        Session playedVolley = new Session(date: hoursFromNow(-3), type: volley, playground: turgot, group: sgVolley)
        playedVolley.save()
        [turman, joueur, user1, user3].each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: playedVolley, statusCode: Participation.Status.DONE_GOOD.code, activityLog: activityLogApproved).save()
        }
        new Session(date: hoursFromNow(-6), type: foot, playground: bonneuil, group: sgFoot, canceled: true, cancelationUser: turman, cancelationDate: hoursFromNow(-80)).save()
        Session playedFoot = new Session(date: hoursFromNow(-20), type: foot, playground: meudon, group: sgFoot)
        playedFoot.save()
        [turman, user2, user4, user5].each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: playedFoot, statusCode: Participation.Status.DONE_GOOD.code, activityLog: activityLogApproved).save()
        }
        Session canceledVolley = new Session(date: at21h(1), type: volley, playground: pv, group: sgVolley, canceled: true, cancelationUser: turman, cancelationDate: hoursFromNow(-80))
        canceledVolley.save()
        new Participation(lastUpdate: new Date(), player: turman, session: canceledVolley, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        new Session(date: at21h(4), type: foot, playground: meudon, group: sgFoot, canceled: true, cancelationUser: turman, cancelationDate: hoursFromNow(-80)).save()

        // A social events group for the foot team, with one upcoming social outing using a free-text location (no playground)
        SessionGroup sgSocial = new SessionGroup(name: "Événements sociaux pour ASAS UrbanFoot Team", social: true, defaultType: foot,
                defaultPlayground: null, defaultMinPlayerNbr: 1, defaultMaxPlayerNbr: 50, defaultPreferredPlayerNbr: 10,
                defaultDuration: 120, defaultLockingTime: 0, ballsTaskNeeded: false, jerseyTaskNeeded: false)
        sgSocial.addToDefaultTeams(t1)
        sgSocial.save()
        Session socialApero = new Session(name: "Apéro de fin d'année", description: "Verre et tapas entre joueurs",
                date: at21h(3), duration: 180, rdvBeforeStart: 0, type: foot, playground: null,
                customLocation: "Le Pub Saint-Michel, Paris", group: sgSocial)
        socialApero.save()
        [turman, user1, user3, user4].each { player ->
            new Participation(lastUpdate: new Date(), player: player, session: socialApero, statusCode: Participation.Status.APPROVED.code, activityLog: activityLogApproved).save()
        }
        new Participation(lastUpdate: new Date(), player: user2, session: socialApero, statusCode: Participation.Status.AVAILABLE.code, activityLog: activityLogApproved).save()
        new Participation(lastUpdate: new Date(), player: user5, session: socialApero, statusCode: Participation.Status.REQUESTED.code, activityLog: activityLogRequest).save()

        // Player counters, as the site keeps them when a status changes (SessionsService): a played session counts as a participation,
        // an absence, a delay, a gatecrash or a waiting list adds to its counter with the session's date. user6 and user7 keep their
        // made-up longer history, set above.
        Map<String, String> incidentCounters = [(Participation.Status.UNDONE.code): 'absence', (Participation.Status.DONE_LATE.code): 'delay',
                                                (Participation.Status.DONE_BAD.code): 'gateCrash', (Participation.Status.WAITING_LIST.code): 'waitingList']
        User.list().findAll { !(it.username in ['user6', 'user7']) }.each { User player ->
            List<Participation> parts = Participation.findAllByPlayer(player)
            player.participationCounter = parts.count { it.isEffective() }
            incidentCounters.each { code, counter ->
                List<Participation> hits = parts.findAll { it.statusCode == code }
                player."${counter}Counter" = hits.size()
                player."${counter}LastDate" = hits ? hits*.session*.date.max() : null
            }
            player.save()
        }

//        SessionRound sr11 = new SessionRound(session:s1/*, index: 1*/, playersForTeamA: [turman, user1, user5], playersForTeamB: [user2, user4, user3])
//        sr11.save()
//        SessionRound sr12 = new SessionRound(session:s1/*, index: 2*/, playersForTeamA: [turman, user1, user3], playersForTeamB: [user2, user4, user5])
//        sr12.save()
//        SessionRound sr13 = new SessionRound(session:s1/*, index: 3*/, playersForTeamA: [turman, user2, user3], playersForTeamB: [user1, user4, user5])
//        sr13.save()
//        
//        new GameAction(sessionRound: sr11, mainContributor: turman, secondaryContributor: user1).save()
//        new GameAction(sessionRound: sr11, mainContributor: turman, secondaryContributor: null).save()
//        new GameAction(sessionRound: sr11, mainContributor: turman, secondaryContributor: user1).save()
//        new GameAction(sessionRound: sr11, mainContributor: user1, secondaryContributor: turman).save()
//        new GameAction(sessionRound: sr11, mainContributor: user1, secondaryContributor: turman).save()
//        new GameAction(sessionRound: sr11, mainContributor: user2, secondaryContributor: user2).save()
//        new GameAction(sessionRound: sr11, mainContributor: user2, secondaryContributor: user2).save()
//        new GameAction(sessionRound: sr11, mainContributor: user2, secondaryContributor: user2).save()
        
    }
    
}
