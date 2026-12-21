import flexygames.LegacyPublicUrlFilter
import flexygames.PluginInfrastructureBeanRoles
import org.apache.shiro.authc.credential.HashedCredentialsMatcher
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.core.Ordered

beans = {
	// Avoids BeanPostProcessorChecker warnings at boot for Quartz and Shiro helper beans.
	pluginInfrastructureBeanRoles(PluginInfrastructureBeanRoles)

	legacyPublicUrlFilter(FilterRegistrationBean) {
		filter = new LegacyPublicUrlFilter()
		urlPatterns = ['/*']
		order = Ordered.HIGHEST_PRECEDENCE
	}

	// The Shiro plugin changed its default password matcher: it now uses
	// BcryptCredentialMatcher. FlexyGames still stores unsalted SHA-512 hashes,
	// hex encoded, so this bean keeps the matcher that matches those hashes.
	credentialMatcher(HashedCredentialsMatcher) {
		hashAlgorithmName = 'SHA-512'
		storedCredentialsHexEncoded = true
	}
}
