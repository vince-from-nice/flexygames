package flexygames.admin

import flexygames.CompositionItem
import grails.gorm.services.Service

@Service(CompositionItem)
interface CompositionItemService {

    CompositionItem get(Serializable id)

    List<CompositionItem> list(Map args)

    Long count()

    void delete(Serializable id)

    CompositionItem save(CompositionItem compositionItem)

}
