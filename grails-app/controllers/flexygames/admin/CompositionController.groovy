package flexygames.admin

import flexygames.Composition
import grails.validation.ValidationException
import static org.springframework.http.HttpStatus.*

class CompositionController {

    static namespace = 'admin'

    CompositionService compositionService

    static allowedMethods = [save: "POST", update: "PUT", delete: "DELETE"]

    def index(Integer max) {
        params.max = Math.min(max ?: 10, 100)
        respond compositionService.list(params), model:[compositionCount: compositionService.count()]
    }

    def show(Long id) {
        respond compositionService.get(id)
    }

    def create() {
        respond new Composition(params)
    }

    def save(Composition composition) {
        if (composition == null) {
            notFound()
            return
        }

        try {
            compositionService.save(composition)
        } catch (ValidationException e) {
            respond composition.errors, view:'create'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.created.message', args: [message(code: 'composition.label', default: 'Composition'), composition.id])
                redirect composition
            }
            '*' { respond composition, [status: CREATED] }
        }
    }

    def edit(Long id) {
        respond compositionService.get(id)
    }

    def update(Composition composition) {
        if (composition == null) {
            notFound()
            return
        }

        try {
            compositionService.save(composition)
        } catch (ValidationException e) {
            respond composition.errors, view:'edit'
            return
        }

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.updated.message', args: [message(code: 'composition.label', default: 'Composition'), composition.id])
                redirect composition
            }
            '*'{ respond composition, [status: OK] }
        }
    }

    def delete(Long id) {
        if (id == null) {
            notFound()
            return
        }

        compositionService.delete(id)

        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.deleted.message', args: [message(code: 'composition.label', default: 'Composition'), id])
                redirect action:"index", method:"GET"
            }
            '*'{ render status: NO_CONTENT }
        }
    }

    protected void notFound() {
        request.withFormat {
            form multipartForm {
                flash.message = message(code: 'default.not.found.message', args: [message(code: 'composition.label', default: 'Composition'), params.id])
                redirect action: "index", method: "GET"
            }
            '*'{ render status: NOT_FOUND }
        }
    }
}
