package com.dierks.homecraft.games.clubhouse;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The name tags of a server with the TAB plugin: TAB sends its own teams and takes players out of everybody else's, so
 * {@link HideTags} alone hides nobody there. Asked by its API, by reflection (HCM needs no TAB); what the API hides is
 * forgotten when a player leaves, at {@code /tab reload} and at a restart. Without TAB, or with one whose API is another:
 * nothing (one WARN line for the latter).
 */
final class TabTags implements Veil.Tab {

    private static final String API = "me.neznamy.tab.api.TabAPI";

    /** TAB's own classes' methods, for one {@code TabAPI} class. */
    private record Ways(Method instance, Method player, Method manager, Method hidden, Method hide, Method show) {

        static Ways of(Class<?> api) throws NoSuchMethodException {
            Method player = api.getMethod("getPlayer", UUID.class);
            Method manager = api.getMethod("getNameTagManager");
            Class<?> who = player.getReturnType();
            Class<?> tags = manager.getReturnType();
            return new Ways(api.getMethod("getInstance"), player, manager, either(tags, who, "hasHiddenNameTag", "hasHiddenNametag"),
                    either(tags, who, "hideNameTag", "hideNametag"), either(tags, who, "showNameTag", "showNametag"));
        }

        /** The jar's spelling, or the wiki's. */
        private static Method either(Class<?> in, Class<?> who, String jar, String wiki) throws NoSuchMethodException {
            try {
                return in.getMethod(jar, who);
            } catch (NoSuchMethodException e) {
                return in.getMethod(wiki, who);
            }
        }
    }

    private final Supplier<Class<?>> api;
    private final Consumer<String> warn;
    /** The class {@link #ways} are of ({@code ways} null: not one this knows). */
    private Class<?> known;
    private Ways ways;
    private boolean warned;

    /** @param api TAB's {@code TabAPI} class now, {@code null} without TAB */
    TabTags(Supplier<Class<?>> api, Consumer<String> warn) {
        this.api = api;
        this.warn = warn;
    }

    static TabTags live() {
        return new TabTags(TabTags::installed, line -> Bukkit.getLogger().warning("[HomeCraftManagement] " + line));
    }

    private static Class<?> installed() {
        Plugin tab = Bukkit.getServer() == null ? null : Bukkit.getPluginManager().getPlugin("TAB");
        if (tab == null || !tab.isEnabled()) {
            return null;
        }
        try {
            return Class.forName(API, true, tab.getClass().getClassLoader());
        } catch (ClassNotFoundException e) {
            return TabTags.class; // a TAB without the API: one that has none of its methods
        }
    }

    @Override
    public Boolean hidden(UUID id) {
        return ask(id, null, false) instanceof Boolean b ? b : null;
    }

    @Override
    public boolean hide(UUID id) {
        return Boolean.TRUE.equals(ask(id, true, false));
    }

    /** Also true for one TAB doesn't know (any more): then it hides nobody. */
    @Override
    public boolean show(UUID id) {
        return Boolean.TRUE.equals(ask(id, false, true));
    }

    /** {@code hide} null: whether they are hidden. Else done ({@code true}), {@code unknown} when TAB has nobody to do it to. */
    private Object ask(UUID id, Boolean hide, boolean unknown) {
        try {
            Ways w = ways();
            Object tab = w == null ? null : w.instance().invoke(null);
            Object tags = tab == null ? null : w.manager().invoke(tab); // null: its name tags are switched off
            Object who = tags == null ? null : w.player().invoke(tab, id); // null: not loaded yet
            if (who == null) {
                return hide == null ? null : unknown;
            }
            if (hide == null) {
                return w.hidden().invoke(tags, who);
            }
            (hide ? w.hide() : w.show()).invoke(tags, who);
            return true;
        } catch (Throwable e) {
            Throwable why = e instanceof InvocationTargetException t && t.getCause() != null ? t.getCause() : e;
            if (!(why instanceof IllegalStateException)) { // (that one: it is just reloading)
                warn(why);
            }
            return null;
        }
    }

    private Ways ways() {
        Class<?> now = api.get();
        if (now != known) {
            known = now;
            ways = null;
            if (now != null) {
                try {
                    ways = Ways.of(now);
                } catch (NoSuchMethodException | LinkageError e) {
                    warn(e);
                }
            }
        }
        return ways;
    }

    private void warn(Throwable why) {
        if (!warned) {
            warned = true;
            warn.accept("the TAB plugin can't be asked to hide a name tag (" + why + "): names stay in view in Hide and Seek");
        }
    }
}
