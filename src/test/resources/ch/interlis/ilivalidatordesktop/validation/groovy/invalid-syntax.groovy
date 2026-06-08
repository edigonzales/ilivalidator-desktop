rules {
    mandatory {  // missing rule id
        on 'Example.Topic.Dataset'
        message 'Test'
        check { self -> true }
    }
}
