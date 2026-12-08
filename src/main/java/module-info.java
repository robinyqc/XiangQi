module org.universe912.demo {
    requires javafx.controls;
    requires javafx.fxml;
    
    requires java.sql;
    requires java.naming;
    
    requires org.hibernate.orm.core;
    requires jakarta.persistence;
    
    requires spring.security.crypto;

    requires tools.jackson.databind;

    opens org.universe912.demo.match.gameevent.content to tools.jackson.databind;
    opens org.universe912.demo.board to tools.jackson.databind;

    exports org.universe912.demo;
    opens org.universe912.demo to javafx.fxml;
}
