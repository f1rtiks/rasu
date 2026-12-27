package ua.rasy;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import ua.rasy.folk.craft.*;
import ua.rasy.folk.magic.*;
import ua.rasy.folk.sky.*;
import ua.rasy.folk.space.*;
import ua.rasy.mavka.Mavka;
import ua.rasy.upyr.Upyr;

/** Раси, у які вже можна грати. */
public final class Kins {
    public static final List<Kin> ALL = List.of(Upyr.KIN, Mavka.KIN, Molfar.KIN, Vovkulaka.KIN, Chuhaister.KIN, Moroznyk.KIN, Chort.KIN,
            Avtomat.KIN, Hremlin.KIN, Domovyk.KIN, Koval.KIN, Parovyk.KIN,
            Korsar.KIN, Hryfon.KIN, Hromovyk.KIN, Levitan.KIN, Zorianyn.KIN, Selenit.KIN, Porozhniak.KIN, Magmar.KIN);

    /** Раса з таким номером у races.json або null, якщо вона ще не готова. */
    public static Kin at(int index) {
        for (Kin k : ALL) if (k.index == index) return k;
        return null;
    }

    public static Kin named(String id) {
        for (Kin k : ALL) if (k.id.equals(id)) return k;
        return null;
    }

    public static Kin of(Collection<ResourceLocation> origins) {
        for (ResourceLocation o : origins) if (o.getNamespace().equals(Rasy.ID)) for (Kin k : ALL) if (k.tier(o) > 0) return k;
        return null;
    }

    public static Kin of(ServerPlayer p) { return of(NeoOriginsAPI.getOrigins(p).values()); }

    private Kins() {}
}
