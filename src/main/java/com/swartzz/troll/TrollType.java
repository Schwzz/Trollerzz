package com.swartzz.troll;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
public enum TrollType {

    FLIP("Flip", "COMPASS", Arrays.asList(
            "&7Flips the player's view &f180°",
            "&7whenever they interact with any block."
    )),
    TNT("TNT Rain", "TNT", Arrays.asList(
            "&7Primed TNT spawns near",
            "&7the player with a flashing fuse.",
            "&7It vanishes without exploding."
    )),
    LUCK("Bad Luck", "POISONOUS_POTATO", Arrays.asList(
            "&7Ores drop &fpoisonous potatoes",
            "&7instead of normal drops."
    )),
    STICKY("Sticky Fingers", "SLIME_BALL", Arrays.asList(
            "&7Items cannot be moved",
            "&7in the player's inventory."
    )),
    SOUND("Haunted Sounds", "NOTE_BLOCK", Arrays.asList(
            "&7Random ambient sounds",
            "&7play every &f30 seconds&7."
    )),
    HAUNT("Haunt", "VILLAGER_SPAWN_EGG", Arrays.asList(
            "&7A stalker villager follows",
            "&7the player, plays a &fscream",
            "&7and vanishes when looked at."
    )),
    HOTBAR_SHUFFLE("Hotbar Shuffle", "CHEST", Arrays.asList(
            "&7Randomly rearranges",
            "&7the player's hotbar",
            "&7after &f4 slot changes&7."
    )),
    SHIELD_DROP("Shield Drop", "SHIELD", Arrays.asList(
            "&7Forces the player to drop",
            "&7their shield the moment",
            "&7they try to block with it."
    )),
    GAPPLE_TRAP("Gapple Trap", "GOLDEN_APPLE", Arrays.asList(
            "&7Applies &fBlindness &7and &fWeakness",
            "&7when the player eats a",
            "&7Golden Apple or Golden Carrot."
    )),
    VEGETARIAN_CURSE("Vegetarian Curse", "DRIED_KELP", Arrays.asList(
            "&7Replaces any meat the player",
            "&7eats with &fDried Kelp&7",
            "&7the moment they finish eating."
    )),
    FAKE_DEATH("Fake Death", "SKELETON_SKULL", Arrays.asList(
            "&7Broadcasts a fake death message",
            "&7every &f30 seconds&7 as if the",
            "&7player was slain. Only they are hidden."
    )),
    GRAVITY_FLIP("Gravity Flip", "FEATHER", Arrays.asList(
            "&7Launches the player into the air",
            "&7every few seconds, causing",
            "&7them to take fall damage on landing."
    )),
    PHANTOM_INVENTORY("Phantom Inventory", "ENDER_CHEST", Arrays.asList(
            "&7Instantly closes the player's",
            "&7inventory every time they open it,",
            "&7making item management impossible."
    )),
    PHANTOM_LOOT("Phantom Loot", "DIAMOND", Arrays.asList(
            "&7Fake diamonds or emeralds appear",
            "&7nearby, then vanish when the player",
            "&7gets close or tries to pick them up."
    )),
    FAKE_THREAT("Fake Threat", "WITHER_SKELETON_SKULL", Arrays.asList(
            "&7Shows a target-only Wither or Raid",
            "&7warning boss bar with a scary sound.",
            "&7No boss or raid actually spawns."
    )),
    CHICKEN_STALKER("Chicken Stalker", "CHICKEN_SPAWN_EGG", Arrays.asList(
            "&7Invisible chickens follow and cluck.",
            "&7Every meal adds one, up to &f10&7."
    )),
    PERSONAL_RAIN("Personal Rainstorm", "WATER_BUCKET", Arrays.asList(
            "&7A relentless personal rainstorm",
            "&7with frequent thunder and lightning sounds."
    ));

    private final String displayName;
    private final String materialName;
    private final List<String> description;

    TrollType(String displayName, String materialName, List<String> description) {
        this.displayName = displayName;
        this.materialName = materialName;
        this.description = description;
    }
}