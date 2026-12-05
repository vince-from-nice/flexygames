// FlexyGames responsive redesign: "Plus" sheet, status changes with the Forfait message dialog, and the participants tabs.
(function () {
	'use strict';

	// Opens the message dialog of the layout; falls back to the browser prompt where <dialog> is missing
	// what: for a manager, the player and the new status shown in the dialog (the comment is then for that player)
	function askStatusMessage(code, onConfirm, onCancel, what) {
		var dialog = document.getElementById('fxMessageDialog');
		var kind = what ? 'manager' : (code === 'DECLINED' ? 'declined' : 'other');
		if (!dialog || typeof dialog.showModal !== 'function') {
			var text = window.prompt(dialog ? dialog.querySelector('label').textContent : '', '');
			if (text === null) { if (onCancel) onCancel(); } else onConfirm(text);
			return;
		}
		var area = dialog.querySelector('textarea');
		var label = dialog.querySelector('label');
		var whatLine = dialog.querySelector('#fxMessageWhat');
		if (!label.dataset.default) { label.dataset.default = label.textContent; area.dataset.default = area.placeholder; }
		label.textContent = (what && dialog.getAttribute('data-label-manager')) || label.dataset.default;
		area.placeholder = (what && dialog.getAttribute('data-placeholder-manager')) || area.dataset.default;
		if (whatLine) { whatLine.textContent = what || ''; whatLine.hidden = !what; }
		dialog.querySelector('h2').textContent = dialog.getAttribute('data-title-' + kind);
		dialog.querySelector('#fxMessageConfirm').textContent = dialog.getAttribute('data-confirm-' + kind);
		// Red only for a forfait; any other change confirms in the site's navy
		dialog.querySelector('#fxMessageConfirm').classList.toggle('fx-btn--primary', kind === 'declined');
		dialog.querySelector('#fxMessageConfirm').classList.toggle('fx-btn--confirm', kind !== 'declined');
		area.value = '';
		dialog.returnValue = '';
		dialog.onclose = function () {
			if (dialog.returnValue === 'confirm') onConfirm(area.value.trim());
			else if (onCancel) onCancel();
		};
		dialog.showModal();
		area.focus();
	}


	// Composition editor. A player is moved by dragging it (mouse or finger) or by tapping it then its destination:
	// an empty spot, another player (they swap places), a free area of the pitch or the bench.
	// Positions are per mille of the pitch. With a format a player only stands on one of its spots.
	function initComposition(compo) {
		var form = compo.querySelector('.fx-compo-form');
		var pitch = compo.querySelector('[data-fx-pitch]');
		var benchZone = compo.querySelector('[data-fx-bench]');
		var bench = benchZone.querySelector('.fx-bench-players');
		var benchCount = benchZone.querySelector('.fx-tab-count');
		var editButton = compo.querySelector('[data-fx-compo-edit]');
		var cancelButton = compo.querySelector('[data-fx-compo-cancel]');
		var spots = Array.prototype.slice.call(pitch.querySelectorAll('.fx-spot'));
		var SNAP = 80;
		refreshSpots();
		if (!editButton) return;
		var initial = pitch.innerHTML + '\u0000' + bench.innerHTML;
		var selected = null;
		var drag = null;

		function editing() { return compo.classList.contains('is-editing'); }
		function tokens() { return Array.prototype.slice.call(pitch.querySelectorAll('.fx-token')); }
		function position(token) { return token.dataset.x ? { x: Number(token.dataset.x), y: Number(token.dataset.y) } : null; }
		function distance(a, b) { return Math.sqrt(Math.pow(a.x - b.x, 2) + Math.pow(a.y - b.y, 2)); }
		function refreshSpots() {
			spots.forEach(function (spot) {
				var at = { x: Number(spot.dataset.x), y: Number(spot.dataset.y) };
				spot.classList.toggle('is-taken', tokens().some(function (t) { return distance(position(t), at) < 15; }));
			});
			// Players of the top half form the second team, shown with another label color
			tokens().forEach(function (t) { t.classList.toggle('is-top', Number(t.dataset.y) < 500); });
			bench.querySelectorAll('.fx-token').forEach(function (t) { t.classList.remove('is-top'); });
			if (benchCount) benchCount.textContent = bench.querySelectorAll('.fx-token').length;
		}
		function select(token) {
			if (selected) selected.classList.remove('is-selected');
			selected = token;
			if (token) token.classList.add('is-selected');
			compo.classList.toggle('has-selection', !!token);
		}
		function putAt(token, at) {
			token.dataset.x = Math.round(at.x);
			token.dataset.y = Math.round(at.y);
			token.style.left = (at.x / 10) + '%';
			token.style.top = (at.y / 10) + '%';
			if (token.parentNode !== pitch) pitch.appendChild(token);
		}
		function toBench(token) {
			delete token.dataset.x;
			delete token.dataset.y;
			token.style.left = '';
			token.style.top = '';
			bench.appendChild(token);
		}
		function pitchPoint(clientX, clientY) {
			var r = pitch.getBoundingClientRect();
			return {
				x: Math.min(980, Math.max(20, (clientX - r.left) / r.width * 1000)),
				y: Math.min(980, Math.max(20, (clientY - r.top) / r.height * 1000))
			};
		}
		function inside(element, clientX, clientY) {
			var r = element.getBoundingClientRect();
			return clientX >= r.left && clientX <= r.right && clientY >= r.top && clientY <= r.bottom;
		}
		// Moves a player: onto another player (swap), onto the pitch (snapping to a free spot nearby) or to the bench
		function move(token, target, at) {
			var from = position(token);
			if (target && target !== token) {
				var to = position(target);
				if (from) putAt(target, from); else toBench(target);
				if (to) putAt(token, to); else toBench(token);
			} else if (at) {
				// With a format, a player only stands on a spot: the free spot nearest to where it was dropped,
				// or the spot of the player there (they swap); without a format, anywhere on the pitch
				var free = spots.filter(function (spot) { return !spot.classList.contains('is-taken') || (from && distance(from, { x: Number(spot.dataset.x), y: Number(spot.dataset.y) }) < 15); });
				var near = null, best = spots.length ? Infinity : SNAP;
				free.forEach(function (spot) {
					var d = distance(at, { x: Number(spot.dataset.x), y: Number(spot.dataset.y) });
					if (d < best) { best = d; near = spot; }
				});
				if (near) putAt(token, { x: Number(near.dataset.x), y: Number(near.dataset.y) });
				else if (!spots.length) putAt(token, at);
				else {
					// No free spot: swap with the player standing nearest to that point
					var closest = null, closestDistance = Infinity;
					tokens().forEach(function (t) {
						var d = distance(position(t), at);
						if (t !== token && d < closestDistance) { closestDistance = d; closest = t; }
					});
					if (closest) { move(token, closest); return; }
				}
			} else {
				toBench(token);
			}
			refreshSpots();
		}
		function tokenAt(clientX, clientY, except) {
			return tokens().concat(Array.prototype.slice.call(bench.querySelectorAll('.fx-token'))).filter(function (t) {
				return t !== except && inside(t.querySelector('img'), clientX, clientY);
			})[0] || null;
		}

		editButton.addEventListener('click', function () {
			compo.classList.add('is-editing');
		});
		cancelButton.addEventListener('click', function () {
			var parts = initial.split('\u0000');
			pitch.innerHTML = parts[0];
			bench.innerHTML = parts[1];
			spots = Array.prototype.slice.call(pitch.querySelectorAll('.fx-spot'));
			refreshSpots();
			select(null);
			compo.classList.remove('is-editing');
		});

		// Drag with pointer events; a short move counts as a tap
		compo.addEventListener('pointerdown', function (event) {
			var token = event.target.closest('.fx-token');
			if (!editing() || !token || event.button > 0) return;
			drag = { token: token, startX: event.clientX, startY: event.clientY, moved: false };
			token.setPointerCapture(event.pointerId);
		});
		compo.addEventListener('pointermove', function (event) {
			if (!drag) return;
			var dx = event.clientX - drag.startX, dy = event.clientY - drag.startY;
			if (!drag.moved && Math.abs(dx) + Math.abs(dy) < 8) return;
			drag.moved = true;
			drag.token.classList.add('is-dragging');
			drag.token.style.transform = drag.token.dataset.x
				? 'translate(calc(-50% + ' + dx + 'px), calc(-50% + ' + dy + 'px))'
				: 'translate(' + dx + 'px, ' + dy + 'px)';
			pitch.classList.toggle('is-target', inside(pitch, event.clientX, event.clientY));
		});
		compo.addEventListener('pointerup', function (event) {
			if (!drag) return;
			var token = drag.token;
			token.classList.remove('is-dragging');
			token.style.transform = '';
			pitch.classList.remove('is-target');
			if (drag.moved) {
				var target = tokenAt(event.clientX, event.clientY, token);
				if (target) move(token, target);
				else if (inside(pitch, event.clientX, event.clientY)) move(token, null, pitchPoint(event.clientX, event.clientY));
				else move(token, null, null);
				select(null);
			} else if (selected && selected !== token) {
				// Second tap on another player: they swap places
				move(selected, token);
				select(null);
			} else {
				select(selected === token ? null : token);
			}
			drag = null;
		});
		compo.addEventListener('pointercancel', function () {
			if (!drag) return;
			drag.token.classList.remove('is-dragging');
			drag.token.style.transform = '';
			drag = null;
		});
		// Keyboard: Enter or Space selects a player, then on another player swaps them
		compo.addEventListener('keydown', function (event) {
			var token = event.target.closest && event.target.closest('.fx-token');
			if (!editing() || !token || (event.key !== 'Enter' && event.key !== ' ')) return;
			event.preventDefault();
			if (selected && selected !== token) { move(selected, token); select(null); }
			else select(selected === token ? null : token);
		});
		// Tap on a spot or a free area of the pitch, or on the bench, with a player selected
		pitch.addEventListener('click', function (event) {
			if (!editing() || !selected || event.target.closest('.fx-token')) return;
			move(selected, null, pitchPoint(event.clientX, event.clientY));
			select(null);
		});
		benchZone.addEventListener('click', function (event) {
			if (!editing() || !selected || event.target.closest('.fx-token')) return;
			move(selected, null, null);
			select(null);
		});

		form.addEventListener('submit', function () {
			var players = tokens().map(function (token) {
				return { id: Number(token.dataset.player), x: Number(token.dataset.x), y: Number(token.dataset.y) };
			});
			form.querySelector('input[name="data"]').value = JSON.stringify({ compositionId: Number(form.querySelector('input[name="id"]').value), players: players });
		});
	}

	// Session sub-menu: sticks under the site header and highlights the zone currently read
	function initJumpMenu() {
		var nav = document.querySelector('.fx-jump');
		var header = document.querySelector('.site-header');
		if (!nav) return;
		var setHeaderHeight = function () {
			if (header) document.documentElement.style.setProperty('--fx-header-h', header.getBoundingClientRect().height + 'px');
		};
		setHeaderHeight();
		window.addEventListener('resize', setHeaderHeight);
		var links = Array.prototype.slice.call(nav.querySelectorAll('a[href^="#"]'));
		var zones = links.map(function (a) { return document.getElementById(a.getAttribute('href').slice(1)); });
		var current = null;
		var clicked = null;
		links.forEach(function (a, i) {
			a.addEventListener('click', function () { clicked = i; requestAnimationFrame(update); });
		});
		// Once the reader scrolls by hand, the zone picked in the menu no longer matters
		['wheel', 'touchstart', 'keydown'].forEach(function (type) {
			window.addEventListener(type, function () { clicked = null; }, { passive: true });
		});
		var update = function () {
			var line = nav.getBoundingClientRect().bottom + 32;
			var stuck = window.scrollY > 0 && nav.getBoundingClientRect().top <= (header ? header.getBoundingClientRect().height : 0) + 1;
			nav.classList.toggle('is-stuck', stuck);
			// The zone read is the one whose top went last above the line under the menu (works on two columns too)
			var best = null, bestTop = -Infinity;
			zones.forEach(function (zone, i) {
				if (!zone) return;
				var top = zone.getBoundingClientRect().top;
				if (top <= line && top > bestTop) { best = i; bestTop = top; }
			});
			if (window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 4) {
				// At the very bottom, the last zones may never reach the line: the zone just picked in the menu wins, else the last one seen
				var last = null;
				zones.forEach(function (zone, i) { if (zone && zone.getBoundingClientRect().top < window.innerHeight) last = i; });
				if (clicked !== null && zones[clicked] && zones[clicked].getBoundingClientRect().top < window.innerHeight) best = clicked;
				else if (last !== null && zones[last].getBoundingClientRect().top > line) best = last;
			}
			// Two zones at the same height (side by side, or an empty one): the one picked in the menu wins
			if (clicked !== null && zones[clicked] && best !== null) {
				var clickedTop = zones[clicked].getBoundingClientRect().top;
				if (clickedTop <= line && clickedTop >= bestTop - 2) best = clicked;
			}
			// Before the menu sticks, the reader is still on the session header: no zone yet
			if (!stuck && clicked === null) best = null;
			if (best === current) return;
			current = best;
			links.forEach(function (a, i) { a.setAttribute('aria-current', i === best ? 'true' : 'false'); });
			if (best !== null) {
				var a = links[best];
				var left = a.offsetLeft - (nav.clientWidth - a.offsetWidth) / 2;
				nav.scrollLeft = Math.max(0, left);
			}
		};
		var ticking = false;
		window.addEventListener('scroll', function () {
			if (ticking) return;
			ticking = true;
			requestAnimationFrame(function () { ticking = false; update(); });
		}, { passive: true });
		update();
	}

	// Asks a question in the site's dialog (the browser's one if dialogs are not supported)
	function askConfirm(question, onYes) {
		var dialog = document.getElementById('fxConfirmDialog');
		if (!dialog || typeof dialog.showModal !== 'function') {
			if (window.confirm(question)) onYes();
			return;
		}
		dialog.querySelector('#fxConfirmText').textContent = question;
		dialog.returnValue = '';
		dialog.onclose = function () {
			if (dialog.returnValue === 'confirm') onYes();
		};
		dialog.showModal();
	}

	document.addEventListener('DOMContentLoaded', function () {
		// Confirmation fields (password, email): the browser shows the message under the field when they differ
		document.querySelectorAll('[data-fx-same-as]').forEach(function (copy) {
			var original = document.getElementById(copy.getAttribute('data-fx-same-as'));
			if (!original) return;
			var check = function () {
				copy.setCustomValidity(copy.value && copy.value !== original.value ? copy.getAttribute('data-fx-mismatch') : '');
			};
			copy.addEventListener('input', check);
			original.addEventListener('input', check);
		});
		// Status menu: its list stays inside the screen, shifted to the left when the chip is near the right edge
		document.querySelectorAll('details.fx-status-menu').forEach(function (menu) {
			menu.addEventListener('toggle', function () {
				var pop = menu.querySelector('.fx-status-pop');
				if (!menu.open || !pop) return;
				pop.style.left = '0px';
				var margin = 12;
				var rect = pop.getBoundingClientRect();
				var shift = 0;
				if (rect.right > document.documentElement.clientWidth - margin) shift = rect.right - (document.documentElement.clientWidth - margin);
				if (rect.left - shift < margin) shift = rect.left - margin;
				pop.style.left = (-shift) + 'px';
			});
		});
		// Phone sheets: "Plus" in the bottom bar (the site's pages) and the player's initials in the header (their own links)
		document.querySelectorAll('dialog.fx-sheet').forEach(function (sheet) {
			if (typeof sheet.showModal !== 'function') return;
			var openers = document.querySelectorAll('[aria-controls="' + sheet.id + '"]');
			openers.forEach(function (opener) {
				opener.addEventListener('click', function () {
					sheet.showModal();
					opener.setAttribute('aria-expanded', 'true');
				});
			});
			sheet.addEventListener('close', function () {
				openers.forEach(function (opener) { opener.setAttribute('aria-expanded', 'false'); });
			});
			// A click on the backdrop closes the sheet
			sheet.addEventListener('click', function (event) {
				if (event.target === sheet) sheet.close();
			});
		});

		// Status changes: Forfait asks for an optional message in the site's dialog; the other statuses are sent at once
		document.querySelectorAll('form[data-fx-status]').forEach(function (form) {
			form.addEventListener('submit', function (event) {
				var code = event.submitter ? event.submitter.value : '';
				if (form.dataset.fxConfirmed === 'true' || code !== 'DECLINED') return;
				event.preventDefault();
				askStatusMessage(code, function (text) {
					form.querySelector('input[name="userLog"]').value = text;
					form.dataset.fxConfirmed = 'true';
					// requestSubmit sends the chosen button's value along
					if (form.requestSubmit) form.requestSubmit(event.submitter); else {
						var hidden = document.createElement('input');
						hidden.type = 'hidden'; hidden.name = 'statusCode'; hidden.value = code;
						form.appendChild(hidden); form.submit();
					}
				});
			});
		});

		// Status select of the managers and of the team pages: same rule
		document.querySelectorAll('select[data-fx-status-select]').forEach(function (select) {
			var previous = select.value;
			select.addEventListener('change', function () {
				var form = select.form;
				var log = form.querySelector('input[name="userLog"]');
				// A manager may leave a comment with any status he gives
				if (select.getAttribute('data-fx-status-select') === 'manager') {
					var what = select.getAttribute('data-fx-player') + ' : ' + select.options[select.selectedIndex].text;
					askStatusMessage(select.value, function (text) {
						if (log) log.value = text;
						form.submit();
					}, function () {
						select.value = previous;
					}, what);
					return;
				}
				if (select.value !== 'DECLINED') {
					if (log) log.value = '';
					form.submit();
					return;
				}
				askStatusMessage(select.value, function (text) {
					if (log) log.value = text;
					form.submit();
				}, function () {
					select.value = previous;
				});
			});
		});
		// A form or a submit button marked data-fx-confirm asks in the site's dialog before being sent
		document.addEventListener('submit', function (event) {
			var form = event.target;
			var submitter = event.submitter;
			var question = (submitter && submitter.getAttribute('data-fx-confirm')) || form.getAttribute('data-fx-confirm');
			if (!question || form.dataset.fxConfirmed === 'true') return;
			event.preventDefault();
			var send = function () {
				form.dataset.fxConfirmed = 'true';
				if (form.requestSubmit && submitter) form.requestSubmit(submitter); else form.submit();
			};
			askConfirm(question, send);
		});
		// Same for a link (a deletion done through a plain link)
		document.addEventListener('click', function (event) {
			var link = event.target.closest && event.target.closest('a[data-fx-confirm]');
			if (!link || event.button !== 0 || event.ctrlKey || event.metaKey) return;
			event.preventDefault();
			askConfirm(link.getAttribute('data-fx-confirm'), function () {
				location.href = link.href;
			});
		});

		initJumpMenu();

		document.querySelectorAll('[data-fx-compo]').forEach(initComposition);

		// A composition just created opens at once for editing (#edit-compo-ID)
		var editMatch = /^#edit-compo-(\d+)$/.exec(location.hash);
		if (editMatch) {
			var newCompo = document.getElementById('compo-' + editMatch[1]);
			var newEdit = newCompo && newCompo.querySelector('[data-fx-compo-edit]');
			if (newEdit) {
				newEdit.click();
				newCompo.scrollIntoView({ block: 'start' });
			}
			if (history.replaceState) history.replaceState(null, '', '#compo-' + editMatch[1]);
		}

		// Participants tabs: show only the players with the chosen status
		document.querySelectorAll('[data-fx-participants]').forEach(function (zone) {
			var list = zone.querySelector('.fx-players');
			var tabs = zone.querySelectorAll('.fx-tab');
			tabs.forEach(function (tab) {
				tab.addEventListener('click', function () {
					var filter = tab.getAttribute('data-filter');
					tabs.forEach(function (other) {
						other.setAttribute('aria-selected', other === tab ? 'true' : 'false');
					});
					list.setAttribute('data-filter', filter);
					list.querySelectorAll('[data-status]').forEach(function (item) {
						var statuses = item.getAttribute('data-status').split(' ');
						item.hidden = filter !== 'ALL' && statuses.indexOf(filter) < 0;
					});
				});
			});
		});
	});
})();
