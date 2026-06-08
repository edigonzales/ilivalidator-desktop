rules {
    mandatory('title-present') {
        on 'ExampleModel.Topic.Dataset'
        message 'Der Titel muss definiert sein.'

        check { self ->
            self.text('title') != null
        }
    }
}
