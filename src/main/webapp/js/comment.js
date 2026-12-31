// Turns a comment box into a rich-text editor the first time a player writes in it.
// CKEditor is loaded from the CDN only then, so the session page stays light for players who only read.
// If the editor cannot load, the plain box keeps working and its text is posted as plain text.
(function () {
	var loading = null;

	function loadEditor(zone) {
		if (loading) return loading;
		if (window.CKEDITOR) return Promise.resolve(window.CKEDITOR);
		loading = new Promise(function (resolve, reject) {
			var stylesheet = document.createElement('link');
			stylesheet.rel = 'stylesheet';
			stylesheet.href = zone.getAttribute('data-ckeditor-stylesheet');
			document.head.appendChild(stylesheet);
			var script = document.createElement('script');
			script.src = zone.getAttribute('data-ckeditor-script');
			script.onload = function () { loadTranslation(zone, function () { resolve(window.CKEDITOR); }); };
			script.onerror = function () { loading = null; reject(new Error('CKEditor did not load')); };
			document.head.appendChild(script);
		});
		return loading;
	}

	// The page gives a translation only when it is not in English. Without it the editor opens with its English texts.
	function loadTranslation(zone, done) {
		var address = zone.getAttribute('data-ckeditor-translation');
		if (!address) return done();
		var script = document.createElement('script');
		script.src = address;
		script.onload = script.onerror = done;
		document.head.appendChild(script);
	}

	// The players suggested after an @: those of the session first, then any player of the site from the second letter.
	// The server reads the mentions from the text itself, so a name typed by hand works too.
	function suggestPlayers(zone, typed) {
		var start = typed.toLowerCase();
		var choices = (zone.getAttribute('data-mention-players') || '').split(' ').filter(function (username) {
			return username && username.toLowerCase().indexOf(start) === 0;
		}).map(function (username) { return { id: '@' + username, name: '' }; });
		var url = zone.getAttribute('data-mention-url');
		var search = url && typed.length > 1
			? fetch(url + '?q=' + encodeURIComponent(typed), { credentials: 'same-origin' }).then(function (response) {
				return response.ok ? response.json() : [];
			}).catch(function () { return []; })
			: Promise.resolve([]);
		return search.then(function (players) {
			players.forEach(function (player) {
				var id = '@' + player.username;
				var name = [player.firstName, player.lastName].filter(Boolean).join(' ');
				var known = choices.filter(function (choice) { return choice.id === id; })[0];
				if (known) known.name = name; else choices.push({ id: id, name: name });
			});
			return choices.slice(0, 8);
		});
	}

	// One suggested player: initials, @username, and the real name when there is one
	function drawChoice(choice) {
		function createPart(className, text) {
			var element = document.createElement('span');
			element.className = className;
			element.textContent = text;
			return element;
		}
		var row = createPart('mention-choice', '');
		var initials = createPart('mention-choice-initials', choice.id.substring(1, 3));
		initials.setAttribute('aria-hidden', 'true');
		var text = createPart('mention-choice-text', '');
		text.appendChild(createPart('mention-choice-username', choice.id));
		if (choice.name) text.appendChild(createPart('mention-choice-name', choice.name));
		row.appendChild(initials);
		row.appendChild(text);
		return row;
	}

	function enhance(textarea) {
		var state = textarea.getAttribute('data-rich-editor');
		if (state === 'loading' || state === 'ready') return;
		var zone = textarea.closest('[data-ckeditor-script]');
		if (!zone) return;
		textarea.setAttribute('data-rich-editor', 'loading');
		loadEditor(zone).then(function (CK) {
			// The formatting the server keeps: see ForumService.cleanText
			return CK.ClassicEditor.create(textarea, {
				licenseKey: 'GPL',
				language: document.documentElement.lang,
				plugins: [CK.Essentials, CK.Paragraph, CK.Bold, CK.Italic, CK.Underline, CK.Link, CK.AutoLink, CK.List,
					CK.BlockQuote, CK.Mention],
				toolbar: ['bold', 'italic', 'underline', '|', 'link', '|',
					'bulletedList', 'numberedList', 'blockQuote', '|', 'undo', 'redo'],
				link: { defaultProtocol: 'https://' },
				mention: {
					feeds: [{ marker: '@', feed: function (typed) { return suggestPlayers(zone, typed); }, itemRenderer: drawChoice }]
				}
			});
		}).then(function (editor) {
			textarea.setAttribute('data-rich-editor', 'ready');
			var format = textarea.form && textarea.form.querySelector('input[name=format]');
			if (format) format.value = 'html';
			editor.editing.view.focus();
		}).catch(function () {
			textarea.setAttribute('data-rich-editor', '');
		});
	}

	document.addEventListener('focusin', function (event) {
		if (event.target.matches && event.target.matches('textarea[data-rich-editor]')) enhance(event.target);
	});

	// The Edit button of a comment opens a hidden box: its text area cannot be focused before it is shown
	document.addEventListener('click', function (event) {
		var button = event.target.closest && event.target.closest('.comment-edit-toggle');
		if (!button) return;
		var box = document.getElementById(button.getAttribute('aria-controls'));
		var textarea = box && box.style.display === 'block' && box.querySelector('textarea[data-rich-editor]');
		if (textarea) enhance(textarea);
	});
})();
