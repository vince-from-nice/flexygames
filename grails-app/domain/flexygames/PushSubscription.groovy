package flexygames

/** One browser (or installed home-screen app) that can receive Web Push for a player. */
class PushSubscription {

    User user
    String endpoint
    String p256dh
    String auth
    Date dateCreated
    Date lastSeen

    static belongsTo = [user: User]

    static constraints = {
        endpoint unique: true, blank: false, maxSize: 2000
        p256dh blank: false, maxSize: 200
        auth blank: false, maxSize: 200
        lastSeen nullable: true
    }

    static mapping = {
        endpoint type: 'text'
    }
}
