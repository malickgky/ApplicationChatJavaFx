module ma.laraki.chatsocketthreads {
    requires javafx.controls;
    requires javafx.fxml;


    opens ma.laraki.chatsocketthreads to javafx.fxml;
    exports ma.laraki.chatsocketthreads;
}