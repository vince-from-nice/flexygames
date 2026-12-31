package flexygames

class BlogEntry implements Comparable {

    Date date
    Date lastUpdate
    User lastUpdater
    String title
    String body
    SortedSet<BlogComment> comments
    Boolean sticky

    static belongsTo = [user: User, team: Team]

    static hasMany = [comments: BlogComment]

    static constraints = {
        date(nullable: false)
        title(blank: false, maxSize: 64)
        body(blank: false, maxSize: 10000)
        team(nullable: false)
        user(nullable: false)
        lastUpdate(nullable: true)
        lastUpdater(nullable: true)
        sticky(nullable: true)
    }

    int compareTo(Object o) {
        if (o instanceof BlogEntry) {
            return - date.compareTo(o.date)
        } else {
            return false
        }
    }
}

