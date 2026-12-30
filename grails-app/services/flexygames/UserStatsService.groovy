package flexygames

import grails.gorm.transactions.Transactional


class UserStatsService {

    @Transactional (readOnly = true)
    def getUserStats(User player) {
        def userStats = [:]

        def allEffectiveParticipations = player.getEffectiveParticipations()
        def allEffectiveSessions = player.getAllEffectiveSessions()
        def allSessionGroups = player.getAllEffectiveSessionGroups()

        // TODO fetch in one shot from the DB the playersInTeam* of all rounds
        def allRounds = []
        if (allEffectiveSessions.size() > 0) {
            allRounds = SessionRound.findAllBySessionInList(allEffectiveSessions)
        }

        userStats.player = player
        userStats.sessionGroups = []
        allSessionGroups.each { sessionGroup ->
            def group = [:]
            group.id = sessionGroup.id
            group.name = sessionGroup.name
            group.firstDefaultTeam = sessionGroup.defaultTeams.first()
            group.effectiveParticipations = 0
            group.actions = 0
            group.rounds = 0
            group.wins = 0
            group.draws = 0
            group.defeats = 0
            group.votingScore = 0
            userStats.sessionGroups << group
        }

        def allActions = player.actions
        allActions.each { action ->
            def group = userStats.sessionGroups.find { it.id == action.sessionRound.session.group.id }
            if (group != null) {
                group.actions++
            }
        }

        allEffectiveParticipations.each { part ->
            def group = userStats.sessionGroups.find { it.id == part.session.group.id }
            if (group != null) {
                group.effectiveParticipations++
                group.wins += part.getWins().size()
                group.draws += part.getDraws().size()
                group.defeats += part.getDefeats().size()
            }
        }

        allRounds.each { round ->
            def group = userStats.sessionGroups.find { it.id == round.session.group.id }
            if (group != null) {
                if (player in round.playersForTeamA || player in round.playersForTeamB) {
                    group.rounds++
                }
            }
        }

        player.receivedVotes.each { vote ->
            def group = userStats.sessionGroups.find { it.id == vote.session.group.id }
            if (group != null) {
                group.votingScore += vote.score
            }
        }

        def countedStatuses = [
                Participation.Status.DONE_GOOD,
                Participation.Status.UNDONE,
                Participation.Status.DONE_LATE,
                Participation.Status.DONE_BAD,
                Participation.Status.REMOVED,
                Participation.Status.WAITING_LIST,
                Participation.Status.REQUESTED
        ]
        userStats.participationCountByStatus = countedStatuses.collectEntries { status ->
            [(status.code()): countParticipationsByStatus(player, status.code())]
        }
        userStats.requestedCarpools = countRequestedCarpools(player)
        userStats.approvedCarpools = countApprovedCarpools(player)

        return userStats
    }

    @Transactional ()
    def refreshCountersForAllUsers() {
        for (User user in User.getAll()) {
            refreshCountersForUser(user)
        }
    }

    @Transactional
    void refreshCountersForUser(User user) {
        if (!user) {
            return
        }
        user.participationCounter = Participation.countByPlayerAndStatusCodeInList(user, [
                Participation.Status.DONE_GOOD.code,
                Participation.Status.DONE_LATE.code,
                Participation.Status.DONE_BAD.code
        ])
        user.absenceCounter = countParticipationsByStatus(user, Participation.Status.UNDONE.code())
        user.gateCrashCounter = countParticipationsByStatus(user, Participation.Status.DONE_BAD.code())
        user.delayCounter = countParticipationsByStatus(user, Participation.Status.DONE_LATE.code())
        user.waitingListCounter = countParticipationsByStatus(user, Participation.Status.WAITING_LIST.code())
        user.voteCounter = Vote.countByUser(user)
        user.votingScoreCounter = Vote.findAllByPlayer(user).sum { it.score ?: 0 } ?: 0
        user.actionCounter = GameAction.countByMainContributor(user)
        user.commentCounter = SessionComment.countByUser(user) + BlogComment.countByUser(user)
        user.save(failOnError: true)
    }

