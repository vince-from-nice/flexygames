/*
 * Theme. Loaded at the top of <head>, before the stylesheets, so the page never shows the wrong theme.
 *
 * The visitor's choice is "auto" (follow the device), "light", "dark", or a club: "psg", "om", "nice", "asm".
 * Kept in localStorage. The <html> element gets data-theme="light|dark" (club themes sit on one of those),
 * data-club when a club is chosen, and data-theme-choice for the menu.
 */
(function () {
	var STORAGE_KEY = 'flexygames-theme';
	var CHOICES = ['auto', 'light', 'dark', 'psg', 'om', 'nice', 'asm'];
	/* PSG and Nice are dark kits; OM is white and sky blue; Monaco is white and red. */
	var CLUB_SCHEME = { psg: 'dark', om: 'light', nice: 'dark', asm: 'light' };
	var root = document.documentElement;
	var systemDark = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;

	function readChoice() {
		try {
			var stored = window.localStorage.getItem(STORAGE_KEY);
			return CHOICES.indexOf(stored) > 0 ? stored : 'auto';
		} catch (e) {
			return 'auto';
		}
	}

	function saveChoice(choice) {
		try {
			if (choice === 'auto') {
				window.localStorage.removeItem(STORAGE_KEY);
			} else {
				window.localStorage.setItem(STORAGE_KEY, choice);
			}
		} catch (e) {
			// Storage can be blocked: the choice then lasts until the next page.
		}
	}

	function labelButton(choice) {
		var button = document.getElementById('themeToggle');
		if (button) {
			var label = button.getAttribute('data-label-' + choice);
			button.setAttribute('aria-label', label);
			button.setAttribute('title', label);
		}
	}

	function schemeFor(choice) {
		if (CLUB_SCHEME[choice]) {
			return CLUB_SCHEME[choice];
		}
		if (choice === 'dark' || (choice === 'auto' && systemDark !== null && systemDark.matches)) {
			return 'dark';
		}
		return 'light';
	}

	function markChoice(choice) {
		var buttons = document.querySelectorAll('#themeMenu [data-choice]');
		for (var i = 0; i < buttons.length; i++) {
			if (buttons[i].getAttribute('data-choice') === choice) {
				buttons[i].setAttribute('aria-current', 'true');
			} else {
				buttons[i].removeAttribute('aria-current');
			}
		}
	}

	function apply(choice) {
		if (CLUB_SCHEME[choice]) {
			root.setAttribute('data-club', choice);
		} else {
			root.removeAttribute('data-club');
		}
		root.setAttribute('data-theme', schemeFor(choice));
		root.setAttribute('data-theme-choice', choice);
		labelButton(choice);
		markChoice(choice);
	}

	apply(readChoice());

	if (systemDark !== null && systemDark.addEventListener) {
		systemDark.addEventListener('change', function () {
			if (readChoice() === 'auto') {
				apply('auto');
			}
		});
	}

	function choiceButton(menu, node) {
		while (node && node !== menu) {
			if (node.getAttribute && node.getAttribute('data-choice')) {
				return node;
			}
			node = node.parentNode;
		}
		return null;
	}

	document.addEventListener('DOMContentLoaded', function () {
		var menu = document.getElementById('themeMenu');
		if (!menu) {
			return;
		}
		var choice = root.getAttribute('data-theme-choice');
		labelButton(choice);
		markChoice(choice);
		menu.addEventListener('toggle', function () {
			var langMenu = document.getElementById('langMenu');
			if (menu.open && langMenu) {
				langMenu.removeAttribute('open');
			}
		});
		menu.addEventListener('click', function (event) {
			var button = choiceButton(menu, event.target);
			if (!button) {
				return;
			}
			var next = button.getAttribute('data-choice');
			if (CHOICES.indexOf(next) < 0) {
				return;
			}
			saveChoice(next);
			apply(next);
			menu.removeAttribute('open');
		});
		document.addEventListener('click', function (event) {
			if (menu.hasAttribute('open') && !menu.contains(event.target)) {
				menu.removeAttribute('open');
			}
		});
		document.addEventListener('keydown', function (event) {
			if (event.key === 'Escape' && menu.hasAttribute('open')) {
				menu.removeAttribute('open');
			}
		});
	});
})();
