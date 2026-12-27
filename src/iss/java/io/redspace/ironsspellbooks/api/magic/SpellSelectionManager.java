package io.redspace.ironsspellbooks.api.magic; import io.redspace.ironsspellbooks.api.spells.*; import java.util.*;
public class SpellSelectionManager { public final List<SelectionOption> all=new ArrayList<>(); public int index=-1;
 public List<SelectionOption> getAllSpells(){return all;} public void makeSelection(int i){index=i;} public int getSpellCount(){return all.size();} public int getGlobalSelectionIndex(){return index;}
 public static class SelectionOption { public SpellData spellData; public String slot; public int slotIndex,globalIndex; public SelectionOption(SpellData d,String s,int i,int g){spellData=d;slot=s;slotIndex=i;globalIndex=g;} public CastSource getCastSource(){return CastSource.SPELLBOOK;} } }
