rules {
    mandatory('title-present') {
        message 'The title is required.'
        check { self -> true }
    }
}
