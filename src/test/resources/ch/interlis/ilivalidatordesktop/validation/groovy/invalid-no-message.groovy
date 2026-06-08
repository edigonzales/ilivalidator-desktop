rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        check { self -> true }
    }
}
