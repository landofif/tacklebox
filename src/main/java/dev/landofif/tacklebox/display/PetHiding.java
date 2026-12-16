package dev.landofif.tacklebox.display;

/**
 * "Hide pets": FishOnMC's pet followers are invisible armor stands that hold the pet in their main
 * hand. Server holograms are invisible armor stands too, but hold nothing, so they stay
 * (mixin/EntityRenderManagerMixin).
 */
public final class PetHiding {
    private PetHiding() {}

    public static boolean hides(boolean hidePets, boolean armorStand, boolean invisible, boolean holdsItem) {
        return hidePets && armorStand && invisible && holdsItem;
    }
}
