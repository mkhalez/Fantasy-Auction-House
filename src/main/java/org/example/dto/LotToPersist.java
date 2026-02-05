package org.example.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record LotToPersist(int current_price,
                           @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiration_date,
                           int item_id, int player_id) {}
