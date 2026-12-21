package flexygames

class UrlMappings {

	// Files under /static are served without going through controllers.
	static excludes = ['/static/**']

	static mappings = {
		"/admin/$controller/$action?/$id?" {
			namespace = 'admin'
		}

		"/$controller/$action?/$id?"()

		"/"(controller: "site", action: "home")

		"/favicon.ico"(uri: "/static/favicon.ico")

		"/robots.txt"(uri: "/static/robots.txt")

		"/home"(controller: "site", action: "home")

		"/about"(controller: "site", action: "about")

		"401"(controller: "authentification", action: "login")

		"403"(controller: "authentification", action: "unauthorized")

		"500"(view: '/error')

		"404"(view: '/notFound')
	}
}
