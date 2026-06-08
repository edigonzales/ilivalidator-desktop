rules {
    mandatory('title-present') {
        on 'Example.Topic.Dataset'
        message 'The title is required.'
        check { self -> self.text('title') != null }
    }

    mandatory('identifier-present') {
        on 'Example.Topic.Dataset'
        message 'The identifier is required.'
        check { self -> self.text('identifier') != null }
    }
}
