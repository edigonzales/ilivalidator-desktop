rules {
    warning('contact-recommended') {
        on 'Catalog.Topic.Dataset'
        message 'A contact point is recommended.'
        check { self -> self.text('contactPoint') != null }
    }
}
