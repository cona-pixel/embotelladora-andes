package cl.duoc.embotelladora;

import cl.duoc.embotelladora.controller.MainController;
import cl.duoc.embotelladora.dao.DespachoDAO;
import cl.duoc.embotelladora.dao.DespachoJdbcDAO;
import cl.duoc.embotelladora.dao.ProductoDAO;
import cl.duoc.embotelladora.dao.ProductoJdbcDAO;
import cl.duoc.embotelladora.repository.DespachoRepository;
import cl.duoc.embotelladora.repository.ProductoRepository;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        ProductoDAO productoDAO = new ProductoJdbcDAO();
        DespachoDAO despachoDAO = new DespachoJdbcDAO();

        ProductoRepository productoRepository = new ProductoRepository(productoDAO);
        DespachoRepository despachoRepository = new DespachoRepository(despachoDAO, productoRepository);

        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/main-view.fxml"));
        Scene scene = new Scene(loader.load());

        MainController controller = loader.getController();
        controller.inicializarDatos(productoRepository, despachoRepository);

        stage.setTitle("Embotelladora Los Andes - Gestion de Produccion e Inventario");
        stage.setScene(scene);
        stage.show();
    }
}
