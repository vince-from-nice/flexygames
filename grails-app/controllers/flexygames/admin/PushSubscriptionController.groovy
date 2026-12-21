package flexygames.admin

import flexygames.PushSubscription
import grails.validation.ValidationException
import static org.springframework.http.HttpStatus.*

class PushSubscriptionController {

    static namespace = 'admin'

    PushSubscriptionService pushSubscriptionService

    static allowedMethods = [save: "POST", update: "PUT", delete: "DELETE"]

    def index(Integer max) {
        params.max = Math.min(max ?: 10, 100)
        respond pushSubscriptionService.list(params), model:[pushSubscriptionCount: pushSubscriptionService.count()]
    }

    def show(Long id) {
        respond pushSubscriptionService.get(id)
    }

    def create() {
        respond new PushSubscription(params)
    }

    def save(PushSubscription pushSubscription) {
        if (pushSubscription == null) {
            notFound()
            return
        }

        try {
            pushSubscriptionService.save(pushSubscription)
        } catch (ValidationException e) {
            respond pushSubscription.errors, view:'create'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.created.message', args: [message(code: 'pushSubscription.label', default: 'PushSubscription'), pushSubscription.id])
                redirect pushSubscription
            }
            '*' { respond pushSubscription, [status: CREATED] }
        }
    }

    def edit(Long id) {
        respond pushSubscriptionService.get(id)
    }

    def update(PushSubscription pushSubscription) {
        if (pushSubscription == null) {
            notFound()
            return
        }

        try {
            pushSubscriptionService.save(pushSubscription)
        } catch (ValidationException e) {
            respond pushSubscription.errors, view:'edit'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.updated.message', args: [message(code: 'pushSubscription.label', default: 'PushSubscription'), pushSubscription.id])
                redirect pushSubscription
            }
            '*'{ respond pushSubscription, [status: OK] }
        }
    }

    def delete(Long id) {
        if (id == null) {
            notFound()
            return
        }

        pushSubscriptionService.delete(id)

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.deleted.message', args: [message(code: 'pushSubscription.label', default: 'PushSubscription'), id])
                redirect action:"index", method:"GET"
            }
            '*'{ render status: NO_CONTENT }
        }
    }

    protected void notFound() {
        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.not.found.message', args: [message(code: 'pushSubscription.label', default: 'PushSubscription'), params.id])
                redirect action: "index", method: "GET"
            }
            '*'{ render status: NOT_FOUND }
        }
    }
}
