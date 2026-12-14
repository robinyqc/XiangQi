module org.universe912.demo {
    requires transitive javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    
    requires java.sql;
    requires java.naming;
    
    requires transitive org.hibernate.orm.core;
    requires jakarta.persistence;
    
    requires spring.security.crypto;

    requires tools.jackson.databind;

    opens org.universe912.demo.match.gameevent.content to tools.jackson.databind;
    opens org.universe912.demo.board to tools.jackson.databind;

    opens org.universe912.demo.match to org.hibernate.orm.core;
    opens org.universe912.demo.match.user to org.hibernate.orm.core;
    opens org.universe912.demo.match.gameevent to org.hibernate.orm.core;
    opens org.universe912.demo.match.gameevent.proto to org.hibernate.orm.core;

    exports org.universe912.demo;
    opens org.universe912.demo to javafx.fxml;

    exports org.universe912.demo.match.user;
    exports org.universe912.demo.board;
    exports org.universe912.demo.match;
    exports org.universe912.demo.match.gameevent.proto;
    exports org.universe912.demo.ui;
    opens org.universe912.demo.ui to javafx.fxml;
}
