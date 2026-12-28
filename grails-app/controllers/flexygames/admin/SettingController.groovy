package flexygames.admin

import flexygames.Setting
import grails.validation.ValidationException
import static org.springframework.http.HttpStatus.*

class SettingController {

    static namespace = 'admin'

    SettingService settingService

    static allowedMethods = [save: "POST", update: "PUT", delete: "DELETE"]

    def index(Integer max) {
        params.max = Math.min(max ?: 10, 100)
        respond settingService.list(params), model:[settingCount: settingService.count()]
    }

    def show(Long id) {
        respond settingService.get(id)
    }

    def create() {
        respond new Setting(params)
    }

    def save(Setting setting) {
        if (setting == null) {
            notFound()
            return
        }

        try {
            settingService.save(setting)
        } catch (ValidationException e) {
            respond setting.errors, view:'create'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.created.message', args: [message(code: 'setting.label', default: 'Setting'), setting.id])
                redirect setting
            }
            '*' { respond setting, [status: CREATED] }
        }
    }

    def edit(Long id) {
        respond settingService.get(id)
    }

    def update(Setting setting) {
        if (setting == null) {
            notFound()
            return
        }

        try {
            settingService.save(setting)
        } catch (ValidationException e) {
            respond setting.errors, view:'edit'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.updated.message', args: [message(code: 'setting.label', default: 'Setting'), setting.id])
                redirect setting
            }
            '*'{ respond setting, [status: OK] }
        }
    }

    def delete(Long id) {
        if (id == null) {
            notFound()
            return
        }

        settingService.delete(id)

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.deleted.message', args: [message(code: 'setting.label', default: 'Setting'), id])
                redirect action:"index", method:"GET"
            }
            '*'{ render status: NO_CONTENT }
        }
    }

    protected void notFound() {
        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.not.found.message', args: [message(code: 'setting.label', default: 'Setting'), params.id])
                redirect action: "index", method: "GET"
            }
            '*'{ render status: NOT_FOUND }
        }
    }
}
