// Emoji reactions of the comments: names the players behind an emoji, sends a tap without reloading the page,
// and opens the emoji picker.
// The picker is loaded from the CDN the first time a player opens it. Without this script, an emoji already there
// still works as a plain form button.
(function () {
	'use strict';

	// Names bubble. The stylesheet shows it on hover; on a touch screen a long press opens it, or a tap for a visitor,
	// who cannot react.
	var LONG_PRESS = 450;
	var pressTimer = null;
	var longPressed = false;

	function getItem(event) {
		return event.target.closest ? event.target.closest('.comment-reaction-item') : null;
	}

	function keepInside(item) {
		var names = item.querySelector('.comment-reaction-names');
		names.style.removeProperty('--shift');
		var box = names.getBoundingClientRect();
		if (!box.width) return;
		var width = document.documentElement.clientWidth;
		var shift = Math.max(0, 8 - box.left) - Math.max(0, box.right - width + 8);
		if (shift) names.style.setProperty('--shift', shift + 'px');
	}

	function closeNames() {
		clearTimeout(pressTimer);
		document.querySelectorAll('.comment-reaction-item.is-open').forEach(function (item) { item.classList.remove('is-open'); });
	}

	function openNames(item) {
		closeNames();
		item.classList.add('is-open');
		keepInside(item);
	}

	['mouseover', 'focusin'].forEach(function (type) {
		document.addEventListener(type, function (event) {
			var item = getItem(event);
			if (item) keepInside(item);
		});
	});
	document.addEventListener('pointerdown', function (event) {
		closeNames();
		longPressed = false;
		var item = getItem(event);
		if (!item || event.pointerType === 'mouse') return;
		if (!item.querySelector('button')) return openNames(item);
		pressTimer = setTimeout(function () {
			longPressed = true;
			openNames(item);
		}, LONG_PRESS);
	});
	['pointerup', 'pointercancel'].forEach(function (type) {
		document.addEventListener(type, function () { clearTimeout(pressTimer); });
	});
	document.addEventListener('scroll', closeNames, { passive: true });
	document.addEventListener('contextmenu', function (event) {
		if (longPressed && getItem(event)) event.preventDefault();
	});
	// The click that ends a long press does not change the reaction
	document.addEventListener('click', function (event) {
		if (!longPressed || !getItem(event)) return;
		longPressed = false;
		event.preventDefault();
		event.stopPropagation();
	}, true);

	var dialog = document.getElementById('fxEmojiDialog');
	if (!dialog || typeof dialog.showModal !== 'function') return;
	var host = dialog.querySelector('[data-fx-emoji-host]');
	var failure = dialog.querySelector('[data-fx-emoji-failure]');
	var picker = null;
	var target = null;

	function showAddButtons(root) {
		root.querySelectorAll('[data-fx-react-open]').forEach(function (button) { button.hidden = false; });
	}

	function loadPicker() {
		if (picker) return;
		failure.hidden = true;
		var library = dialog.getAttribute('data-library');
		var french = document.documentElement.lang.indexOf('fr') === 0;
		var language = french ? 'fr' : 'en';
		Promise.all([import(library + '/index.js'), import(library + '/i18n/' + language + '.js')]).then(function (modules) {
			if (picker) return;
			picker = new modules[0].Picker({
				locale: language,
				i18n: modules[1].default,
				dataSource: dialog.getAttribute('data-emojis') + '/' + language + '/emojibase/data.json'
			});
			picker.className = document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
			picker.addEventListener('emoji-click', function (event) {
				var form = target;
				dialog.close();
				if (form && event.detail.unicode) send(form, event.detail.unicode);
			});
			host.appendChild(picker);
		}).catch(function () { failure.hidden = false; });
	}

	// On a wide screen the picker opens next to the button, inside the window; on a phone the stylesheet makes it a bottom sheet
	function place(button) {
		dialog.style.left = dialog.style.top = '';
		if (window.matchMedia('(max-width: 759px)').matches) return;
		var from = button.getBoundingClientRect();
		var below = from.bottom + 6;
		var top = below + dialog.offsetHeight <= window.innerHeight ? below : from.top - dialog.offsetHeight - 6;
		dialog.style.left = Math.max(8, Math.min(from.left, window.innerWidth - dialog.offsetWidth - 8)) + 'px';
		dialog.style.top = Math.max(8, Math.min(top, window.innerHeight - dialog.offsetHeight - 8)) + 'px';
	}

	function send(form, emoji) {
		if (form.getAttribute('aria-busy') === 'true') return;
		form.setAttribute('aria-busy', 'true');
		var body = new URLSearchParams({ emoji: emoji, fragment: 'true' });
		fetch(form.action, { method: 'POST', body: body, credentials: 'same-origin' }).then(function (response) {
			// Signed out meanwhile: go to the login page
			if (response.redirected) {
				window.location.href = response.url;
				return;
			}
			return response.text().then(function (text) {
				if (response.status === 400) return report(form, text);
				if (!response.ok) throw new Error(response.status);
				replace(form, text, emoji);
			});
		}).catch(function () { report(form, dialog.getAttribute('data-error')); });
	}

	function replace(form, html, emoji) {
		var parsed = new DOMParser().parseFromString(html, 'text/html').querySelector('[data-fx-reactions]');
		if (!parsed) throw new Error('No reaction bar in the answer');
		showAddButtons(parsed);
		form.replaceWith(parsed);
		var same = Array.prototype.find.call(parsed.querySelectorAll('.comment-reaction'), function (button) { return button.value === emoji; });
		(same || parsed.querySelector('[data-fx-react-open]')).focus({ preventScroll: true });
	}

	function report(form, text) {
		form.removeAttribute('aria-busy');
		var error = form.querySelector('.comment-reaction-error');
		if (!error) {
			error = document.createElement('p');
			error.className = 'comment-reaction-error';
			error.setAttribute('role', 'alert');
			form.appendChild(error);
		}
		error.textContent = text;
	}

	document.addEventListener('submit', function (event) {
		if (!event.target.matches('[data-fx-reactions]') || !event.submitter) return;
		event.preventDefault();
		send(event.target, event.submitter.value);
	});

	document.addEventListener('click', function (event) {
		var button = event.target.closest('[data-fx-react-open]');
		if (!button) return;
		target = button.closest('[data-fx-reactions]');
		loadPicker();
		dialog.showModal();
		place(button);
	});

	dialog.addEventListener('click', function (event) {
		if (event.target === dialog || event.target.closest('[data-fx-emoji-close]')) dialog.close();
	});

	showAddButtons(document);
})();
