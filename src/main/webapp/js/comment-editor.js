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

	var editors = new WeakMap();

	// Resolves with the editor of the text area, creating it the first time
	function enhance(textarea) {
		if (editors.has(textarea)) return editors.get(textarea);
		var zone = textarea.closest('[data-ckeditor-script]');
		if (!zone) return Promise.reject(new Error('No editor settings'));
		textarea.setAttribute('data-rich-editor', 'loading');
		var created = loadEditor(zone).then(function (CK) {
			// The formatting the server keeps: see ForumService.cleanText
			return CK.ClassicEditor.create(textarea, {
				licenseKey: 'GPL',
				// The image button opens the file browser; drag and drop and paste also upload,
				// and an image address pasted alone becomes the image
				plugins: [CK.Essentials, CK.Paragraph, CK.Bold, CK.Italic, CK.Underline, CK.Link, CK.AutoLink, CK.List,
					CK.BlockQuote, CK.Image, CK.ImageUpload, CK.SimpleUploadAdapter, CK.AutoImage],
				toolbar: ['bold', 'italic', 'underline', '|', 'link', 'uploadImage', '|',
					'bulletedList', 'numberedList', 'blockQuote', '|', 'undo', 'redo'],
				link: { defaultProtocol: 'https://' },
				image: { upload: { types: ['jpeg', 'png', 'gif', 'webp'] } },
				simpleUpload: { uploadUrl: zone.getAttribute('data-image-upload-url') }
			});
		}).then(function (editor) {
			textarea.setAttribute('data-rich-editor', 'ready');
			var form = textarea.form;
			var format = form && form.querySelector('input[name=format]');
			if (format) format.value = 'html';
			// A comment posted during an upload would lose the image
			var submit = form && form.querySelector('[type=submit]');
			if (submit) {
				editor.plugins.get('PendingActions').on('change:hasAny', function (event, name, uploading) {
					submit.disabled = uploading;
				});
			}
			editor.editing.view.focus();
			return editor;
		}).catch(function (error) {
			editors.delete(textarea);
			textarea.setAttribute('data-rich-editor', '');
			throw error;
		});
		editors.set(textarea, created);
		return created;
	}

	function imagesOf(dataTransfer) {
		return Array.prototype.filter.call((dataTransfer && dataTransfer.files) || [], function (file) {
			return /^image\//.test(file.type);
		});
	}

	function plainBox(target) {
		return target && target.matches && target.matches('textarea[data-rich-editor]') ? target : null;
	}

	document.addEventListener('focusin', function (event) {
		if (plainBox(event.target)) enhance(event.target).catch(function () {});
	});

	// An image dropped on the plain box opens the editor and goes into it; the editor handles the next drops itself
	document.addEventListener('dragover', function (event) {
		if (plainBox(event.target)) event.preventDefault();
	});
	document.addEventListener('drop', function (event) {
		var textarea = plainBox(event.target);
		var images = imagesOf(event.dataTransfer);
		if (!textarea || !images.length) return;
		event.preventDefault();
		enhance(textarea).then(function (editor) {
			editor.execute('uploadImage', { file: images });
		}).catch(function () {});
	});

	// The Edit button of a comment opens a hidden box: its text area cannot be focused before it is shown
	document.addEventListener('click', function (event) {
		var button = event.target.closest && event.target.closest('.comment-edit-toggle');
		if (!button) return;
		var box = document.getElementById(button.getAttribute('aria-controls'));
		var textarea = box && box.style.display === 'block' && box.querySelector('textarea[data-rich-editor]');
		if (textarea) enhance(textarea).catch(function () {});
	});
})();
