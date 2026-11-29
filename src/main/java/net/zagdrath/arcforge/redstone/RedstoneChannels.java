/*
 * Copyright (c) 2026 Zagdrath
 * SPDX-License-Identifier: MIT
 */

package net.zagdrath.arcforge.redstone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zagdrath.arcforge.Arcforge;
import net.zagdrath.arcforge.blockentity.redstone.RedstoneLinkBlockEntity;
import net.zagdrath.arcforge.config.ArcforgeConfig;
import net.zagdrath.arcforge.quantum.Frequency;

// Every Redstone Link channel on the server, saved once for the whole server. A channel is only a name: public (anyone may
// use it) or private (its owner and the players they trust at a Security Terminal), keyed and checked exactly as a
// Quantum Tunnel frequency (Frequency.Key, Frequency.canUse). It holds no buffer and no signal: what's saved is the list.
//
// While the server runs it also keeps, unsaved, which loaded Links are on each channel: the senders with the strength
// each sends, and the receivers. Everything is driven by events, never polled:
// - a sender whose input changes (RedstoneLinkBlockEntity.readInput) sets its strength here;
// - a Link that loads, unloads, is placed, broken, switched or moved to another channel joins or leaves;
// - each of these marks its channel dirty, and once a tick (flush, from the server tick) every dirty channel tells each
//   of its loaded receivers the strongest signal from the senders in its range.
// A receiver that powers a block feeding a sender on its own channel can't race: a change it causes is only seen on the
// next tick's flush, and a sender that reads the same strength again changes nothing, so the loop settles.
public class RedstoneChannels extends SavedData {
    // A channel as saved: its key and who made it (they may delete it).
    public record Channel(Frequency.Key key, UUID creator, String creatorName) {
        public static final Codec<Channel> CODEC = RecordCodecBuilder.create(i -> i.group(
                Frequency.Key.CODEC.fieldOf("key").forGetter(Channel::key),
                UUIDUtil.CODEC.fieldOf("creator").forGetter(Channel::creator),
                Codec.STRING.optionalFieldOf("creator_name", "").forGetter(Channel::creatorName))
                .apply(i, Channel::new));

        public boolean canUse(UUID player, MinecraftServer server) {
            return Frequency.canUse(key, player, server);
        }
    }

