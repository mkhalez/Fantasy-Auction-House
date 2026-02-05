package org.example.dto;

import org.example.entity.Category;
import org.example.tools.Rarity;

import java.util.Set;

public record OneItemToPresent(int id, String name,Rarity rarity,
                               int player_id, boolean isForSale,
                               Set<Category> categories) {}