    /** Moves the denormalized counters the way a status change does. The participation already has its new status. */
    void adjustUserCounters(User player, String oldStatus, Participation participation) {
        String newStatus = participation.statusCode
        Participation previous = new Participation(statusCode: oldStatus)

        if (previous.isEffective() && !participation.isEffective()) {
            player.participationCounter = (player.participationCounter ?: 0) - 1
        }
        if (!previous.isEffective() && participation.isEffective()) {
            player.participationCounter = (player.participationCounter ?: 0) + 1
        }

        if (newStatus == Participation.Status.UNDONE.code) {
            player.absenceLastDate = participation.session.date
            player.absenceCounter = (player.absenceCounter ?: 0) + 1
        }
        if (newStatus == Participation.Status.DONE_LATE.code) {
            player.delayLastDate = participation.session.date
            player.delayCounter = (player.delayCounter ?: 0) + 1
        }
        if (newStatus == Participation.Status.DONE_BAD.code) {
            player.gateCrashLastDate = participation.session.date
            player.gateCrashCounter = (player.gateCrashCounter ?: 0) + 1
        }
        if (newStatus == Participation.Status.WAITING_LIST.code) {
            player.waitingListLastDate = participation.session.date
            player.waitingListCounter = (player.waitingListCounter ?: 0) + 1
        }
        if (oldStatus == Participation.Status.UNDONE.code) {
            player.absenceLastDate = null
            player.absenceCounter = (player.absenceCounter ?: 0) - 1
        }
        if (oldStatus == Participation.Status.DONE_LATE.code) {
            player.delayLastDate = null
            player.delayCounter = (player.delayCounter ?: 0) - 1
        }
        if (oldStatus == Participation.Status.DONE_BAD.code) {
            player.gateCrashLastDate = null
            player.gateCrashCounter = (player.gateCrashCounter ?: 0) - 1
        }
        if (oldStatus == Participation.Status.WAITING_LIST.code) {
            player.waitingListLastDate = null
            player.waitingListCounter = (player.waitingListCounter ?: 0) - 1
        }
    }

    /**
     * Reverses the denormalized counters that this session contributed.
     * Call this before the session is deleted, while participations and comments are still loaded.
     */
    void decrementCountersForDeletedSession(Session session) {
        if (!session) {
            return
        }
        session.participations?.each { Participation participation ->
            User player = participation.player
            if (!player) {
                return
            }
            if (participation.isEffective()) {
                player.participationCounter = (player.participationCounter ?: 0) - 1
            }
            if (participation.statusCode == Participation.Status.UNDONE.code) {
                player.absenceCounter = (player.absenceCounter ?: 0) - 1
            }
            if (participation.statusCode == Participation.Status.DONE_LATE.code) {
                player.delayCounter = (player.delayCounter ?: 0) - 1
            }
            if (participation.statusCode == Participation.Status.DONE_BAD.code) {
                player.gateCrashCounter = (player.gateCrashCounter ?: 0) - 1
            }
            if (participation.statusCode == Participation.Status.WAITING_LIST.code) {
                player.waitingListCounter = (player.waitingListCounter ?: 0) - 1
            }
        }
        session.comments?.each { SessionComment comment ->
            User author = comment.user
            if (author) {
                author.commentCounter = (author.commentCounter ?: 0) - 1
            }
        }
    }

    def countRequestedCarpools(User player) {
        return CarpoolRequest.countByEnquirer(player)
    }

    def countApprovedCarpools(User player) {
        def q = CarpoolRequest.where { driver.driver == player }
        return q.count()
    }

    def getActionsBySessionRound(User player, SessionRound sr) {
        def result = []
        player.actions.each { action ->
            if (action.sessionRound.id == sr.id) {
                result << action
            }
        }
        return result
    }

    def getActionsBySessionGroup(User player, SessionGroup group) {
        def result = []
        player.actions.each { action ->
            if (group.id in action.sessionRound.session.group.id) {
                result << action
            }
        }
        return result
    }

    def getActionsByTeam(User player, Team team) {
        def result = []
        player.actions.each { action ->
            if (team.id in action.sessionRound.session.group.defaultTeams*.id) {
                result << action
            }
        }
        return result
    }

    int countAllActiveParticipations(User player) {
        return Participation.countByPlayerAndStatusCodeNotEqual(player, Participation.Status.REQUESTED.code())
    }

    List<Participation> getActiveParticipations(User player, params) {
        return Participation.findAllByPlayerAndStatusCodeNotEqual(player, Participation.Status.REQUESTED.code(), [sort: "session.date", order: 'desc', offset: params.offset, max: params.max])
    }

