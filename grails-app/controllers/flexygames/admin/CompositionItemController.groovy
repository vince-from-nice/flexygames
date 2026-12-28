package flexygames.admin

import flexygames.CompositionItem
import grails.validation.ValidationException
import static org.springframework.http.HttpStatus.*

class CompositionItemController {

    static namespace = 'admin'

    CompositionItemService compositionItemService

    static allowedMethods = [save: "POST", update: "PUT", delete: "DELETE"]

    def index(Integer max) {
        params.max = Math.min(max ?: 10, 100)
        respond compositionItemService.list(params), model:[compositionItemCount: compositionItemService.count()]
    }

    def show(Long id) {
        respond compositionItemService.get(id)
    }

    def create() {
        respond new CompositionItem(params)
    }

    def save(CompositionItem compositionItem) {
        if (compositionItem == null) {
            notFound()
            return
        }

        try {
            compositionItemService.save(compositionItem)
        } catch (ValidationException e) {
            respond compositionItem.errors, view:'create'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.created.message', args: [message(code: 'compositionItem.label', default: 'CompositionItem'), compositionItem.id])
                redirect compositionItem
            }
            '*' { respond compositionItem, [status: CREATED] }
        }
    }

    def edit(Long id) {
        respond compositionItemService.get(id)
    }

    def update(CompositionItem compositionItem) {
        if (compositionItem == null) {
            notFound()
            return
        }

        try {
            compositionItemService.save(compositionItem)
        } catch (ValidationException e) {
            respond compositionItem.errors, view:'edit'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.updated.message', args: [message(code: 'compositionItem.label', default: 'CompositionItem'), compositionItem.id])
                redirect compositionItem
            }
            '*'{ respond compositionItem, [status: OK] }
        }
    }

    def delete(Long id) {
        if (id == null) {
            notFound()
            return
        }

        compositionItemService.delete(id)

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.deleted.message', args: [message(code: 'compositionItem.label', default: 'CompositionItem'), id])
                redirect action:"index", method:"GET"
            }
            '*'{ render status: NO_CONTENT }
        }
    }

    protected void notFound() {
        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.not.found.message', args: [message(code: 'compositionItem.label', default: 'CompositionItem'), params.id])
                redirect action: "index", method: "GET"
            }
            '*'{ render status: NOT_FOUND }
        }
    }
}
