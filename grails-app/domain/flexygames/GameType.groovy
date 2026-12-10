package flexygames

class GameType {

    String name
    String description
    // A social event, such as an apéro: no match sheet, votes or compositions, and no player statistics
    Boolean social
    
    static hasMany = [skills: GameSkill]
    
    static constraints = {
        name(blank: true)
        description(nullable: true, blank: true, maxSize:100)
        skills(nullable: true)
        social(nullable: true)
    }
    
    public String toString() {
        return name
    }
}
