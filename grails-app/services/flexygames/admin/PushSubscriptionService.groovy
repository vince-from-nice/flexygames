package flexygames.admin

import flexygames.PushSubscription
import grails.gorm.services.Service

@Service(PushSubscription)
interface PushSubscriptionService {

    PushSubscription get(Serializable id)

    List<PushSubscription> list(Map args)

    Long count()

    void delete(Serializable id)

    PushSubscription save(PushSubscription pushSubscription)

}
