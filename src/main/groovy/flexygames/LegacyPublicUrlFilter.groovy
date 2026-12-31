package flexygames

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Redirects the public URLs used before the controllers were renamed on 21 December 2026:
 * {@code /sessions}, {@code /teams}, {@code /playgrounds} and {@code /auth}.
 * Those addresses remain in bookmarks, emails, calendar events and search indexes
 * (for example {@code /sessions/show/802458}). A 308 keeps the HTTP method, so a POST
 * to an old action still reaches the new controller.
 */
class LegacyPublicUrlFilter extends OncePerRequestFilter {

	private static final Map<String, String> RENAMED_PREFIXES = [
			'/sessions'    : '/session',
			'/teams'       : '/team',
			'/playgrounds' : '/playground',
			'/auth'        : '/authentification'
	]

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) {
		String uri = request.requestURI ?: '/'
		String contextPath = request.contextPath ?: ''
		if (contextPath && uri.startsWith(contextPath)) {
			uri = uri.substring(contextPath.length()) ?: '/'
		}

		String renamed = renamedUri(uri)
		if (renamed) {
			String query = request.queryString
			response.status = 308
			response.setHeader('Location', contextPath + renamed + (query ? "?${query}" : ''))
			return
		}

		filterChain.doFilter(request, response)
	}

	private static String renamedUri(String uri) {
		for (Map.Entry<String, String> entry : RENAMED_PREFIXES.entrySet()) {
			String oldPrefix = entry.key
			if (uri == oldPrefix || uri.startsWith(oldPrefix + '/')) {
				return entry.value + uri.substring(oldPrefix.length())
			}
		}
		null
	}
}
