package dev.cisternworks;

import mezz.jei.api.*;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static dev.cisternworks.Cisternworks.*;

@JeiPlugin
public class Jei implements IModPlugin {
    public ResourceLocation getPluginUid(){return id("recipes");}
    public void registerRecipes(IRecipeRegistration r){
        for(Kind k:Kind.values()){
            if(k.machine()||k.flushable()||k.tap()||k==Kind.SEPTIC_TANK||k==Kind.BATHTUB)
                r.addIngredientInfo(k.block(),Component.translatable("guide.cisternworks."+(k.machine()?k.key():k.flushable()?"toilet":"plumbing")));
        }
        r.addIngredientInfo(BUCKET.get(),Component.translatable("guide.cisternworks.sewage_treatment_machine"));
    }
}
