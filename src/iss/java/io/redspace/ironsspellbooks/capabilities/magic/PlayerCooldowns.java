package io.redspace.ironsspellbooks.capabilities.magic; import java.util.*;
public class PlayerCooldowns { final Map<String,CooldownInstance> m=new HashMap<>(); public Map<String,CooldownInstance> getSpellCooldowns(){return m;} }
