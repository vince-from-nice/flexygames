package flexygames.admin

import flexygames.Composition
import grails.gorm.services.Service

@Service(Composition)
interface CompositionService {

    Composition get(Serializable id)

    List<Composition> list(Map args)

    Long count()

    void delete(Serializable id)

    Composition save(Composition composition)

}
