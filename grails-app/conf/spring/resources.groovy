import flexygames.PluginInfrastructureBeanRoles
import org.apache.shiro.authc.credential.HashedCredentialsMatcher

beans = {
	// Avoids BeanPostProcessorChecker warnings at boot for Quartz and Shiro helper beans.
	pluginInfrastructureBeanRoles(PluginInfrastructureBeanRoles)

	// The Shiro plugin changed its default password matcher: it now uses
	// BcryptCredentialMatcher. FlexyGames still stores unsalted SHA-512 hashes,
	// hex encoded, so this bean keeps the matcher that matches those hashes.
	credentialMatcher(HashedCredentialsMatcher) {
		hashAlgorithmName = 'SHA-512'
		storedCredentialsHexEncoded = true
	}
}