    List<Participation> getEffectiveParticipationsBySessionGroup(User player, group) {
        def result = []
        player.getEffectiveParticipations().each { p ->
            if (group.id in p.session.group.id) {
                result << p
            }
        }
        return result
    }

    List<Participation> getEffectiveParticipationsByTeam(User player, Team team) {
        def result = []
        player.getEffectiveParticipations().each { p ->
            if (team.id in p.session.group.defaultTeams*.id) {
                result << p
            }
        }
        return result
    }

    SortedSet<Participation> getParticipationsByStatus(User player, statusCodes) {
        return player.participations.grep { it.statusCode in statusCodes }
    }

    int countParticipationsByStatus(User player, String statusCode) {
        Participation.countByPlayerAndStatusCode(player, statusCode)
    }

    List<Participation> getParticipationsByStatusAndTeam(User player, statusCodes, Team team) {
        def result = []
        getParticipationsByStatus(player, statusCodes).each { p ->
            if (team.id in p.session.group.defaultTeams*.id) {
                result << p
            }
        }
        return result
    }

    List<Participation> getParticipationsByStatusAndSessionGroup(User player, statusCodes, SessionGroup sessionGroup) {
        def result = []
        getParticipationsByStatus(player, statusCodes).each { p ->
            if (sessionGroup.id == p.session.group.id) {
                result << p
            }
        }
        return result
    }

    List<SessionRound> getRoundsByTeam(User player, team) {
        def result = []
        player.participations.each { p ->
            if (team.id in p.session.group.defaultTeams*.id) {
                p.session.rounds.each { r ->
                    if (player in r.playersForTeamA || player in r.playersForTeamB) result << r
                }
            }
        }
        return result
    }

    List<SessionRound> getRoundsBySessionGroup(User player, group) {
        def result = []
        player.participations.each { p ->
            if (group.id == p.session.group.id) {
                p.session.rounds.each { r ->
                    if (player in r.playersForTeamA || player in r.playersForTeamB) result << r
                }
            }
        }
        return result
    }

    List<SessionRound> getWins(User player) {
        def result = []
        player.participations.each { p ->
            result += p.wins
        }
        return result
    }

    List<SessionRound> getDraws(User player) {
        def result = []
        player.participations.each { p ->
            result += p.draws
        }
        return result
    }

    List<SessionRound> getDefeats(User player) {
        def result = []
        player.participations.each { p ->
            result += p.defeats
        }
        return result
    }

    List<SessionRound> getWinsByTeam(User player, team) {
        def result = []
        player.participations.each { p ->
            if (team.id in p.session.group.defaultTeams*.id) result += p.wins
        }
        return result
    }

    List<SessionRound> getDrawsByTeam(User player, team) {
        def result = []
        player.participations.each { p ->
            if (team.id in p.session.group.defaultTeams*.id) result += p.draws
        }
        return result
    }

    List<SessionRound> getDefeatsByTeam(User player, team) {
        def result = []
        player.participations.each { p ->
            if (team.id in p.session.group.defaultTeams*.id) result += p.defeats
        }
        return result
    }

    List<SessionRound> getWinsBySessionGroup(User player, group) {
        def result = []
        player.participations.each { p ->
            if (group.id == p.session.group.id) result += p.wins
        }
        return result
    }

    List<SessionRound> getDrawsBySessionGroup(User player, group) {
        def result = []
        player.participations.each { p ->
            if (group.id == p.session.group.id) result += p.draws
        }
        return result
    }

    List<SessionRound> getDefeatsBySessionGroup(User player, group) {
        def result = []
        player.participations.each { p ->
            if (group.id == p.session.group.id) result += p.defeats
        }
        return result
    }

    def getVotingScore(User player) {
        int score = 0
        player.receivedVotes.each { v ->
            score += v.score
        }
        return score
    }

    def getVotingScoreByTeam(User player, team) {
        int score = 0
        player.receivedVotes.each { v ->
            if (team.id in v.session.group.defaultTeams*.id) score += v.score
        }
        return score
    }

    def getVotingScoreBySessionGroup(User player, group) {
        int score = 0
        player.receivedVotes.each { v ->
            if (group.id == v.session.group.id) score += v.score
        }
        return score
    }
}
