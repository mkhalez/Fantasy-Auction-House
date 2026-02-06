package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.example.entity.Player;

import java.time.LocalDateTime;
import java.util.List;

public record LotToPresent(int id, int currentPrice, int itemId,
                           Integer currentBuyerId,
                           @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
                           LocalDateTime expirationDate,
                           int sellerId, List<BidToPresent> bids) {}
