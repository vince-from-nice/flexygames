///////////////////////////////////////////////////////////////////////////////////////////////////
// Grails and plugins configuration
///////////////////////////////////////////////////////////////////////////////////////////////////

environments {
    development {
        // In order to test the website from a mobile on the same Wifi network there is no need to 
        // define grails.serverURL (it can be defined by default from the HTTP request).
        // There is also no need to add -Dgrails.server.host=0.0.0.0 to "grails run-app".
        //grails.serverURL="http://localhost:8080"
        //grails.serverURL="http://192.168.1.97:8080"
        server.servlet.session.timeout = "600s"
    }
    production {
        grails.serverURL="https://www.flexygames.net"
        server.servlet.session.timeout = "600s"
    }
}

grails.mail.default.from="webmaster@flexygames.net"
environments {
    development {
        grails {
            // Config for SMTP of Orange
//            mail {
//                host = "smtp.orange.fr"
//                port = 465
//            }
            // Config for SMTP of Free
//            mail {
//                host = "smtp.free.fr"
//                port = 25
//            }
            // Config for GMail SMTP: It works but I need to activate a security parameter in Google account: "Allow application which are less secure"
            mail {
                host = "smtp.gmail.com"
                port = 465
                username = "vincent.frison@gmail.com"
                password = "not_in_git"
                props = ["mail.smtp.auth":"true",
                         "mail.smtp.socketFactory.port":"465",
                         "mail.smtp.socketFactory.class":"javax.net.ssl.SSLSocketFactory",
                         "mail.smtp.socketFactory.fallback":"false",
                         "mail.debug": "true"]
            }
        }
    }
    production {
        grails {
            mail {
                host = "localhost"
                port = 25
            }
        }
    }
}

// Obsolete with the grails 3.x plugin version ?
security.shiro.authc.required = false

// "Se souvenir de moi": the cookie is encrypted with a key stored in Setting and applied at startup.
// FLEXYGAMES_REMEMBER_ME_KEY is optional (16, 24 or 32 ASCII characters) and overrides the stored key,
// for a process whose database does not survive a restart, such as Docker Compose with in-memory H2.
security.shiro.rememberMe.cipherKey = System.getenv('FLEXYGAMES_REMEMBER_ME_KEY') ?: null

// It should be outside Git
google.api.key = 'notAnymoreInGit'

///////////////////////////////////////////////////////////////////////////////////////////////////
// FlexyGames specific configuration
///////////////////////////////////////////////////////////////////////////////////////////////////

// Miscellaneous
flexygames.amnestyDaysNbr = 10

// Rich-text editor of the blog entries and the session comments, loaded from jsDelivr
flexygames.ckeditor.script = 'https://cdn.jsdelivr.net/npm/ckeditor5@49.1.0/dist/browser/ckeditor5.umd.js'
flexygames.ckeditor.stylesheet = 'https://cdn.jsdelivr.net/npm/ckeditor5@49.1.0/dist/browser/ckeditor5.css'

// Emoji picker of the reactions to a comment, loaded from jsDelivr
flexygames.emojiPicker.library = 'https://cdn.jsdelivr.net/npm/emoji-picker-element@1.30.2'
flexygames.emojiPicker.data = 'https://cdn.jsdelivr.net/npm/emoji-picker-element-data@1.9.0'

// Mailing
flexygames.mailing.webmaster="webmaster@flexygames.net"
flexygames.mailing.title.prefix='[FlexyGames] '
flexygames.mailing.title.suffix=''
flexygames.mailing.body.prefix='<html><head><meta content="text/html; charset=utf-8" http-equiv="Content-Type"></head><body>'
flexygames.mailing.body.suffix='</body></html>'

// File uploading
flexygames.fileUpload.userAvatar.maxSize = 1024 * 64
flexygames.fileUpload.userAvatar.allowedExtensions = ["jpg","jpeg","gif","png"]
flexygames.fileUpload.teamLogo.maxSize = 1024 * 64
flexygames.fileUpload.teamLogo.allowedExtensions = ["jpg","jpeg","gif","png"]
environments {
    development {
        flexygames.fileUpload.userAvatar.path = "/home/turman/Repositories/flexygames/src/main/webapp/img/user/"
        flexygames.fileUpload.teamLogo.path = "/home/turman/Repositories/flexygames/src/main/webapp/img/team/"
    }
    production {
        flexygames.fileUpload.userAvatar.path = "/root/webapps/flexygames/deployed/img/user/"
        flexygames.fileUpload.teamLogo.path = "/root/webapps/flexygames/deployed/img/team/"
    }
}


