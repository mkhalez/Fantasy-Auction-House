package org.example.dto;

import org.example.entity.Item;

import java.util.Set;

public record CategoriesToPresent(int id, String name,
                                  String description,
                                  Set<Item> items) {}