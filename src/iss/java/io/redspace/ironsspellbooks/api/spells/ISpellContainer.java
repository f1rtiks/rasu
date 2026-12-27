package io.redspace.ironsspellbooks.api.spells; import java.util.List; import net.minecraft.world.item.*;
public interface ISpellContainer { List<SpellSlot> getActiveSpells();
 static boolean isSpellContainer(ItemStack s){ return s!=null && s.is(Items.MAP) && s.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME); }
 static ISpellContainer get(ItemStack s){ var id=s.getHoverName().getString(); return ()->List.of(new SpellSlot(new SpellData(io.redspace.ironsspellbooks.api.registry.SpellRegistry.getSpell(id),1),0)); } }
