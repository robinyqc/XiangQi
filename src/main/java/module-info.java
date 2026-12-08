module org.universe912.demo {
    requires javafx.controls;
    requires javafx.fxml;
    
    requires java.sql;
    requires java.naming;
    
    requires org.hibernate.orm.core;
    requires jakarta.persistence;
    

    exports org.universe912.demo;
    opens org.universe912.demo to javafx.fxml;
}
