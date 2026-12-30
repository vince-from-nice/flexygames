package flexygames

import grails.gorm.transactions.Transactional
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

@Transactional
class VotingService {

	MessageSource messageSource

	def vote(Session session, User voter, params) throws Exception  {
		// Accepted is enough: present, late and gatecrasher stay included, but a player
		// still only marked approved can vote, and can be voted for.
		def allowed = session.approvedParticipants
		if (!allowed.contains(voter)) {
			throw new Exception(text('fx.error.voteNotParticipant'))
		}
		def existingVotes = Vote.findAllBySessionAndUser(session, voter)
		vote(session, voter, params.firstChoiceBestPlayer, 3, existingVotes, allowed)
		vote(session, voter, params.secondChoiceBestPlayer, 2, existingVotes, allowed)
		vote(session, voter, params.thirdChoiceBestPlayer, 1, existingVotes, allowed)
		vote(session, voter, params.firstChoiceWorstPlayer, -3, existingVotes, allowed)
		vote(session, voter, params.secondChoiceWorstPlayer, -2, existingVotes, allowed)
		vote(session, voter, params.thirdChoiceWorstPlayer, -1, existingVotes, allowed)
	}

	def vote(session, voter, playerName, score, existingVotes, allowed) throws Exception {
		User player
		if (playerName) {
			player = User.findByUsername(playerName)
			if (!player || !allowed.contains(player)) {
				throw new Exception(text('fx.error.voteNotEligible'))
			}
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

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
