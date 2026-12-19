package org.roview.randywinterclassic26.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Screen position, for the ender chest button and the satchel panel (the recipe book moves it). */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int randywinterclassic26$getLeftPos();

	@Accessor("topPos")
	int randywinterclassic26$getTopPos();
}
