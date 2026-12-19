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
	// Team A is the bottom half, team B the top half. An official match (data-single-team) keeps everyone on team A.
	function initComposition(compo) {
		var form = compo.querySelector('.fx-compo-form');
		var pitch = compo.querySelector('[data-fx-pitch]');
		var benchZone = compo.querySelector('[data-fx-bench]');
		var bench = benchZone.querySelector('.fx-bench-players');
		var benchCount = benchZone.querySelector('.fx-tab-count');
		var editButton = compo.querySelector('[data-fx-compo-edit]');
		var cancelButton = compo.querySelector('[data-fx-compo-cancel]');
		var teamAInput = form.querySelector('input[name="teamAName"]');
		var teamBInput = form.querySelector('input[name="teamBName"]');
		var spots = Array.prototype.slice.call(pitch.querySelectorAll('.fx-spot'));
		var SNAP = 80;
		var singleTeam = compo.getAttribute('data-single-team') === 'true';
		refreshSpots();
		if (!editButton) return;
		var initial = pitch.innerHTML + '\u0000' + bench.innerHTML;
		var initialNames = [teamAInput ? teamAInput.value : '', teamBInput ? teamBInput.value : ''];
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
			// Team B (the top half) wears the amber label; team A keeps the dark one. An official match is all team A.
			tokens().forEach(function (t) {
				t.dataset.team = teamOf(position(t));
				t.classList.toggle('is-top', t.dataset.team === 'b');
			});
			bench.querySelectorAll('.fx-token').forEach(function (t) { t.classList.remove('is-top'); delete t.dataset.team; });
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
			var point = {
				x: Math.min(980, Math.max(20, (clientX - r.left) / r.width * 1000)),
				y: Math.min(980, Math.max(20, (clientY - r.top) / r.height * 1000))
			};
			// Official match: the top half is the opponent, so our players stay on the bottom half
			if (singleTeam) point.y = Math.max(520, point.y);
			return point;
		}
		// Team of a point: the spot it stands on, otherwise the half of the pitch. Team A is the bottom half.
		function teamOf(at) {
			if (singleTeam) return 'a';
			var spot = null, best = 15;
			spots.forEach(function (s) {
				var d = distance(at, { x: Number(s.dataset.x), y: Number(s.dataset.y) });
				if (d < best) { best = d; spot = s; }
			});
			if (spot) return spot.dataset.team === '1' ? 'b' : 'a';
			return at.y < 500 ? 'b' : 'a';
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
			if (teamAInput) teamAInput.value = initialNames[0];
			if (teamBInput) teamBInput.value = initialNames[1];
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
				return { id: Number(token.dataset.player), x: Number(token.dataset.x), y: Number(token.dataset.y), teamA: token.dataset.team !== 'b' };
			});
			form.querySelector('input[name="data"]').value = JSON.stringify({ compositionId: Number(form.querySelector('input[name="id"]').value), players: players });
		});
	}

	// Scoresheet editor. A player moves by dragging it onto the other team or off the sheet,
	// or by tapping it then the destination. + and − add or remove a goal or a point.
	function initSheet(sheet) {
		var form = sheet.querySelector('.fx-sheet-form');
		var body = sheet.querySelector('.fx-sheet-body');
		var editButton = sheet.querySelector('[data-fx-sheet-edit]');
		var cancelButton = sheet.querySelector('[data-fx-sheet-cancel]');
		if (!form || !body || !editButton) return;
		var initial = body.innerHTML;
		var selected = null;
		var drag = null;

		function editing() { return sheet.classList.contains('is-editing'); }
		function zones() { return Array.prototype.slice.call(sheet.querySelectorAll('[data-fx-zone]')); }
		function refreshEmpty() {
			zones().forEach(function (zone) {
				zone.classList.toggle('is-empty', !zone.querySelector('.fx-sheet-player'));
			});
			var bench = sheet.querySelector('.fx-sheet-bench');
			var benchZone = bench && bench.querySelector('[data-fx-zone]');
			if (bench && benchZone) {
				var count = benchZone.querySelectorAll('.fx-sheet-player').length;
				bench.classList.toggle('is-empty', count === 0);
				var badge = bench.querySelector('.fx-tab-count');
				if (badge) badge.textContent = count;
			}
		}
		function refreshTotals() {
			var totals = { a: 0, b: 0 };
			['a', 'b'].forEach(function (side) {
				var zone = sheet.querySelector('[data-fx-zone="' + side + '"]');
				if (zone) zone.querySelectorAll('.fx-sheet-player').forEach(function (row) { totals[side] += Number(row.dataset.score) || 0; });
				var extra = sheet.querySelector('[data-fx-unattributed="' + side + '"]');
				totals[side] += extra ? (Number(extra.dataset.score) || 0) : 0;
			});
			sheet.querySelectorAll('[data-fx-total]').forEach(function (el) { el.textContent = totals[el.getAttribute('data-fx-total')]; });
			var teamA = sheet.querySelector('.fx-sheet-team--a');
			var teamB = sheet.querySelector('.fx-sheet-team--b');
			if (teamA && teamB) {
				teamA.classList.toggle('is-ahead', totals.a > totals.b);
				teamA.classList.toggle('is-behind', totals.a < totals.b);
				teamB.classList.toggle('is-ahead', totals.b > totals.a);
				teamB.classList.toggle('is-behind', totals.b < totals.a);
			}
		}
		function setScore(anchor, value) {
			var n = Math.max(0, Math.min(99, value));
			var box = anchor.closest('.fx-sheet-player') || anchor.closest('.fx-sheet-team-actions');
			if (!box) return;
			var store = box.querySelector('[data-fx-unattributed]') || box;
			store.dataset.score = String(n);
			box.querySelectorAll('[data-fx-score]').forEach(function (el) { el.textContent = String(n); });
			box.classList.toggle('is-scored', n > 0);
			var badge = box.classList.contains('fx-sheet-player') ? box.querySelector('.fx-sheet-points') : null;
			if (badge) badge.hidden = n === 0;
			refreshTotals();
		}
		function select(row) {
			if (selected) selected.classList.remove('is-selected');
			selected = row;
			if (row) row.classList.add('is-selected');
		}
		function moveRow(row, zone) {
			if (!zone || row.parentNode === zone) return;
			zone.appendChild(row);
			refreshEmpty();
			refreshTotals();
		}
		function zoneAt(x, y, except) {
			if (except) except.style.pointerEvents = 'none';
			var under = document.elementFromPoint(x, y);
			if (except) except.style.pointerEvents = '';
			return under && under.closest ? under.closest('[data-fx-zone]') : null;
		}

		editButton.addEventListener('click', function () { sheet.classList.add('is-editing'); });
		cancelButton.addEventListener('click', function () {
			body.innerHTML = initial;
			select(null);
			sheet.classList.remove('is-editing');
			refreshEmpty();
			refreshTotals();
		});
		sheet.addEventListener('click', function (event) {
			if (!editing()) return;
			var button = event.target.closest('[data-fx-minus], [data-fx-plus]');
			if (!button) return;
			var box = button.closest('.fx-sheet-player') || button.closest('.fx-sheet-team-actions');
			var store = box && (box.querySelector('[data-fx-unattributed]') || box);
			if (!store) return;
			setScore(button, (Number(store.dataset.score) || 0) + (button.hasAttribute('data-fx-plus') ? 1 : -1));
		});
		sheet.addEventListener('pointerdown', function (event) {
			var row = event.target.closest('.fx-sheet-player');
			if (!editing() || !row || event.button > 0 || event.target.closest('button')) return;
			drag = { row: row, startX: event.clientX, startY: event.clientY, moved: false };
			row.setPointerCapture(event.pointerId);
		});
		sheet.addEventListener('pointermove', function (event) {
			if (!drag) return;
			var dx = event.clientX - drag.startX, dy = event.clientY - drag.startY;
			if (!drag.moved && Math.abs(dx) + Math.abs(dy) < 8) return;
			drag.moved = true;
			drag.row.classList.add('is-dragging');
			drag.row.style.transform = 'translate(' + dx + 'px, ' + dy + 'px)';
			zones().forEach(function (zone) { zone.classList.remove('is-target'); });
			var zone = zoneAt(event.clientX, event.clientY, drag.row);
			if (zone) zone.classList.add('is-target');
		});
		sheet.addEventListener('pointerup', function (event) {
			if (!drag) return;
			var row = drag.row;
			row.classList.remove('is-dragging');
			row.style.transform = '';
			zones().forEach(function (zone) { zone.classList.remove('is-target'); });
			if (drag.moved) {
				moveRow(row, zoneAt(event.clientX, event.clientY, row));
				select(null);
			} else if (selected && selected !== row) {
				moveRow(selected, row.parentNode);
				select(null);
			} else {
				select(selected === row ? null : row);
			}
			drag = null;
		});
		sheet.addEventListener('pointercancel', function () {
			if (!drag) return;
			drag.row.classList.remove('is-dragging');
			drag.row.style.transform = '';
			zones().forEach(function (zone) { zone.classList.remove('is-target'); });
			drag = null;
		});
		body.addEventListener('click', function (event) {
			if (!editing() || !selected || event.target.closest('.fx-sheet-player') || event.target.closest('button')) return;
			var zone = event.target.closest('[data-fx-zone]');
			if (!zone) return;
			moveRow(selected, zone);
			select(null);
		});
		form.addEventListener('submit', function () {
			var players = Array.prototype.slice.call(sheet.querySelectorAll('.fx-sheet-player')).map(function (row) {
				var zone = row.closest('[data-fx-zone]');
				return { id: Number(row.dataset.player), team: zone ? zone.getAttribute('data-fx-zone') : 'none', score: Number(row.dataset.score) || 0 };
			});
			var unattributed = { a: 0, b: 0 };
			sheet.querySelectorAll('[data-fx-unattributed]').forEach(function (el) {
				unattributed[el.getAttribute('data-fx-unattributed')] = Number(el.dataset.score) || 0;
			});
			form.querySelector('input[name="data"]').value = JSON.stringify({ players: players, unattributed: unattributed });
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

	// Weather of a session: Open-Meteo forecast at the playground for the start hour (sky, temperature, day range, wind)
	var WEATHER_ICONS = {
		sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
		moon: '<path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/>',
		cloudSun: '<path d="M12 2v2M4.93 4.93l1.41 1.41M20 12h2M19.07 4.93l-1.41 1.41"/><path d="M15.95 12.65a4 4 0 0 0-5.93-4.13"/><path d="M13 22H7a5 5 0 1 1 4.9-6H13a3 3 0 0 1 0 6Z"/>',
		cloudMoon: '<path d="M13 16a3 3 0 1 1 0 6H7a5 5 0 1 1 4.9-6Z"/><path d="M10.1 9A6 6 0 0 1 16 4a4 4 0 0 0 6 6 6 6 0 0 1-3 5.2"/>',
		cloud: '<path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/>',
		fog: '<path d="M4 14.9A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.24"/><path d="M16 17H7M17 21H9"/>',
		drizzle: '<path d="M4 14.9A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.24"/><path d="M8 19v1M8 14v1M16 19v1M16 14v1M12 21v1M12 16v1"/>',
		rain: '<path d="M4 14.9A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.24"/><path d="M16 14v6M8 14v6M12 16v6"/>',
		snow: '<path d="M4 14.9A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.24"/><path d="M8 15h.01M8 19h.01M12 17h.01M12 21h.01M16 15h.01M16 19h.01"/>',
		storm: '<path d="M6 16.33A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 .5 8.97"/><path d="m13 12-3 5h4l-3 5"/>',
		wind: '<path d="M17.7 7.7a2.5 2.5 0 1 1 1.8 4.3H2M9.6 4.6A2 2 0 1 1 11 8H2M12.6 19.4A2 2 0 1 0 14 16H2"/>',
		up: '<path d="M12 19V5M5 12l7-7 7 7"/>',
		down: '<path d="M12 5v14M19 12l-7 7-7-7"/>',
		arrow: '<path d="M12 19V5M5 12l7-7 7 7"/>'
	};

	function weatherSvg(name, size, cls) {
		return '<svg class="' + (cls || '') + '" viewBox="0 0 24 24" width="' + size + '" height="' + size + '" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + WEATHER_ICONS[name] + '</svg>';
	}

	// WMO weather code: its label and its icon (by day and by night)
	function weatherKind(code, isDay) {
		if (code === 0) return { label: 'clear', icon: isDay ? 'sun' : 'moon', tone: isDay ? 'sun' : 'night' };
		if (code <= 2) return { label: 'partly', icon: isDay ? 'cloudSun' : 'cloudMoon', tone: isDay ? 'sun' : 'night' };
		if (code === 3) return { label: 'cloudy', icon: 'cloud', tone: 'cloud' };
		if (code === 45 || code === 48) return { label: 'fog', icon: 'fog', tone: 'cloud' };
		if (code >= 51 && code <= 57) return { label: 'drizzle', icon: 'drizzle', tone: 'rain' };
		if (code >= 61 && code <= 67) return { label: 'rain', icon: 'rain', tone: 'rain' };
		if ((code >= 71 && code <= 77) || code === 85 || code === 86) return { label: 'snow', icon: 'snow', tone: 'snow' };
		if (code >= 80 && code <= 82) return { label: 'showers', icon: 'rain', tone: 'rain' };
		if (code >= 95) return { label: 'storm', icon: 'storm', tone: 'rain' };
		return { label: 'cloudy', icon: 'cloud', tone: 'cloud' };
	}

	function initWeather(box) {
		var labels = JSON.parse(box.getAttribute('data-labels'));
		var day = box.getAttribute('data-day');
		var hour = day + 'T' + box.getAttribute('data-hour') + ':00';
		var url = 'https://api.open-meteo.com/v1/forecast?latitude=' + encodeURIComponent(box.getAttribute('data-lat')) +
			'&longitude=' + encodeURIComponent(box.getAttribute('data-lng')) +
			'&hourly=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m,is_day' +
			'&daily=temperature_2m_max,temperature_2m_min&wind_speed_unit=kmh&timezone=auto' +
			'&start_date=' + day + '&end_date=' + day;
		var wait = box.querySelector('.fx-weather-wait');
		var fail = function () {
			var panel = box.closest('.forecast-panel');
			if (panel) panel.remove();
			else box.remove();
		};
		fetch(url).then(function (r) { return r.ok ? r.json() : Promise.reject(); }).then(function (data) {
			var i = data.hourly.time.indexOf(hour);
			if (i < 0) return fail();
			var h = data.hourly;
			var kind = weatherKind(h.weather_code[i], h.is_day[i] === 1);
			var dirs = labels.dirs.split(',');
			var from = h.wind_direction_10m[i];
			var dir = dirs[Math.round(from / 45) % 8];
			var round = function (v) { return Math.round(v); };
			var html =
				'<div class="fx-weather-now">' +
				'<span class="fx-weather-sky fx-weather-sky--' + kind.tone + '">' + weatherSvg(kind.icon, 48) + '</span>' +
				'<div><strong class="fx-weather-temp">' + round(h.temperature_2m[i]) + '°C</strong>' +
				'<span class="fx-weather-desc">' + labels[kind.label] + '</span></div>' +
				'</div>' +
				'<p class="fx-weather-range">' +
				'<span class="is-max" title="' + labels.max + '">' + weatherSvg('up', 14) + round(data.daily.temperature_2m_max[0]) + '°</span>' +
				'<span class="is-min" title="' + labels.min + '">' + weatherSvg('down', 14) + round(data.daily.temperature_2m_min[0]) + '°</span>' +
				'</p>' +
				'<div class="fx-weather-wind">' +
				'<span class="fx-weather-wind-icon">' + weatherSvg('wind', 20) + '</span>' +
				'<span><strong>' + round(h.wind_speed_10m[i]) + ' km/h ' + dir + '</strong>' +
				'<small>' + labels.gusts.replace('{0}', round(h.wind_gusts_10m[i])) + '</small></span>' +
				// The arrow points where the wind blows to
				'<span class="fx-weather-compass" title="' + dir + '"><span style="transform: rotate(' + ((from + 180) % 360) + 'deg)">' + weatherSvg('arrow', 22) + '</span></span>' +
				'</div>';
			if (wait) wait.remove();
			box.insertAdjacentHTML('beforeend', html);
		}).catch(fail);
	}

	// Type a login, a first name or a last name, then open that player (their stats, or their profile)
	function initPlayerSearch(box) {
		var input = box.querySelector('.fx-player-search-input');
		var list = box.querySelector('.fx-player-search-list');
		var searchUrl = box.getAttribute('data-search-url');
		var openUrl = box.getAttribute('data-open-url');
		var emptyLabel = box.getAttribute('data-empty');
		var timer = null;
		var request = 0;
		var active = -1;

		function closeList() {
			list.hidden = true;
			list.innerHTML = '';
			input.setAttribute('aria-expanded', 'false');
			input.removeAttribute('aria-activedescendant');
			active = -1;
		}

		function setActive(index, scroll) {
			var options = list.querySelectorAll('[role="option"]');
			if (!options.length) return;
			if (index < 0) index = options.length - 1;
			if (index >= options.length) index = 0;
			active = index;
			options.forEach(function (option, i) {
				option.classList.toggle('is-active', i === active);
			});
			input.setAttribute('aria-activedescendant', options[active].id);
			if (scroll) options[active].scrollIntoView({ block: 'nearest' });
		}

		function openPlayer(id) {
			window.location = openUrl + '/' + id;
		}

		function render(players) {
			list.innerHTML = '';
			active = -1;
			input.removeAttribute('aria-activedescendant');
			if (!players.length) {
				var empty = document.createElement('li');
				empty.className = 'fx-player-search-empty';
				empty.textContent = emptyLabel;
				list.appendChild(empty);
			} else {
				players.forEach(function (player, i) {
					var item = document.createElement('li');
					var name = [player.firstName, player.lastName].filter(Boolean).join(' ');
					var login = document.createElement('strong');
					item.id = list.id + 'Opt' + i;
					item.setAttribute('role', 'option');
					item.setAttribute('data-id', player.id);
					item.setAttribute('aria-label', name ? player.username + ', ' + name : player.username);
					login.textContent = player.username;
					item.appendChild(login);
					if (name) {
						var extra = document.createElement('span');
						extra.textContent = name;
						item.appendChild(extra);
					}
					item.addEventListener('mouseenter', function () { setActive(i, false); });
					// mousedown keeps the field focused, so blur does not close the list before the choice
					item.addEventListener('mousedown', function (event) {
						event.preventDefault();
						openPlayer(player.id);
					});
					list.appendChild(item);
				});
			}
			list.hidden = false;
			input.setAttribute('aria-expanded', 'true');
		}

		input.addEventListener('input', function () {
			window.clearTimeout(timer);
			var q = input.value.trim();
			if (q.length < 2) {
				closeList();
				return;
			}
			timer = window.setTimeout(function () {
				var ticket = ++request;
				var url = searchUrl + (searchUrl.indexOf('?') >= 0 ? '&' : '?') + 'q=' + encodeURIComponent(q);
				fetch(url, { headers: { 'Accept': 'application/json' } })
					.then(function (r) { return r.ok ? r.json() : Promise.reject(); })
					.then(function (players) { if (ticket === request) render(players); })
					.catch(function () { if (ticket === request) closeList(); });
			}, 200);
		});

		input.addEventListener('keydown', function (event) {
			if (list.hidden) return;
			if (event.key === 'ArrowDown') {
				event.preventDefault();
				setActive(active + 1, true);
			} else if (event.key === 'ArrowUp') {
				event.preventDefault();
				setActive(active - 1, true);
			} else if (event.key === 'Escape') {
				closeList();
			} else if (event.key === 'Enter') {
				var options = list.querySelectorAll('[role="option"]');
				var chosen = active >= 0 ? options[active] : (options.length === 1 ? options[0] : null);
				if (chosen) {
					event.preventDefault();
					openPlayer(chosen.getAttribute('data-id'));
				}
			}
		});

		input.addEventListener('blur', function () { window.setTimeout(closeList, 150); });
	}

	// Phone: the browser draws the open <select> with its own large type. A list we control can use a smaller one.
	function initGroupPicker(form) {
		var select = form.querySelector('select');
		var label = form.querySelector('label');
		if (!select || form.classList.contains('is-custom')) return;

		var button = document.createElement('button');
		var list = document.createElement('ul');
		var active = -1;
		button.type = 'button';
		button.className = 'fx-group-picker-btn';
		button.id = (select.id || 'fxSelect') + 'Picker';
		button.setAttribute('aria-haspopup', 'listbox');
		button.setAttribute('aria-expanded', 'false');
		button.innerHTML = '<span></span>';
		list.className = 'fx-group-picker-list';
		list.id = button.id + 'List';
		list.setAttribute('role', 'listbox');
		list.hidden = true;
		button.setAttribute('aria-controls', list.id);
		if (label) {
			if (!select.id) select.id = button.id + 'Select';
			label.setAttribute('for', button.id);
		}

		function selectedOption() {
			return select.options[select.selectedIndex] || select.options[0];
		}

		function syncButton() {
			var option = selectedOption();
			button.querySelector('span').textContent = option ? option.text.trim() : '';
		}

		function options() {
			return list.querySelectorAll('[role="option"]');
		}

		function setActive(index, scroll) {
			var items = options();
			if (!items.length) return;
			if (index < 0) index = items.length - 1;
			if (index >= items.length) index = 0;
			active = index;
			items.forEach(function (item, i) {
				item.classList.toggle('is-active', i === active);
			});
			button.setAttribute('aria-activedescendant', items[active].id);
			if (scroll) items[active].scrollIntoView({ block: 'nearest' });
		}

		function closeList() {
			list.hidden = true;
			button.setAttribute('aria-expanded', 'false');
			button.removeAttribute('aria-activedescendant');
			active = -1;
		}

		function fillList() {
			if (list.childElementCount) return;
			Array.prototype.forEach.call(select.options, function (option, i) {
				var item = document.createElement('li');
				item.id = list.id + 'Opt' + i;
				item.setAttribute('role', 'option');
				item.setAttribute('aria-selected', option.selected ? 'true' : 'false');
				item.textContent = option.text.trim();
				item.addEventListener('click', function () { choose(i); });
				list.appendChild(item);
			});
		}

		function openList() {
			fillList();
			list.hidden = false;
			button.setAttribute('aria-expanded', 'true');
			var items = options();
			var current = 0;
			items.forEach(function (item, i) {
				if (item.getAttribute('aria-selected') === 'true') current = i;
			});
			setActive(current, true);
		}

		function choose(index) {
			var option = select.options[index];
			if (!option) return;
			closeList();
			if (select.selectedIndex === index) return;
			select.selectedIndex = index;
			syncButton();
			if (select.form) select.form.submit();
		}

		button.addEventListener('click', function () {
			if (list.hidden) openList();
			else closeList();
		});
		button.addEventListener('keydown', function (event) {
			if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
				event.preventDefault();
				if (list.hidden) openList();
				else setActive(active + (event.key === 'ArrowDown' ? 1 : -1), true);
			} else if (event.key === 'Enter' || event.key === ' ') {
				event.preventDefault();
				if (list.hidden) openList();
				else if (active >= 0) choose(active);
			} else if (event.key === 'Escape') {
				closeList();
			}
		});
		document.addEventListener('click', function (event) {
			if (!form.contains(event.target)) closeList();
		});

		form.classList.add('is-custom');
		select.setAttribute('tabindex', '-1');
		select.setAttribute('aria-hidden', 'true');
		form.appendChild(button);
		form.appendChild(list);
		syncButton();
	}

	function restoreGroupPicker(form) {
		var select = form.querySelector('select');
		var label = form.querySelector('label');
		var button = form.querySelector('.fx-group-picker-btn');
		var list = form.querySelector('.fx-group-picker-list');
		if (button) button.remove();
		if (list) list.remove();
		form.classList.remove('is-custom');
		if (select) {
			select.removeAttribute('tabindex');
			select.removeAttribute('aria-hidden');
			if (label && select.id) label.setAttribute('for', select.id);
		}
	}

	function syncGroupPickers() {
		var phone = window.matchMedia('(max-width: 759px)').matches;
		document.querySelectorAll('.fx-group-filter').forEach(function (form) {
			if (phone) initGroupPicker(form);
			else if (form.classList.contains('is-custom')) restoreGroupPicker(form);
		});
	}

	document.addEventListener('DOMContentLoaded', function () {
		syncGroupPickers();
		var groupPhone = window.matchMedia('(max-width: 759px)');
		if (groupPhone.addEventListener) groupPhone.addEventListener('change', syncGroupPickers);
		document.querySelectorAll('.fx-player-search').forEach(initPlayerSearch);
		document.querySelectorAll('.fx-weather[data-lat]').forEach(initWeather);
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
			// Open, the chip does not fold it again: a status, Escape or a click outside closes it
			menu.querySelector('summary').addEventListener('click', function (event) {
				if (menu.open) event.preventDefault();
			});
		});
		// While a status menu is open, the page around it does not react: a click there only closes the menu
		document.addEventListener('click', function (event) {
			var open = document.querySelector('details.fx-status-menu[open]');
			if (!open || open.contains(event.target) || event.target.closest('dialog[open]')) return;
			event.preventDefault();
			event.stopPropagation();
			open.open = false;
		}, true);
		document.addEventListener('keydown', function (event) {
			if (event.key !== 'Escape') return;
			var open = document.querySelector('details.fx-status-menu[open]');
			if (!open) return;
			open.open = false;
			open.querySelector('summary').focus();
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
				// The status bubble gives way to the dialog (no double veil, and its outside-click guard stays out of the way)
				var menu = form.closest('details.fx-status-menu');
				if (menu) menu.open = false;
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
		document.querySelectorAll('[data-fx-sheet]').forEach(initSheet);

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

		// A scoresheet just created opens at once for editing (#edit-sheet-ID)
		var sheetEdit = /^#edit-sheet-(\d+)$/.exec(location.hash);
		if (sheetEdit) {
			var newSheet = document.getElementById('fx-sheet-' + sheetEdit[1]);
			var sheetButton = newSheet && newSheet.querySelector('[data-fx-sheet-edit]');
			if (sheetButton) {
				sheetButton.click();
				newSheet.scrollIntoView({ block: 'start' });
			}
			if (history.replaceState) history.replaceState(null, '', '#fx-sheet-' + sheetEdit[1]);
		}

		// Session zones whose title shows or hides the details (former toggleDisplay headers): a chevron that follows
		// the state, and the title works from the keyboard like a button
		document.querySelectorAll('.sessionZoneHeader[onclick*="DetailedZone"]').forEach(function (header) {
			var match = /toggleDisplay\('([^']*DetailedZone)'\)/.exec(header.getAttribute('onclick'));
			var detailed = match && document.getElementById(match[1]);
			if (!detailed) return;
			header.insertAdjacentHTML('beforeend', '<svg class="fx-chevron fx-zone-chevron" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg>');
			header.classList.add('fx-zone-toggle');
			header.setAttribute('role', 'button');
			header.setAttribute('tabindex', '0');
			header.setAttribute('aria-controls', detailed.id);
			var sync = function () { header.setAttribute('aria-expanded', detailed.style.display === 'none' ? 'false' : 'true'); };
			sync();
			header.addEventListener('click', function () { setTimeout(sync, 0); });
			header.addEventListener('keydown', function (event) {
				if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); header.click(); }
			});
		});

		// Cards marked data-fx-fold (my status, tasks, participants, compositions): a chevron button at the top right folds
		// the card down to its title; a click on the title itself does the same, except on the links and buttons it holds.
		// data-fx-fold may name the title element (default: the card's .fx-section-head).
		document.querySelectorAll('[data-fx-fold]').forEach(function (card) {
			var head = card.querySelector(card.getAttribute('data-fx-fold') || '.fx-section-head');
			if (!head) return;
			var title = (head.querySelector('h2, [id]') || head).textContent.trim();
			head.classList.add('fx-fold-head');
			head.insertAdjacentHTML('beforeend', '<button type="button" class="fx-fold-btn" aria-expanded="true"><svg class="fx-chevron" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg></button>');
			var button = head.lastElementChild;
			button.setAttribute('aria-label', title);
			var toggle = function () {
				var folded = card.classList.toggle('is-folded');
				button.setAttribute('aria-expanded', folded ? 'false' : 'true');
			};
			button.addEventListener('click', function (event) { event.stopPropagation(); toggle(); });
			head.addEventListener('click', function (event) {
				if (event.target.closest('a, button, input, select, textarea, label, summary, details, form')) return;
				toggle();
			});
		});

		// A fold marked data-fx-remember keeps, in this browser, whether it was left open or closed
		document.querySelectorAll('details[data-fx-remember]').forEach(function (fold) {
			var key = 'fx-fold-' + fold.getAttribute('data-fx-remember');
			try {
				var saved = localStorage.getItem(key);
				if (saved !== null) fold.open = saved === 'open';
				fold.addEventListener('toggle', function () { localStorage.setItem(key, fold.open ? 'open' : 'closed'); });
			} catch (e) { /* storage refused: the fold just starts open */ }
		});

		// "Tous": the players who have not answered yet are folded behind a button
		document.querySelectorAll('[data-fx-requested-toggle]').forEach(function (button) {
			button.addEventListener('click', function () {
				var list = button.closest('.fx-players');
				var shown = list.classList.toggle('is-showing-requested');
				button.setAttribute('aria-expanded', shown ? 'true' : 'false');
				button.querySelector('[data-label]').textContent = button.getAttribute(shown ? 'data-hide' : 'data-show');
			});
		});

		// Participants from tablets up: each row shows the history, the status and the last update, nothing to unfold;
		// phones keep the folds, lighter. A manager's status select exists in both places: only the visible one is sent.
		var wideList = window.matchMedia('(min-width: 760px)');
		var spreadPlayers = function () {
			var wide = wideList.matches;
			document.querySelectorAll('.fx-players').forEach(function (list) {
				list.classList.toggle('is-expanded', wide);
				if (wide) list.querySelectorAll('details.fx-player[open]').forEach(function (player) { player.open = false; });
				list.querySelectorAll('.fx-player-state select').forEach(function (select) { select.disabled = !wide; });
				list.querySelectorAll('.fx-player-details select').forEach(function (select) { select.disabled = wide; });
			});
		};
		spreadPlayers();
		if (wideList.addEventListener) wideList.addEventListener('change', spreadPlayers);
		// Spread out, a click on a row does not unfold it (the name, the tick box and the status select still work)
		document.addEventListener('click', function (event) {
			var summary = event.target.closest && event.target.closest('.fx-players.is-expanded details.fx-player > summary');
			if (summary && !event.target.closest('input, a, button, select, label')) event.preventDefault();
		});

		// Session lists: hide the past or the canceled sessions, and keep the choice in a cookie for a year
		document.querySelectorAll('[data-fx-hide]').forEach(function (button) {
			button.addEventListener('click', function () {
				var kind = button.getAttribute('data-fx-hide');
				var hide = button.getAttribute('aria-checked') === 'true'; // the switch was on (shown): it now hides
				button.setAttribute('aria-checked', hide ? 'false' : 'true');
				button.closest('.fx-session-list').classList.toggle('hide-' + kind, hide);
				document.cookie = 'fx-hide-' + kind + '=' + (hide ? '1' : '0') + '; path=/; max-age=31536000; SameSite=Lax';
			});
		});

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
