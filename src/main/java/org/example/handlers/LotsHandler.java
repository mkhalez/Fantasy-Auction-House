package org.example.handlers;

import com.fasterxml.jackson.core.io.schubfach.FloatToDecimal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import org.example.dto.BidToPresent;
import org.example.dto.LotToPersist;
import org.example.dto.LotToPresent;
import org.example.entity.Item;
import org.example.entity.Lot;
import org.example.entity.Player;
import org.example.entity.PlayerProfile;
import org.example.tools.HibernateUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.example.tools.Views;

public class LotsHandler implements HttpHandler {
    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule()).disable(SerializationFeature.WRITE_DATE_KEYS_AS_TIMESTAMPS);
    private static final ScheduledExecutorService scheduledExecutor = Executors.newScheduledThreadPool(10);

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String method = httpExchange.getRequestMethod();
            if(method.equals("GET")) {
                httpExchange.getResponseHeaders().add("Content-Type", "application/json");
                httpExchange.sendResponseHeaders(200, 0);
                mapper.writerWithView(Views.ForLot.class).writeValue(httpExchange.getResponseBody(), getLots());
            } else if (method.equals("POST")) {
                LotToPersist lotToPersist = mapper.readValue(httpExchange.getRequestBody(), LotToPersist.class);
                boolean isPersist = persist(lotToPersist);
                httpExchange.getResponseHeaders().add("Content-Type", "text/plain");
                OutputStream os = httpExchange.getResponseBody();
                if(isPersist) {
                    httpExchange.sendResponseHeaders(200, 0);
                    os.write("persist lot".getBytes());
                } else {
                    httpExchange.sendResponseHeaders(202, 0);
                    os.write("this lot is persisted".getBytes());
                }

            } else {
                httpExchange.getResponseHeaders().add("Content-Type", "text/plain");
                httpExchange.sendResponseHeaders(404, -1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            httpExchange.close();
        }
    }

    private List<LotToPresent> getLots() {
        try(EntityManager entityManager = HibernateUtil.getEntityManager()) {
            entityManager.getTransaction().begin();
            String query = "select l from Lot l " +
                    "left join fetch l.item " +
                    "left join fetch l.seller " +
                    "left join fetch l.currentBuyer";

            List<Lot> lots = entityManager.createQuery(query, Lot.class).getResultList();
            List<LotToPresent> lotsToPresent = new ArrayList<>();
            for(var lot : lots) {
                Integer buyerId = lot.getCurrentBuyer() == null ? null : lot.getCurrentBuyer().getId();
                LotToPresent lotToPresent = new LotToPresent(
                        lot.getId(), lot.getCurrentPrice(), lot.getItem().getId(), buyerId,
                        lot.getExpirationDate(), lot.getSeller().getId(),
                        lot.getBids().stream().map(bid -> new BidToPresent(
                                bid.getId(), bid.getAmount(), bid.getBuyer().getId())).toList());
                lotsToPresent.add(lotToPresent);
            }
//            Player player = entityManager.find(Player.class, 11);
//            entityManager.remove(player);
//
//            Lot removerLot = lots.getFirst();
//            entityManager.remove(removerLot);
            entityManager.getTransaction().commit();
            return lotsToPresent;
        }
    }

    private boolean persist(LotToPersist lotToPersist) {
        try (EntityManager entityManager = HibernateUtil.getEntityManager()) {
            entityManager.getTransaction().begin();
            Item item = entityManager.find(Item.class, lotToPersist.item_id());

            Player seller = entityManager.find(Player.class, lotToPersist.player_id());

            if(seller == null || item == null || item.isForSale()) return false;
            Lot lot = new Lot(0, lotToPersist.current_price(), lotToPersist.expiration_date(),
                    item, seller, null, null);

            seller.getItems().remove(item);
            item.setPlayer(null);
            item.setForSale(true);

            entityManager.persist(lot);

            entityManager.flush();

            long delay = ChronoUnit.NANOS.between(LocalDateTime.now(), lot.getExpirationDate());
            if(delay < 0) {
                return false;
            }

            scheduledExecutor.schedule(new ChangeOwner(lot.getId()), delay, TimeUnit.NANOSECONDS);
            entityManager.getTransaction().commit();
            return true;
        }
    }

    private static class ChangeOwner implements Runnable {
        private int lotId;

        public ChangeOwner(int lotId) {
            this.lotId = lotId;
        }

        @Override
        public void run() {
            try (EntityManager entityManager = HibernateUtil.getEntityManager()) {
                EntityTransaction transaction = entityManager.getTransaction();
                try {
                    transaction.begin();
                    Lot lot = entityManager.find(Lot.class, lotId, LockModeType.PESSIMISTIC_WRITE);
                    Item item = lot.getItem();
                    Player buyer = lot.getCurrentBuyer();
                    Player seller = lot.getSeller();
                    if(lot.getCurrentBuyer() == null) {
                        item.setPlayer(seller);
                        seller.getItems().add(item);
                    } else {
                        seller.setGold(seller.getGold() + lot.getCurrentPrice());
                        item.setPlayer(buyer);
                        buyer.getItems().add(item);
                    }
                    entityManager.remove(lot);
                    item.setForSale(false);
                    if(!item.isForSale()) throw new RuntimeException();

                    transaction.commit();
                } catch (Exception e) {
                    if(transaction.isActive()) {
                        transaction.rollback();
                        fullRollback(lotId);
                    }
                }
            }
        }

        public void fullRollback(int LotId) {
            try (EntityManager entityManager = HibernateUtil.getEntityManager()) {
                EntityTransaction transaction = entityManager.getTransaction();
                try {
                    transaction.begin();
                    Lot lot = entityManager.find(Lot.class, lotId);
                    Player seller = lot.getSeller();
                    Player buyer = lot.getCurrentBuyer();

                    seller.getItems().add(lot.getItem());
                    lot.getItem().setPlayer(seller);
                    lot.getItem().setForSale(false);
                    buyer.setGold(buyer.getGold() + lot.getCurrentPrice());
                    transaction.commit();
                } catch (Exception e) {
                    if(transaction.isActive()) transaction.rollback();
                }
            }
        }
    }
}
