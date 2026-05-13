package net.minecraft.world.item.trading;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public class MerchantOffers extends ArrayList<MerchantOffer> {
  public static final Codec<MerchantOffers> CODEC = MerchantOffer.CODEC.listOf().optionalFieldOf("Recipes", List.of())
    .xmap(MerchantOffers::new, Function.identity())
    .codec();
  
  public static final StreamCodec<RegistryFriendlyByteBuf, MerchantOffers> STREAM_CODEC = MerchantOffer.STREAM_CODEC.apply(ByteBufCodecs.collection(MerchantOffers::new));
  
  public MerchantOffers() {}
  
  private MerchantOffers(int initialCapacity) {
    super(initialCapacity);
  }
  
  private MerchantOffers(Collection<MerchantOffer> offers) {
    super(offers);
  }
  
  public MerchantOffer getRecipeFor(ItemStack buyA, ItemStack buyB, int selectionHint) {
    if (selectionHint > 0 && selectionHint < size()) {
      MerchantOffer offer = get(selectionHint);
      if (offer.satisfiedBy(buyA, buyB))
        return offer; 
      return null;
    } 
    for (int i = 0; i < size(); i++) {
      MerchantOffer offer = get(i);
      if (offer.satisfiedBy(buyA, buyB))
        return offer; 
    } 
    return null;
  }
  
  public MerchantOffers copy() {
    MerchantOffers offers = new MerchantOffers(size());
    for (MerchantOffer offer : (Iterable<MerchantOffer>)this)
      offers.add(offer.copy()); 
    return offers;
  }
}
