rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'The title is required.'
        check { self -> true }
    }

    mandatory('title-present') {
        on 'Example.Topic.Other'
        message 'Duplicate id.'
        check { self -> true }
    }
}
