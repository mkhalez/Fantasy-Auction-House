package org.example.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.example.dto.OnePlayerToPresent;
import org.example.dto.PlayersToPresent;
import org.example.entity.Category;
import org.example.entity.Item;
import org.example.entity.Player;
import org.example.tools.HibernateUtil;
import org.example.tools.Views;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class PlayersHandler implements HttpHandler {
    private static final ObjectMapper mapper = new ObjectMapper();
    @Override
    public void handle(HttpExchange httpExchange) throws IOException{
        try {
            String method = httpExchange.getRequestMethod();
            String path = httpExchange.getRequestURI().getPath();
            int idFromPath = GetOnePlayerId(path);

            if (method.equals("POST") && path.equals("/players")) {
                Player player = mapper.readValue(httpExchange.getRequestBody(), Player.class);
                persist(player);

                httpExchange.sendResponseHeaders(201, 0);
                Integer playerId = player.getId();

                mapper.writeValue(httpExchange.getResponseBody(), Map.of("player_id", playerId));

            } else if (method.equals("GET") && path.equals("/players")) {

                httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                httpExchange.sendResponseHeaders(200, 0);

                mapper.writerWithView(Views.ForGettingCategories.class).writeValue(httpExchange.getResponseBody(), getPlayers());
            } else if(method.equals("GET") && idFromPath != -1 ) {
                getPLayer(idFromPath).ifPresentOrElse(player -> displayPlayer(player, httpExchange),
                        () -> displayFactThatPlayerIsNull(httpExchange));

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

    private void displayPlayer(OnePlayerToPresent player, HttpExchange httpExchange) {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            httpExchange.sendResponseHeaders(200, 0);
            mapper.writerWithView(Views.ForGettingCategories.class).writeValue(httpExchange.getResponseBody(), player);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    private void displayFactThatPlayerIsNull(HttpExchange httpExchange) {
        try {
            httpExchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            httpExchange.sendResponseHeaders(404, 0);
            OutputStream os = httpExchange.getResponseBody();
            os.write("player is not found".getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private void persist(Player player) {

        EntityTransaction transaction = null;

        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            transaction = entityManager.getTransaction();
            transaction.begin();
            if(player.getProfile() != null) {
                player.getProfile().setId(null);
            }
            if(player.getItems() != null) {
                for(Item item : player.getItems()) {
                    item.setPlayer(player);
                    item.setForSale(false);
                    Set<Category> categories = item.getCategories();
                    for(var category : categories) {
                        category.addItem(item);
                    }
                }
            }
            player.setId(null);
            entityManager.persist(player);
            transaction.commit();
        } catch(Exception e) {
            e.printStackTrace();
            if(transaction != null && transaction.isActive()) {
                transaction.rollback();

            }
        }
    }

    private List<PlayersToPresent> getPlayers() {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            List<Player> players = entityManager.createQuery(
                    "select p from Player p " +
                            "left join fetch p.profile " +
                            "left join fetch p.items", Player.class).getResultList();
            for(var player : players) {
                for (var item : player.getItems()) {
                    item.getCategories().size();
                }
            }
            return players.stream().map(p -> new PlayersToPresent(p.getId(),
                    p.getNickname(), p.getGold(), p.getProfile(),
                    p.getItems())).toList();
        }
    }

    private int  GetOnePlayerId(String path) {
        try {
            String idStr = path.substring(path.lastIndexOf("/") + 1);
            int id = Integer.parseInt(idStr);
            return id > 0 ? id : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private Optional<OnePlayerToPresent> getPLayer (int id) {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            String query = "select p from Player p " +
                    "left join fetch p.profile " +
                    "left join fetch p.items " +
                    "where p.id = :id";
            Player player = entityManager.createQuery(query, Player.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);
            if(player != null) {
                for(var item : player.getItems()) {
                    item.getCategories().size();
                }
                return Optional.of(new OnePlayerToPresent(player.getId(), player.getNickname(),
                        player.getGold(), player.getProfile(), player.getItems()));
            }

            return Optional.empty();
        }
    }
}
