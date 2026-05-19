package kolyamips.saylayglobal.service;

import kolyamips.saylayglobal.util.SafeMiniMessage;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;

public final class LoreService {
    public LoreService(kolyamips.saylayglobal.saylayglobal plugin) {}

    public List<Component> set(String input) {
        return List.of(SafeMiniMessage.parseLore(input));
    }

    public List<Component> add(List<Component> current, String input) {
        List<Component> next = new ArrayList<>(current);
        next.add(SafeMiniMessage.parseLore(input));
        return List.copyOf(next);
    }

    public List<Component> clear(List<Component> current) {
        return List.of();
    }

    public List<Component> remove(List<Component> current, int line) {
        if (line < 1 || line > current.size()) {
            throw new IllegalArgumentException("Line out of range");
        }
        List<Component> next = new ArrayList<>(current);
        next.remove(line - 1);
        return List.copyOf(next);
    }
}


