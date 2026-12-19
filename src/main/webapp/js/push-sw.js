// Receives Web Push messages and opens the session when the player taps the notification.
// Installed with scope "/" from /push/serviceWorker, so it runs with no FlexyGames tab open.
self.addEventListener('push', function (event) {
	var data = {}
	try {
		data = event.data ? event.data.json() : {}
	} catch (ignored) {
		data = { body: event.data ? event.data.text() : '' }
	}
	console.info('[push] message', data.title || '', data.url || '')
	// requireInteraction asks the browser to keep the notification until the user closes it.
	// Desktop browsers often hide it after a few seconds without this flag. On Android it already stays in the shade.
	event.waitUntil(self.registration.showNotification(data.title || 'FlexyGames', {
		body: data.body || '',
		icon: data.icon || '/static/img/logo/flexygames-icon-114x114.png',
		requireInteraction: true,
		data: { url: data.url || '/' }
	}).then(function () {
		console.info('[push] notification shown')
	}).catch(function (error) {
		console.warn('[push] notification failed', error)
	}))
})

self.addEventListener('notificationclick', function (event) {
	event.notification.close()
	var target = new URL((event.notification.data && event.notification.data.url) || '/', self.location.origin).href
	console.info('[push] click', target)
	event.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(function (windows) {
		var same = windows.filter(function (client) { return client.url.indexOf(self.location.origin) === 0 })
		if (same.length && typeof same[0].navigate === 'function') {
			return same[0].focus().then(function (client) { return client.navigate(target) })
		}
		return self.clients.openWindow(target)
	}))
})