    private static final Codec<RedstoneChannels> CODEC = Channel.CODEC.listOf()
            .xmap(RedstoneChannels::new, channels -> List.copyOf(channels.channels.values()));
    public static final SavedDataType<RedstoneChannels> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Arcforge.MODID, "redstone_channels"), RedstoneChannels::new, CODEC);

    // The loaded Links on one channel (never saved).
    private static final class Live {
        final Map<GlobalPos, Integer> senders = new HashMap<>();
        final Set<GlobalPos> receivers = new LinkedHashSet<>();
    }

    private final Map<Frequency.Key, Channel> channels = new LinkedHashMap<>();
    private final Map<Frequency.Key, Live> live = new HashMap<>();
    private final Set<Frequency.Key> dirty = new LinkedHashSet<>();

    public RedstoneChannels() {
        this(List.of());
    }

    private RedstoneChannels(List<Channel> saved) {
        for (Channel channel : saved) {
            channels.put(channel.key(), channel);
        }
    }

    public static RedstoneChannels get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    // --- The list ---

    public @Nullable Channel get(Frequency.Key key) {
        return channels.get(key);
    }

    // Makes a channel (if there's none by that key), owned by creator for deleting.
    public Channel create(Frequency.Key key, UUID creator, String creatorName) {
        Channel existing = channels.get(key);
        if (existing != null) {
            return existing;
        }
        Channel channel = new Channel(key, creator, creatorName);
        channels.put(key, channel);
        setDirty();
        // Links already set to this name (it was deleted and made again) come back on.
        dirty.add(key);
        return channel;
    }

    // Deletes a channel: the Links on it stay set to its name but do nothing (their receivers fall to 0).
    public boolean remove(Frequency.Key key) {
        boolean removed = channels.remove(key) != null;
        if (removed) {
            setDirty();
            dirty.add(key);
        }
        return removed;
    }

    public int countCreatedBy(UUID player) {
        return (int) channels.values().stream().filter(channel -> channel.creator().equals(player)).count();
    }

    // The channels a player may use: every public one, then the private ones they own or are trusted with; by name.
    public List<Channel> usableBy(UUID player, MinecraftServer server) {
        List<Channel> usable = new ArrayList<>();
        for (Channel channel : channels.values()) {
            if (channel.canUse(player, server)) {
                usable.add(channel);
            }
        }
        usable.sort(Comparator.comparing((Channel channel) -> channel.key().isPrivate())
                .thenComparing(channel -> channel.key().name().toLowerCase(Locale.ROOT)));
        return usable;
    }

    // --- Live Links ---

    // A Link joins its channel as a sender (sending strength) or a receiver. A Link joins one channel at a time.
    public void join(Frequency.Key key, GlobalPos pos, boolean sender, int strength) {
        Live links = live.computeIfAbsent(key, k -> new Live());
        if (sender) {
            links.receivers.remove(pos);
            links.senders.put(pos, strength);
        } else {
            links.senders.remove(pos);
            links.receivers.add(pos);
        }
        dirty.add(key);
    }

    public void leave(Frequency.Key key, GlobalPos pos) {
        Live links = live.get(key);
        if (links == null) {
            return;
        }
        boolean wasSender = links.senders.remove(pos) != null;
        links.receivers.remove(pos);
        if (links.senders.isEmpty() && links.receivers.isEmpty()) {
            live.remove(key);
        }
        if (wasSender) {
            dirty.add(key);
        }
    }

    // A sender's input changed: its channel's receivers hear of it at the next flush.
    public void send(Frequency.Key key, GlobalPos pos, int strength) {
        Live links = live.get(key);
        if (links == null || !links.senders.containsKey(pos)) {
            join(key, pos, true, strength);
            return;
        }
        Integer before = links.senders.put(pos, strength);
        if (before == null || before != strength) {
            dirty.add(key);
        }
    }

    // The strongest signal on the channel from any loaded sender, anywhere (what the GUI shows).
    public int strength(Frequency.Key key) {
        Live links = live.get(key);
        if (links == null || !channels.containsKey(key)) {
            return 0;
        }
        return links.senders.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    public int senderCount(Frequency.Key key) {
        Live links = live.get(key);
        return links == null ? 0 : links.senders.size();
    }

    public int receiverCount(Frequency.Key key) {
        Live links = live.get(key);
        return links == null ? 0 : links.receivers.size();
    }

    // What a receiver at pos hears: the strongest loaded sender in range (0 if none, or if the channel is gone).
    public int strengthFor(Frequency.Key key, GlobalPos receiver) {
        Live links = live.get(key);
        if (links == null || !channels.containsKey(key)) {
            return 0;
        }
        int best = 0;
        for (Map.Entry<GlobalPos, Integer> sender : links.senders.entrySet()) {
            if (sender.getValue() > best && inRange(sender.getKey(), receiver)) {
                best = sender.getValue();
            }
        }
        return best;
    }

    // Whether any loaded sender on the channel is in range of a receiver at pos (Jade says "out of range" if not).
    public boolean anySenderInRange(Frequency.Key key, GlobalPos receiver) {
        Live links = live.get(key);
        return links != null && links.senders.keySet().stream().anyMatch(sender -> inRange(sender, receiver));
    }

    // Within redstoneLink.range of each other (0: anywhere in the dimension); in another dimension only with
    // redstoneLink.crossDimension.
    public static boolean inRange(GlobalPos a, GlobalPos b) {
        return inRange(a, b, ArcforgeConfig.REDSTONE_LINK_RANGE.getAsInt(), ArcforgeConfig.REDSTONE_LINK_CROSS_DIMENSION.getAsBoolean());
    }

    // The same rule with the range and cross-dimension setting given (the GameTests check it this way: changing the
    // shared config mid-run would change it for every other Link test running at the same time).
    public static boolean inRange(GlobalPos a, GlobalPos b, long range, boolean crossDimension) {
        if (!a.dimension().equals(b.dimension())) {
            return crossDimension;
        }
        return range == 0 || a.pos().distSqr(b.pos()) <= range * range;
    }

    // Once a tick: each dirty channel's loaded receivers take their new strength. Changes this causes (a receiver feeding
    // a sender) mark channels dirty for the next tick, so each channel updates at most once a tick.
    public void flush(MinecraftServer server) {
        if (dirty.isEmpty()) {
            return;
        }
        List<Frequency.Key> keys = new ArrayList<>(dirty);
        dirty.clear();
        for (Frequency.Key key : keys) {
            Live links = live.get(key);
            if (links == null) {
                continue;
            }
            for (GlobalPos pos : List.copyOf(links.receivers)) {
                ServerLevel level = server.getLevel(pos.dimension());
                if (level != null && level.isLoaded(pos.pos()) && level.getBlockEntity(pos.pos()) instanceof RedstoneLinkBlockEntity link) {
                    link.receive(strengthFor(key, pos));
                }
            }
        }
    }
}
