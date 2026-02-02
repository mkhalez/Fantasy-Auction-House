package org.example.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import jakarta.persistence.EntityManager;
import org.example.dto.CategoriesToPresent;
import org.example.dto.CategoryToPresent;
import org.example.entity.Category;
import org.example.tools.HibernateUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;

import org.example.tools.Views;

public class CategoriesHandler implements HttpHandler {
    private static final ObjectMapper mapper = new ObjectMapper();
    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
         try {
            String method = httpExchange.getRequestMethod();
            String path = httpExchange.getRequestURI().getPath();
            int id = getId(path);

            if (method.equals("GET") && path.equals("/categories")) {
                httpExchange.getResponseHeaders().add("Content-Type", "application/json");
                httpExchange.sendResponseHeaders(200, 0);

                mapper.writerWithView(Views.ForGettingItems.class).writeValue(httpExchange.getResponseBody(), getCategories());
            } else if(method.equals("GET") && id != -1) {
                getCategory(id).ifPresentOrElse(category -> displayCategory(category, httpExchange),
                        () -> displayFactThatCategoryIsNull(httpExchange));
             } else {
                httpExchange.sendResponseHeaders(405, -1);
            }
        } catch (JsonProcessingException e) {
            httpExchange.sendResponseHeaders(400, -1);
        } catch (Exception e) {
            httpExchange.sendResponseHeaders(500, -1);
        } finally {
            httpExchange.close();
        }
    }

    private void displayCategory(CategoryToPresent category, HttpExchange httpExchange) {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "application/json");
            httpExchange.sendResponseHeaders(200, 0);
            mapper.writerWithView(Views.ForGettingItems.class).writeValue(httpExchange.getResponseBody(), category);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void displayFactThatCategoryIsNull(HttpExchange httpExchange) {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "text/plain");
            httpExchange.sendResponseHeaders(200, 0);
            OutputStream os = httpExchange.getResponseBody();
            os.write("catagory is not found".getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private List<CategoriesToPresent> getCategories() {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            String query = "select c from Category c " +
                    "left join fetch c.items";

            List<Category> categories = entityManager.createQuery(query, Category.class).getResultList();

            return categories.stream().map(c -> new CategoriesToPresent(c.getId(),
                    c.getName(), c.getDescription(), c.getItems())).toList();

        }
    }

    private Optional<CategoryToPresent> getCategory(int id) {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            String query = "select c from Category c " +
                    "left join fetch c.items " +
                    "where c.id=:id";
            Category category = entityManager.createQuery(query, Category.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
            if(category != null) {
                return Optional.of(new CategoryToPresent(category.getId(), category.getName(),
                        category.getDescription(), category.getItems()));
            }

            return Optional.empty();
        }
    }

    private int getId(String path) {
        try {
            String idStr = path.substring(path.lastIndexOf("/") + 1);
            int id = Integer.parseInt(idStr);
            return id > 0 ? id : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
