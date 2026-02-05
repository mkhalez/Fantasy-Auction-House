package org.example;

import com.sun.net.httpserver.HttpServer;
import org.example.handlers.CategoriesHandler;
import org.example.handlers.ItemsHandler;
import org.example.handlers.LotsHandler;
import org.example.handlers.PlayersHandler;

import java.io.IOException;
import java.net.InetSocketAddress;

public class HttpServerExecutor {
    public static void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 10);
        server.createContext("/players", new PlayersHandler());
        server.createContext("/items", new ItemsHandler());
        server.createContext("/categories", new CategoriesHandler());
        server.createContext("/lots", new LotsHandler());

        server.start();
    }
}
