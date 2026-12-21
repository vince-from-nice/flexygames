package flexygames

import org.springframework.beans.BeansException
import org.springframework.beans.factory.config.BeanDefinition
import org.springframework.beans.factory.config.BeanFactoryPostProcessor
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory

/**
 * Only here to avoid BeanPostProcessorChecker warnings at boot.
 * Quartz and Shiro create these helper beans before every BeanPostProcessor is registered;
 * Spring then warns unless the beans are marked ROLE_INFRASTRUCTURE. Behaviour is unchanged.
 */
class PluginInfrastructureBeanRoles implements BeanFactoryPostProcessor {

    @Override
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        beanFactory.beanDefinitionNames.each { String name ->
            if (isPluginInfrastructure(name) && beanFactory.containsBeanDefinition(name)) {
                beanFactory.getBeanDefinition(name).role = BeanDefinition.ROLE_INFRASTRUCTURE
            }
        }
    }

    static boolean isPluginInfrastructure(String name) {
        name.endsWith('JobClass') ||
                name.startsWith('shiro') ||
                name == 'credentialMatcher' ||
                name == 'servletShiroFilter' ||
                name.endsWith('RealmInstance')
    }
}
