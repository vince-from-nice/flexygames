import flexygames.GenericDecimalConverter
import flexygames.LegacyPublicUrlFilter
import flexygames.PluginInfrastructureBeanRoles
import org.apache.shiro.authc.credential.HashedCredentialsMatcher
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.core.Ordered

beans = {
	// Avoids BeanPostProcessorChecker warnings at boot for Quartz and Shiro helper beans.
	pluginInfrastructureBeanRoles(PluginInfrastructureBeanRoles)

	// Decimal form fields accept both ',' and '.' regardless of locale.
	// See GenericDecimalConverter (Grails #14212 / PR #17487).
	genericDecimalFloatConverter(GenericDecimalConverter) {
		targetType = Float
	}
	genericDecimalPrimitiveFloatConverter(GenericDecimalConverter) {
		targetType = float
	}
	genericDecimalDoubleConverter(GenericDecimalConverter) {
		targetType = Double
	}
	genericDecimalPrimitiveDoubleConverter(GenericDecimalConverter) {
		targetType = double
	}
	genericDecimalBigDecimalConverter(GenericDecimalConverter) {
		targetType = BigDecimal
	}

	// Old public URLs (/sessions, /teams, /playgrounds, /auth) still redirect to the renamed controllers.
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
