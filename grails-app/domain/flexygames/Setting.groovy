package flexygames

/** A technical setting kept in the database, one row per name. */
class Setting {

    String name
    String value

    static constraints = {
        name blank: false, unique: true, maxSize: 100
        value blank: false, maxSize: 10000
    }

    static mapping = {
        // H2 rejects an unquoted column named value.
        value column: '"value"', type: 'text'
    }
}
