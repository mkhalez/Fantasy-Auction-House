package org.example.dto;

import org.example.entity.Item;
import org.example.entity.PlayerProfile;

import java.util.List;

public record PlayersToPresent(int id, String nickname, double gold,
                               PlayerProfile profile, List<Item> items) {
}
