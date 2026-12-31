package com.nick1416.wormholetech.knowledge;

import com.nick1416.wormholetech.ModConfig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player knowledge, saved with the world (overworld map storage), so it is independent of any
 * Repository block. Per player: "Planets" {key: progress ticks} for found planets, "Tech" {key: 1},
 * "Clues" {key: 1} for Digital Tablet notes, and "RepoLinked" (boolean) for portable Repository access.
 */
public class KnowledgeData extends WorldSavedData {
    public static final String NAME = "wormholetech_knowledge";
    private final Map<UUID, NBTTagCompound> players = new HashMap<>();

    public KnowledgeData() { super(NAME); }
    public KnowledgeData(String n) { super(n); }

    public static KnowledgeData get(World w) {
        MapStorage s = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0).getMapStorage() : w.getMapStorage();
        KnowledgeData d = (KnowledgeData) s.getOrLoadData(KnowledgeData.class, NAME);
        if (d == null) { d = new KnowledgeData(); s.setData(NAME, d); }
        return d;
    }

    public static int fullTicks() { return Math.max(20, ModConfig.repositoryResearchTicks); }

    private NBTTagCompound of(UUID id) { return players.computeIfAbsent(id, k -> new NBTTagCompound()); }
    private NBTTagCompound sub(UUID id, String key) {
        NBTTagCompound p = of(id);
        if (!p.hasKey(key)) p.setTag(key, new NBTTagCompound());
        return p.getCompoundTag(key);
    }

    /** Mark a planet found; returns true if it was new. */
    public boolean findPlanet(UUID id, int planet) {
        NBTTagCompound pl = sub(id, "Planets");
        if (pl.hasKey(Planets.KEYS[planet])) return false;
        pl.setInteger(Planets.KEYS[planet], 0);
        markDirty();
        return true;
    }

    /** Add research ticks to a planet (finding it if needed). */
    public void addProgress(UUID id, int planet, int ticks) {
        findPlanet(id, planet);
        NBTTagCompound pl = sub(id, "Planets");
        String k = Planets.KEYS[planet];
        int v = pl.getInteger(k);
        if (v >= fullTicks()) return;
        pl.setInteger(k, Math.min(fullTicks(), v + ticks));
        markDirty();
    }

    /** Ascension percent (0..100) of a player. */
    public int ascension(UUID id) { return of(id).getInteger("Ascension"); }

    /** Raise a player's ascension to at least pct. */
    public void ascendTo(UUID id, int pct) {
        if (ascension(id) >= pct) return;
        of(id).setInteger("Ascension", Math.min(100, pct));
        markDirty();
    }

    /** Set research of a planet to pct (0..100), finding it if needed. */
    public void setPercent(UUID id, int planet, int pct) {
        findPlanet(id, planet);
        sub(id, "Planets").setInteger(Planets.KEYS[planet], (int) Math.ceil(fullTicks() * Math.max(0, Math.min(100, pct)) / 100.0));
        markDirty();
    }

    /** Research percent (0..100) of a planet, 0 if not found. */
    public int percent(UUID id, int planet) {
        NBTTagCompound pl = sub(id, "Planets");
        String k = Planets.KEYS[planet];
        return pl.hasKey(k) ? (int) Math.floor(100.0 * pl.getInteger(k) / fullTicks()) : 0;
    }

    public boolean discover(UUID id, String tech) {
        NBTTagCompound t = sub(id, "Tech");
        if (t.hasKey(tech)) return false;
        t.setBoolean(tech, true);
        markDirty();
        return true;
    }

    public boolean hasTech(UUID id, String tech) {
        return sub(id, "Tech").getBoolean(tech);
    }

    public NBTTagCompound clueWeb(UUID id) {
        NBTTagCompound p=of(id);
        if(ClueWeb.initialize(p,false)) markDirty();
        return p.getCompoundTag("ClueWeb");
    }

    /** Unlock a Digital Tablet field clue; returns true if newly unlocked. */
    public boolean unlockClue(UUID id, String clue) {
        if (TabletClues.isStarter(clue)) return false;
        NBTTagCompound cl = sub(id, "Clues");
        if (cl.getBoolean(clue)) return false;
        cl.setBoolean(clue, true);
        markDirty();
        return true;
    }

    public boolean hasClue(UUID id, String clue) {
        return TabletClues.isStarter(clue) || sub(id, "Clues").getBoolean(clue);
    }

    /** Whether the player has linked their Digital Tablet to a Repository of Knowledge. */
    public boolean isRepoLinked(UUID id) {
        return of(id).getBoolean("RepoLinked");
    }

    /** Link the player's Digital Tablet to the Repository of Knowledge; returns true if newly linked. */
    public boolean linkRepo(UUID id) {
        NBTTagCompound p = of(id);
        if (p.getBoolean("RepoLinked")) return false;
        p.setBoolean("RepoLinked", true);
        p.setBoolean("RepoNew", true);
        markDirty();
        return true;
    }

    public boolean clearRepoNew(UUID id) {
        NBTTagCompound p=of(id);
        if(!p.getBoolean("RepoNew"))return false;
        p.removeTag("RepoNew");
        markDirty();
        return true;
    }

    public NBTTagCompound addresses(UUID id) { return sub(id, "Addresses"); }
    public boolean addressesMigrated(UUID id) { return of(id).getBoolean("AddressesMigrated"); }
    public void setAddressesMigrated(UUID id) {
        if (!addressesMigrated(id)) { of(id).setBoolean("AddressesMigrated", true); markDirty(); }
    }

    public NBTTagCompound transmissions(UUID id) { return sub(id, "Transmissions"); }
    public NBTTagCompound echoData(UUID id) { return sub(id, "Echoes"); }
    public boolean transmissionsInitialized(UUID id) { return of(id).getBoolean("TransmissionsInitialized"); }
    public void setTransmissionsInitialized(UUID id) {
        if (!of(id).getBoolean("TransmissionsInitialized")) {
            of(id).setBoolean("TransmissionsInitialized", true);
            markDirty();
        }
    }

    /** Snapshot for the client GUI: Planets {key: percent}, Tech {key}, Clues {key}, Ascension, RepoLinked. */
    public NBTTagCompound clientView(UUID id) {
        NBTTagCompound out = new NBTTagCompound(), pl = new NBTTagCompound();
        NBTTagCompound src = sub(id, "Planets");
        for (String k : src.getKeySet()) pl.setInteger(k, (int) Math.floor(100.0 * src.getInteger(k) / fullTicks()));
        out.setTag("Planets", pl);
        out.setTag("Tech", sub(id, "Tech").copy());
        out.setTag("Clues", sub(id, "Clues").copy());
        ClueWeb.migrateAcquisitionMethods(this, id);
        out.setTag("ClueWeb", ClueWeb.client(clueWeb(id)));
        out.setInteger("Ascension", ascension(id));
        out.setBoolean("RepoLinked", isRepoLinked(id));
        out.setTag("Addresses", addresses(id).copy());
        out.setBoolean("RepoNew", of(id).getBoolean("RepoNew"));
        out.setTag("Transmissions", transmissions(id).copy());
        TabletEchoes.writeClient(this, id, out);
        return out;
    }

    @Override
    public void readFromNBT(NBTTagCompound c) {
        players.clear();
        for (String k : c.getKeySet()) {
            try {
                UUID id=UUID.fromString(k);
                NBTTagCompound player=c.getCompoundTag(k);
                if(ClueWeb.initialize(player,true)) markDirty();
                players.put(id, player);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound c) {
        for (Map.Entry<UUID, NBTTagCompound> e : players.entrySet()) c.setTag(e.getKey().toString(), e.getValue());
        return c;
    }
}
