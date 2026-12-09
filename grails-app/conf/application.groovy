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

// "Se souvenir de moi": the remember-me cookie (valid one year) is encrypted with this key. Without a fixed key Shiro
// draws a new one at each start, so every restart or deployment signs out the players who ticked the box.
// 16, 24 or 32 ASCII characters, kept outside Git: set FLEXYGAMES_REMEMBER_ME_KEY on the server.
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
// Images of the session comments: the editor sends them one by one, the type is read from the file itself
flexygames.fileUpload.commentImage.maxSize = 1024 * 1024 * 8
flexygames.fileUpload.commentImage.path = new File(System.getProperty('java.io.tmpdir'), 'flexygames/comment-images').path
grails.controllers.upload.maxFileSize = 1024 * 1024 * 10
grails.controllers.upload.maxRequestSize = 1024 * 1024 * 10
environments {
    development {
        flexygames.fileUpload.userAvatar.path = "/home/turman/Repositories/flexygames/src/main/webapp/images/user/"
        flexygames.fileUpload.teamLogo.path = "/home/turman/Repositories/flexygames/src/main/webapp/images/team/"
    }
    production {
        flexygames.fileUpload.userAvatar.path = "/root/webapps/flexygames/deployed/images/user/"
        flexygames.fileUpload.teamLogo.path = "/root/webapps/flexygames/deployed/images/team/"
        flexygames.fileUpload.commentImage.path = "/root/webapps/flexygames/images/comment/"
    }
}


