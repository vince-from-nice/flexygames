package flexygames

import grails.gorm.transactions.Transactional
import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

@Transactional
class VotingService {

	MessageSource messageSource

	/** Scores of the approved players, highest first, and the current user's choices for the session page. */
	@Transactional(readOnly = true)
	Map prepareSessionVotes(Session session, User currentUser) {
		def currentVotes = null
		def participantsByScore = []
		def votingPlayers = session.approvedParticipants
		if (votingPlayers.size() > 0) {
			def allVotes = Vote.findAllBySessionAndPlayerInList(session, votingPlayers)
			votingPlayers.each { player ->
				int score = 0
				allVotes.grep { it.player == player }.each { vote -> score += vote.score }
				player.scoreInCurrentSession = score
				participantsByScore << player
			}
			participantsByScore.sort { it.scoreInCurrentSession }
			participantsByScore = participantsByScore.reverse()
			if (currentUser) {
				currentVotes = [:]
				allVotes.grep { it.user == currentUser }.each { vote ->
					String choice = choiceNameFor(vote.score)
					if (choice) {
						currentVotes[choice] = vote.player
					}
				}
			}
		}
		[participantsByScore: participantsByScore, currentVotes: currentVotes]
	}

	/**
	 * Records the six choices of the vote form: three best players and three worst players.
	 * Accepted is enough: present, late and gatecrasher stay included, but a player
	 * still only marked approved can vote, and can be voted for.
	 */
	def vote(Session session, User voter, params) throws Exception  {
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

	/**
	 * Records one choice of that form: the player picked for a given score
	 * (+3, +2, +1, -3, -2 or -1). An empty choice clears the previous vote for that score.
	 */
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

	private static String choiceNameFor(int score) {
		switch (score) {
			case 3: return 'firstPositive'
			case 2: return 'secondPositive'
			case 1: return 'thirdPositive'
			case -3: return 'firstNegative'
			case -2: return 'secondNegative'
			case -1: return 'thirdNegative'
			default: return null
		}
	}

	// A message for the player, in the language of the current request
	private String text(String code, Object... args) {
		messageSource.getMessage(code, args, LocaleContextHolder.locale)
	}
}
