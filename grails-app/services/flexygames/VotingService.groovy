package flexygames

import grails.gorm.transactions.Transactional
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

@Transactional
class VotingService {

	MessageSource messageSource

	def vote(Session session, User voter, params) throws Exception  {
		if (!session.effectiveParticipants.contains(voter)) {
			throw new Exception(text('fx.error.voteNotParticipant'))
		}
		def existingVotes = Vote.findAllBySessionAndUser(session, voter)
		vote(session, voter, params.firstChoiceBestPlayer, 3, existingVotes)
		vote(session, voter, params.secondChoiceBestPlayer, 2, existingVotes)
		vote(session, voter, params.thirdChoiceBestPlayer, 1, existingVotes)
		vote(session, voter, params.firstChoiceWorstPlayer, -3, existingVotes)
		vote(session, voter, params.secondChoiceWorstPlayer, -2, existingVotes)
		vote(session, voter, params.thirdChoiceWorstPlayer, -1, existingVotes)
	}

	def vote(session, voter, playerName, score, existingVotes) throws Exception {
		User player
		if (playerName) {
			player = User.findByUsername(playerName)
		}
		if (voter == player) {
			throw new Exception(text('fx.error.voteForYourself'))
		}
		Vote existingVote = existingVotes.find{it.user == voter && it.score == score}
		if (existingVote && existingVote.player != player) {
			existingVote.delete()
		}
		if (player && player != existingVote?.player) {
			def vote = new Vote(session: session, user: voter, player: player, score: score)
			if (!vote.save()) {
				throw new Exception("error on saving a vote: " + vote.errors)
			}
			player.votingScoreCounter = (player.votingScoreCounter ?: 0) + score
		}
	}

    def voteOld(User voter, User player, Session session, String voteString) throws Exception  {
		if (voter == player) {
			throw new Exception(text('fx.error.voteForYourself'))
		}
		
		if (!session.effectiveParticipants.contains(voter)) {
			throw new Exception(text('fx.error.voteNotParticipant'))
		}

		def newScore = 0
		if (voteString == "firstPositive") {
			newScore = 3;
		} else  if (voteString == "secondPositive") {
			newScore = 2;
		} else  if (voteString == "thirdPositive") {
			newScore = 1;
		} else  if (voteString == "firstNegative") {
			newScore = -3;
		} else  if (voteString == "secondNegative") {
			newScore = -2;
		} else  if (voteString == "thirdNegative") {
			newScore = -1;
		}

		def vote = null
		def existingVotes = Vote.findAllBySessionAndUser(session, voter)
		existingVotes.each { v ->
			if (v.score == newScore) {
				vote = v
			}
		}
		if (vote) {
			if (vote.player == player) {
				throw new Exception(text('fx.error.alreadyVoted'))
			}
			vote.setPlayer(player)
		} else {
			vote = new Vote(session: session, user: voter, player: player, score: newScore)
		}

		if (!vote.save()) {
			throw new Exception("error on saving : " + vote.errors)
		}
    }

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
