package org.example.dto;

import org.example.entity.Item;
import java.util.Set;


public record CategoryToPresent(int id, String name,
                                String description,
                                Set<Item> items) {}
