package com.greenpulse.action;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ActionCatalog {
    private final List<CampusAction> actions = List.of(
            new ActionDefinition("bike-commute", "Cycle or walk to campus", "🚲",
                    "Choose your own power instead of a short car trip.", 20, new BigDecimal("0.80"), "trip"),
            new ActionDefinition("public-transit", "Take public transit", "🚆",
                    "Swap a solo car ride for a shared campus journey.", 14, new BigDecimal("0.45"), "trip"),
            new ActionDefinition("bottle-refill", "Refill a reusable bottle", "💧",
                    "Refill and skip a single-use plastic bottle.", 5, new BigDecimal("0.08"), "refill"),
            new ActionDefinition("reusable-cup", "Bring a reusable cup", "☕",
                    "Make your coffee run a little lighter on waste.", 8, new BigDecimal("0.04"), "use"),
            new ActionDefinition("waste-sort", "Sort waste thoughtfully", "♻",
                    "Separate recycling so useful materials get another life.", 8, new BigDecimal("0.15"), "sort"),
            new ActionDefinition("compost-food", "Compost food scraps", "🌱",
                    "Keep food scraps out of landfill and feed the soil.", 10, new BigDecimal("0.25"), "portion"),
            new ActionDefinition("ewaste-dropoff", "Drop off e-waste", "🔋",
                    "Take batteries and electronics to the campus collection point.", 30, new BigDecimal("0.50"), "item"),
            new ActionDefinition("plant-native", "Plant or care for native plants", "🌿",
                    "Support campus biodiversity with a native planting.", 18, new BigDecimal("0.35"), "plant")
    );

    public List<CampusAction> getActions() {
        return actions;
    }

    public CampusAction getAction(String actionId) {
        return actions.stream()
                .filter(action -> action.id().equals(actionId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an action from the catalog."));
    }
}
