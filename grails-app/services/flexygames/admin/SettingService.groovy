package flexygames.admin

import flexygames.Setting
import grails.gorm.services.Service

@Service(Setting)
interface SettingService {

    Setting get(Serializable id)

    List<Setting> list(Map args)

    Long count()

    void delete(Serializable id)

    Setting save(Setting setting)

}
