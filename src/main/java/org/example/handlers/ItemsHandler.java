package org.example.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.example.dto.ItemsToPresent;
import org.example.dto.OneItemToPresent;
import org.example.entity.Item;
import org.example.entity.Lot;
import org.example.entity.Player;
import org.example.tools.HibernateUtil;
import org.example.tools.Views;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;

public class ItemsHandler implements HttpHandler {
    private static final ObjectMapper mapper = new ObjectMapper();
    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String method = httpExchange.getRequestMethod();
            String path = httpExchange.getRequestURI().getPath();
            int idFromPath = getOnePlayerId(path);
            if(method.equals("GET") && path.equals("/items")) {
                httpExchange.getResponseHeaders().add("Content-Type", "application/json");
                httpExchange.sendResponseHeaders(200, 0);

                List<ItemsToPresent> items = getItems();
                mapper.writerWithView(Views.ForGettingCategories.class).writeValue(httpExchange.getResponseBody(), items);
            } else if(method.equals("GET") && idFromPath != -1) {
                getItem(idFromPath).ifPresentOrElse(item -> displayItem(item, httpExchange),
                        () -> displayThatItemIsNull(httpExchange));
            }
        } catch (JsonProcessingException e) {
            httpExchange.sendResponseHeaders(400, -1);
        } catch (Exception e) {
            httpExchange.sendResponseHeaders(500, -1);
        } finally {
            httpExchange.close();
        }
    }

    private void displayItem(OneItemToPresent item, HttpExchange httpExchange)  {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "application/json");
            httpExchange.sendResponseHeaders(200, 0);
            mapper.writerWithView(Views.ForGettingCategories.class).writeValue(httpExchange.getResponseBody(), item);
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }

    private void displayThatItemIsNull(HttpExchange httpExchange) {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            httpExchange.sendResponseHeaders(404, 0);
            OutputStream os = httpExchange.getResponseBody();
            os.write("item is not found".getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private List<ItemsToPresent> getItems() {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            EntityTransaction transaction = entityManager.getTransaction();
            try {
                transaction.begin();
                List<Item> items = entityManager.createQuery(
                        "select i from Item i " +
                                "left join fetch i.player " +
                                "left join fetch i.categories", Item.class).getResultList();
                transaction.commit();

                return items.stream().map(i -> new ItemsToPresent(i.getId(), i.getName(), i.getRarity(),
                        i.getPlayer().getId(), i.isForSale(), i.getCategories())).toList();

            } catch (Exception e) {
                if(transaction.isActive()) transaction.rollback();
                e.printStackTrace();
                throw new RuntimeException(e);
            }

        }
    }

    private int getOnePlayerId(String path) {
        try {
            String idStr = path.substring(path.lastIndexOf("/") + 1);
             int id = Integer.parseInt(idStr);
             return id > 0 ? id : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private Optional<OneItemToPresent> getItem(int id) {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            String query = "select i from Item i " +
                    "left join fetch i.player " +
                    "left join fetch i.categories " +
                    "where i.id=:id";
            Item item = entityManager.createQuery(query, Item.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
            if(item != null) {
                return Optional.of(new OneItemToPresent(item.getId(), item.getName(), item.getRarity(),
                        item.getPlayer().getId(), item.isForSale(), item.getCategories()));
            }
            return Optional.empty();
        }
    }
}
