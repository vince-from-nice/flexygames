// Sends the forms of a page zone marked data-fx-ajax without reloading the page.
// The server answers as for a plain form (a redirect to the page); the script reads that page and puts in place
// the new zone, the elements named by data-fx-ajax (for example the jump menu, with its counts) and the message.
// Without JavaScript, or when the answer is not the expected page, the forms work as plain forms.
(function () {
	'use strict';

	function formBody(form, submitter) {
		var data;
		try {
			data = new FormData(form, submitter);
		} catch (e) {
			data = new FormData(form);
			if (submitter && submitter.name) data.append(submitter.name, submitter.value);
		}
		return new URLSearchParams(data);
	}

	function replace(selector, from) {
		var current = document.querySelector(selector);
		var next = from.querySelector(selector);
		if (!current || !next) return null;
		next = document.importNode(next, true);
		current.replaceWith(next);
		return next;
	}

	// The message of the answer (done, or the error) is shown at the top of the zone, where the player is looking
	function showMessages(zone, from) {
		document.querySelectorAll('.fx-ajax-message').forEach(function (old) { old.remove(); });
		var page = document.querySelector('.fx-session-page') || document.body;
		page.querySelectorAll(':scope > .message, :scope > .errors').forEach(function (old) { old.remove(); });
		var source = from.querySelector('.fx-session-page') || from.body;
		var messages = source.querySelectorAll(':scope > .message, :scope > .errors');
		for (var i = messages.length - 1; i >= 0; i--) {
			var message = document.importNode(messages[i], true);
			message.classList.add('fx-ajax-message');
			message.setAttribute('role', message.classList.contains('errors') ? 'alert' : 'status');
			zone.prepend(message);
		}
	}

	function send(form, submitter, zone) {
		// Read before the buttons are disabled: a disabled submit button is not sent, and it names the action
		var body = formBody(form, submitter);
		var ids = {};
		zone.querySelectorAll('[id]').forEach(function (element) { ids[element.id] = true; });
		var extra = zone.getAttribute('data-fx-ajax');
		zone.setAttribute('aria-busy', 'true');
		zone.querySelectorAll('button, input[type=submit]').forEach(function (button) { button.disabled = true; });

		fetch(form.action, {
			method: 'POST',
			body: body,
			credentials: 'same-origin',
			headers: { 'X-Requested-With': 'XMLHttpRequest' }
		}).then(function (response) {
			return response.text().then(function (html) {
				var answer = new DOMParser().parseFromString(html, 'text/html');
				var next = response.ok && replace('#' + zone.id, answer);
				if (!next) {
					// Redirected to another page (for example the sign-in page): go there
					if (response.ok && response.redirected) { window.location.href = response.url; return; }
					// Any other answer (an error page, a form shown again): show it, as a plain form would
					document.open();
					document.write(html);
					document.close();
					return;
				}
				if (extra) extra.split(',').forEach(function (selector) { replace(selector.trim(), answer); });
				showMessages(next, answer);
				// A new item (a comment, a composition, a round) comes into view; a hidden one, such as an edit box, is skipped
				var added = Array.prototype.find.call(next.querySelectorAll('[id]'), function (element) {
					return !ids[element.id] && !element.closest('.fx-ajax-message') && element.getClientRects().length > 0;
				});
				document.dispatchEvent(new CustomEvent('fx:updated', { detail: { root: next, added: added || null } }));
				(added || next.querySelector('.fx-ajax-message') || next).scrollIntoView({ block: 'nearest', behavior: 'smooth' });
				if (added) added.classList.add('fx-ajax-added');
			}).catch(function () {
				// The server got the form, but its answer cannot be shown here: load the page again
				window.location.reload();
			});
		}, function () {
			// The request did not reach the server: send the form the plain way
			zone.removeAttribute('aria-busy');
			HTMLFormElement.prototype.submit.call(form);
		});
	}

	// Listens on window so the confirmation dialog (data-fx-confirm, on document) asks first
	window.addEventListener('submit', function (event) {
		var form = event.target;
		var zone = form.closest && form.closest('[data-fx-ajax][id]');
		if (event.defaultPrevented || !zone || !window.fetch || !window.DOMParser) return;
		event.preventDefault();
		send(form, event.submitter, zone);
	});
})();
