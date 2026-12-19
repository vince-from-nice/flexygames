// Subscribes this browser to Web Push. The permission prompt is opened from the click itself:
// Safari drops it when it happens after an awaited request.
(function () {
	'use strict';

	var config = document.getElementById('fxPushConfig');
	var card = document.getElementById('fxPushCard');
	if (!config) return;

	var keyUrl = config.getAttribute('data-key-url');
	var subscribeUrl = config.getAttribute('data-subscribe-url');
	var unsubscribeUrl = config.getAttribute('data-unsubscribe-url');
	var workerUrl = config.getAttribute('data-sw-url');
	var button = card ? document.getElementById('fxPushToggle') : null;
	var status = card ? document.getElementById('fxPushStatus') : null;
	var help = card ? document.getElementById('fxPushHelp') : null;
	var registrationPromise = null;

	function log(message, detail) {
		if (detail === undefined) console.info('[push] ' + message);
		else console.info('[push] ' + message, detail);
	}

	function ios() {
		return /iPad|iPhone|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
	}

	function standalone() {
		return window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
	}

	function supported() {
		return 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;
	}

	function label(name) {
		return card ? card.getAttribute('data-label-' + name) || '' : '';
	}

	function show(state) {
		if (!card) return;
		var denied = state === 'denied';
		var enabled = state === 'enabled';
		var busy = state === 'working';
		log('state ' + state);
		if (status) {
			status.textContent = label(state) || label('error');
			status.classList.toggle('is-on', enabled);
			status.classList.toggle('is-off', !enabled && !denied && state !== 'error');
			status.classList.toggle('is-warn', denied || state === 'error');
		}
		if (help) help.hidden = true;
		if (!button) return;
		button.hidden = denied;
		button.disabled = busy || denied;
		button.textContent = enabled ? label('disable') : (busy ? label('working') : label('enable'));
		button.classList.toggle('btn-primary', !enabled);
	}

	function showHelp(name) {
		log('help ' + name);
		if (status) status.textContent = '';
		if (help) { help.hidden = false; help.textContent = label(name); }
		if (button) button.hidden = true;
	}

	function urlBase64ToUint8Array(base64String) {
		var padding = '='.repeat((4 - base64String.length % 4) % 4);
		var base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
		var raw = atob(base64);
		var output = new Uint8Array(raw.length);
		for (var i = 0; i < raw.length; i++) output[i] = raw.charCodeAt(i);
		return output;
	}

	function worker() {
		if (!registrationPromise) {
			log('register ' + workerUrl);
			registrationPromise = navigator.serviceWorker.register(workerUrl, { scope: '/' }).then(function (registration) {
				log('registered scope ' + registration.scope + ', active ' + !!(registration.active));
				return registration;
			});
		}
		return registrationPromise;
	}

	function post(url, body) {
		log('POST ' + url, body && body.endpoint ? body.endpoint : body);
		return fetch(url, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			credentials: 'same-origin',
			body: JSON.stringify(body)
		}).then(function (response) {
			log('POST ' + url + ' -> ' + response.status);
			if (!response.ok) throw new Error('push ' + response.status);
			return response;
		});
	}

	function sync(registration) {
		return registration.pushManager.getSubscription().then(function (subscription) {
			log(subscription ? 'existing subscription' : 'no subscription', subscription ? subscription.endpoint : null);
			if (!subscription) return null;
			return post(subscribeUrl, subscription.toJSON()).then(function () { return subscription; });
		});
	}

	function subscribe(registration) {
		log('request public key');
		return fetch(keyUrl, { credentials: 'same-origin' }).then(function (response) {
			log('public key -> ' + response.status);
			if (!response.ok) throw new Error('key');
			return response.json();
		}).then(function (data) {
			log('pushManager.subscribe');
			return registration.pushManager.subscribe({
				userVisibleOnly: true,
				applicationServerKey: urlBase64ToUint8Array(data.publicKey)
			});
		}).then(function (subscription) {
			log('subscribed', subscription.endpoint);
			return post(subscribeUrl, subscription.toJSON());
		});
	}

	function unsubscribe(registration) {
		return registration.pushManager.getSubscription().then(function (subscription) {
			if (!subscription) {
				log('unsubscribe: no subscription');
				return false;
			}
			var endpoint = subscription.endpoint;
			log('unsubscribe', endpoint);
			return post(unsubscribeUrl, { endpoint: endpoint }).then(function () {
				return subscription.unsubscribe();
			}).then(function (removed) {
				log('browser subscription removed: ' + removed);
				return removed;
			});
		});
	}

	function refresh(registration) {
		log('permission ' + Notification.permission);
		if (Notification.permission === 'denied') { show('denied'); return; }
		registration.pushManager.getSubscription().then(function (subscription) {
			log(subscription ? 'subscription present' : 'subscription absent', subscription ? subscription.endpoint : null);
			show(subscription ? 'enabled' : 'disabled');
		}).catch(function (error) {
			console.warn('[push] getSubscription failed', error);
			show('disabled');
		});
		if (Notification.permission === 'granted') {
			sync(registration).catch(function (error) { console.warn('[push] sync failed', error); });
		}
	}

	log('page ' + location.href + ', secure ' + window.isSecureContext
		+ ', serviceWorker ' + ('serviceWorker' in navigator)
		+ ', PushManager ' + ('PushManager' in window)
		+ ', Notification ' + ('Notification' in window)
		+ (window.Notification ? ', permission ' + Notification.permission : ''));

	if (card && ios() && !standalone()) {
		showHelp('ios');
		return;
	}
	if (!window.isSecureContext) {
		showHelp('insecure');
		return;
	}
	if (!supported()) {
		showHelp('unsupported');
		return;
	}

	worker().then(function (registration) {
		if (!registration.pushManager) {
			log('registration has no pushManager');
			showHelp('unsupported');
			return;
		}
		if (card) refresh(registration);
		else if (Notification.permission === 'granted') sync(registration).catch(function (error) { console.warn('[push] sync failed', error); });
	}).catch(function (error) {
		console.warn('[push] service worker registration failed', error);
		show('error');
	});

	if (!button) return;
	button.addEventListener('click', function () {
		var enabling = button.textContent !== label('disable');
		log(enabling ? 'enable clicked' : 'disable clicked');
		// Ask in the click, before any request, so the prompt stays tied to the gesture.
		var permission = enabling && Notification.permission !== 'granted'
			? Notification.requestPermission()
			: Promise.resolve(Notification.permission);
		show('working');
		permission.then(function (result) {
			log('permission result ' + result);
			if (enabling && result !== 'granted') { show(result === 'denied' ? 'denied' : 'disabled'); return null; }
			return worker();
		}).then(function (registration) {
			if (!registration) return null;
			return enabling ? subscribe(registration) : unsubscribe(registration);
		}).then(function (done) {
			if (done === null) return;
			show(enabling ? 'enabled' : 'disabled');
		}).catch(function (error) {
			console.warn('[push] subscribe request failed', error);
			show('error');
		});
	});
})();
