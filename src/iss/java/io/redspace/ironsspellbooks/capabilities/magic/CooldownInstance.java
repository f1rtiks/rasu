package io.redspace.ironsspellbooks.capabilities.magic;
public class CooldownInstance { final int all,left; public CooldownInstance(int all,int left){this.all=all;this.left=left;} public int getCooldownRemaining(){return left;} public int getSpellCooldown(){return all;} }
