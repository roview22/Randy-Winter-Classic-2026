package org.roview.randywinterclassic26.charm;

/**
 * Treasure items with a rarity (charms and Shrimp Fragments): dropped, they never despawn, can't be destroyed,
 * are rescued from the void, and glow with their rarity's particles.
 */
public interface RarityItem {
	CharmRarity rarity();
}
