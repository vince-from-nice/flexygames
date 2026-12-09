// Turns a comment box into a rich-text editor the first time a player writes in it.
// CKEditor is loaded from the CDN only then, so the session page stays light for players who only read.
// If the editor cannot load, the plain box keeps working and its text is posted as plain text.
(function () {
	var loading = null;

	function loadEditor(zone) {
		if (window.CKEDITOR) return Promise.resolve(window.CKEDITOR);
		if (loading) return loading;
		loading = new Promise(function (resolve, reject) {
			var stylesheet = document.createElement('link');
			stylesheet.rel = 'stylesheet';
			stylesheet.href = zone.getAttribute('data-ckeditor-stylesheet');
			document.head.appendChild(stylesheet);
			var script = document.createElement('script');
			script.src = zone.getAttribute('data-ckeditor-script');
			script.onload = function () { resolve(window.CKEDITOR); };
			script.onerror = function () { loading = null; reject(new Error('CKEditor did not load')); };
			document.head.appendChild(script);
		});
		return loading;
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
				// Images come from a web address (a GIF too): pasting the address alone also inserts the image
				plugins: [CK.Essentials, CK.Paragraph, CK.Bold, CK.Italic, CK.Underline, CK.Link, CK.AutoLink, CK.List,
					CK.BlockQuote, CK.Image, CK.ImageInsertViaUrl, CK.AutoImage],
				toolbar: ['bold', 'italic', 'underline', '|', 'link', 'insertImage', '|',
					'bulletedList', 'numberedList', 'blockQuote', '|', 'undo', 'redo'],
				link: { defaultProtocol: 'https://' }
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
