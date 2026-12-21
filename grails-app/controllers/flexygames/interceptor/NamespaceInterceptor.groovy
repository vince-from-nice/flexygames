package flexygames.interceptor

import grails.core.GrailsControllerClass
import grails.web.mapping.UrlMappingInfo
import org.grails.web.mapping.mvc.UrlMappingsHandlerMapping

/**
 * Grails documents that a namespaced controller matches only when the URL mapping
 * provides that namespace. Grails 7.2.4 does not stick to that: AbstractGrailsControllerUrlMappings
 * still registers the namespaced controller as a fallback for the same name with no namespace.
 * Without this interceptor, /user/index would run flexygames.admin.UserController.
 * Mapping /admin/$controller is therefore not enough on its own.
 */
class NamespaceInterceptor {

	int order = HIGHEST_PRECEDENCE + 50

	NamespaceInterceptor() {
		matchAll()
				.excludes(uri: '/static/**')
				.excludes(uri: '/favicon.ico')
				.excludes(uri: '/robots.txt')
	}

	boolean before() {
		// ErrorPageFilter forwards 404/500 after the original request has been handled.
		if (request.getAttribute('jakarta.servlet.error.status_code') != null) {
			return true
		}

		if (!controllerName) {
			return true
		}

		def mapping = request.getAttribute(UrlMappingsHandlerMapping.MATCHED_REQUEST)
		if (!(mapping instanceof UrlMappingInfo)) {
			return true
		}

		GrailsControllerClass controllerClass = grailsApplication.controllerClasses.find {
			it.logicalPropertyName == controllerName && (it.namespace ?: null) == (mapping.namespace ?: null)
		} as GrailsControllerClass

		if (!controllerClass) {
			controllerClass = grailsApplication.controllerClasses.find {
				it.logicalPropertyName == controllerName && it.namespace
			} as GrailsControllerClass
			if (controllerClass && mapping.namespace != controllerClass.namespace) {
				response.sendError(404)
				return false
			}
		}
		true
	}

	boolean after() {
		true
	}

	void afterView() {
		// no-op
	}
}
