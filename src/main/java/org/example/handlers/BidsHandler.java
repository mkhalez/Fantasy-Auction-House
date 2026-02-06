package org.example.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import org.example.dto.BidToPersist;
import org.example.entity.Bid;
import org.example.entity.Lot;
import org.example.entity.Player;
import org.example.tools.HibernateUtil;

import java.io.IOException;

public class BidsHandler implements HttpHandler {
    private static final ObjectMapper mapper = new ObjectMapper();
    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        String method = httpExchange.getRequestMethod();

        if(method.equals("POST")) {
            BidToPersist bidToPersist = mapper.readValue(httpExchange.getRequestBody(), BidToPersist.class);
            persist(bidToPersist);
            httpExchange.sendResponseHeaders(200, -1);
        }
    }


    private String persist(BidToPersist bidToPersist) {
        try (EntityManager entityManager = HibernateUtil.getEntityManager()) {
            EntityTransaction transaction = entityManager.getTransaction();
            try {
                transaction.begin();
                Player buyer = entityManager.find(
                        Player.class,
                        bidToPersist.buyerId(),
                        LockModeType.PESSIMISTIC_WRITE);
                Lot lot = entityManager.find(
                        Lot.class,
                        bidToPersist.lotId(),
                        LockModeType.PESSIMISTIC_WRITE);

                if(lot == null || buyer == null) {
                    transaction.rollback();
                    return "Buyer or Lot is not found";
                }
                if(buyer.getGold() < bidToPersist.amount()) {
                    transaction.rollback();
                    return "Buyer has not enough gold to this transaction";
                }
                if((bidToPersist.amount() <= lot.getCurrentPrice() && lot.getCurrentBuyer() != null)
                || (bidToPersist.amount() < lot.getCurrentPrice() && lot.getCurrentBuyer() == null)) {
                    transaction.rollback();
                    return "Amount is less than current price";
                }

                Player formerCustomer = lot.getCurrentBuyer();
                if(formerCustomer != null) {
                    formerCustomer.setGold(formerCustomer.getGold() + lot.getCurrentPrice());
                }

                buyer.setGold(buyer.getGold() - bidToPersist.amount());
                lot.setCurrentPrice(bidToPersist.amount());
                lot.setCurrentBuyer(buyer);
                Bid bid = new Bid(0, bidToPersist.amount(), buyer, lot);
                lot.addBid(bid);
                entityManager.persist(bid);

                transaction.commit();
            } catch (Exception e) {
                if(transaction.isActive())  transaction.rollback();
                return "some problem to persists";
            }
        }
        return "bid is persist";
    }
}
