// Shared site behaviour: sheets, status dialogs, player search, group filters and playground maps.

// Globals used by inline handlers in the GSP pages (session zones, duplication form, home page).
function toggleDisplay(id) {
	var doc = document.getElementById(id);
	if (!doc) return;
	if (doc.style.display == 'block') {
		doc.style.display = 'none';
	} else {
		doc.style.display = 'block';
	}
}

function detectBadBrowser() {
	var ua = navigator.userAgent.toLowerCase();
	return ua.indexOf('msie') > -1;
}

/*
 * Draws playgrounds on an OpenLayers map.
 *
 * places: [{name, address, url, lon, lat}]. Texts are put into the popup as text, never as HTML.
 * options.zoom: zoom used when there is a single place (default 15).
 * options.openPopup: open the popup of the first place on load.
 */
function flexyPlaygroundMap(targetId, places, options) {
	options = options || {};
	var target = document.getElementById(targetId);
	if (!target || typeof ol === 'undefined') {
		return null;
	}

	var popup = document.createElement('div');
	popup.className = 'ol-popup';
	var closer = document.createElement('a');
	closer.href = '#';
	closer.className = 'ol-popup-closer';
	closer.setAttribute('aria-label', 'Close');
	var content = document.createElement('div');
	popup.appendChild(closer);
	popup.appendChild(content);

	var features = places.map(function (place) {
		var feature = new ol.Feature({
			geometry: new ol.geom.Point(ol.proj.fromLonLat([place.lon, place.lat]))
		});
		feature.set('place', place);
		return feature;
	});
	var source = new ol.source.Vector({ features: features });

	var map = new ol.Map({
		target: target,
		layers: [
			// OpenStreetMap "Humanitarian" style (hosted by OpenStreetMap France): softer than the default one, free and without key
			new ol.layer.Tile({ source: new ol.source.XYZ({
				url: 'https://{a-c}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png',
				maxZoom: 19,
				attributions: '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors, style <a href="https://www.hotosm.org/">HOT</a> hosted by <a href="https://openstreetmap.fr/">OSM France</a>'
			}) }),
			new ol.layer.Vector({
				source: source,
				style: new ol.style.Style({
					image: new ol.style.Circle({
						radius: 8,
						fill: new ol.style.Fill({ color: '#1d4ed8' }),
						stroke: new ol.style.Stroke({ color: '#ffffff', width: 3 })
					})
				})
			})
		],
		view: new ol.View({
			center: ol.proj.fromLonLat([2.986875, 47.068327]),
			zoom: 6
		})
	});

	var overlay = new ol.Overlay({
		element: popup,
		autoPan: true,
		autoPanAnimation: { duration: 250 }
	});
	map.addOverlay(overlay);

	function showPopup(feature) {
		var place = feature.get('place');
		while (content.firstChild) {
			content.removeChild(content.firstChild);
		}
		var title = document.createElement(place.url ? 'a' : 'strong');
		title.className = 'ol-popup-title';
		title.textContent = place.name;
		if (place.url) {
			title.href = place.url;
		}
		content.appendChild(title);
		if (place.address) {
			var address = document.createElement('div');
			address.textContent = place.address;
			content.appendChild(address);
		}
		overlay.setPosition(feature.getGeometry().getCoordinates());
	}

	function hidePopup() {
		overlay.setPosition(undefined);
		closer.blur();
	}

	closer.addEventListener('click', function (event) {
		event.preventDefault();
		hidePopup();
	});

	map.on('singleclick', function (event) {
		var feature = map.forEachFeatureAtPixel(event.pixel, function (f) { return f; });
		if (feature) {
			showPopup(feature);
		} else {
			hidePopup();
		}
	});

	map.on('pointermove', function (event) {
		target.style.cursor = map.hasFeatureAtPixel(event.pixel) ? 'pointer' : '';
	});

	if (features.length === 1) {
		map.getView().setCenter(features[0].getGeometry().getCoordinates());
		map.getView().setZoom(options.zoom || 15);
	} else if (features.length > 1) {
		map.getView().fit(source.getExtent(), { padding: [48, 48, 48, 48], maxZoom: 13 });
	}

	// The popup pans the map to stay visible, which needs the map drawn once: wait for that before opening it
	if (options.openPopup && features.length > 0) {
		map.once('postrender', function () { showPopup(features[0]); });
	}
	return map;
}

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


		var langMenu = document.getElementById('langMenu');
		if (langMenu) {
			document.addEventListener('click', function (event) {
				if (langMenu.hasAttribute('open') && !langMenu.contains(event.target)) {
					langMenu.removeAttribute('open');
				}
			});
			document.addEventListener('keydown', function (event) {
				if (event.key === 'Escape' && langMenu.hasAttribute('open')) {
					langMenu.removeAttribute('open');
				}
			});
			langMenu.addEventListener('toggle', function () {
				var themeMenu = document.getElementById('themeMenu');
				if (langMenu.open && themeMenu) {
					themeMenu.removeAttribute('open');
				}
			});
		}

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
	});
})();
