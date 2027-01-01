// Carpool zone of a session: the driver drags a ride request onto a seat of their car, then saves.
// A request already accepted sits on a seat of its car, with its pickup time.
(function () {
	'use strict';

	function move(card, x, y) {
		x += parseFloat(card.getAttribute('data-x')) || 0;
		y += parseFloat(card.getAttribute('data-y')) || 0;
		card.style.transform = 'translate(' + x + 'px, ' + y + 'px)';
		card.setAttribute('data-x', x);
		card.setAttribute('data-y', y);
	}

	// The form of the car keeps the requests to accept and the seat of each, sent by its Update button
	function assign(form, requestId, seat) {
		form.elements.approvedRequestIds.value += requestId + ',';
		form.elements.seatIndexes.value += seat + ',';
	}

	function placeAcceptedRequests(root) {
		var taken = {};
		root.querySelectorAll('.carpool-request-card[data-proposal]').forEach(function (card) {
			var proposalId = card.getAttribute('data-proposal');
			var form = document.getElementById('formOfCarpoolProposal' + proposalId);
			var seat = taken[proposalId] = (taken[proposalId] || 0) + 1;
			var seatId = 'Proposal' + proposalId + 'Seat' + seat;
			var seatBox = document.getElementById('dropZoneFor' + seatId);
			if (!form || !seatBox) return;
			assign(form, card.id.substring('carpoolRequestOf'.length), seat);
			form.elements['pickupTimeFor' + seatId].value = card.getAttribute('data-pickup-time');
			var from = card.getBoundingClientRect();
			var to = seatBox.getBoundingClientRect();
			move(card, to.left - from.left + 9, to.top - from.top + 6);
			card.classList.remove('draggableCarpoolRequest');
		});
	}

	// interact.js finds the cards and the seats by their class, so this also covers the ones added later
	function initDragging() {
		if (!window.interact) return;
		interact('.draggableCarpoolRequest').draggable({
			inertia: true,
			onmove: function (event) { move(event.target, event.dx, event.dy); }
		}).ignoreFrom('.fx-x'); // else the click at the end of the drag asks to delete the request
		interact('.carpoolProposalDropZone').dropzone({
			accept: '.draggableCarpoolRequest',
			overlap: 1.0,
			ondragenter: function (event) { event.target.classList.add('drop-target'); },
			ondragleave: function (event) { event.target.classList.remove('drop-target'); },
			ondropdeactivate: function (event) { event.target.classList.remove('drop-target'); },
			ondrop: function (event) {
				var match = /^dropZoneForProposal(\d+)Seat(\d+)$/.exec(event.target.id);
				assign(event.target.closest('form'), event.relatedTarget.id.substring('carpoolRequestOf'.length), match[2]);
			}
		});
	}

	document.addEventListener('DOMContentLoaded', function () {
		initDragging();
		placeAcceptedRequests(document);
	});

	// ajax-forms.js puts a new zone in place: the player was using its details, so they stay open
	document.addEventListener('fx:updated', function (event) {
		if (event.detail.root.id !== 'fx-carpool') return;
		var details = document.getElementById('carpoolDetailedZone');
		if (details.style.display === 'none') event.detail.root.querySelector('.sessionZoneHeader').click();
		placeAcceptedRequests(event.detail.root);
	});
})();
