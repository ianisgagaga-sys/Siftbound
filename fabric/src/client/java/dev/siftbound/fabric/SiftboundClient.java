package dev.siftbound.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.text.Text;

public final class SiftboundClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            boolean marked = lines.stream().anyMatch(line -> line.getString().equalsIgnoreCase("Siftbound"));
            if (marked) {
                lines.add(Text.literal("✦ Returns to your inventory after death")
                    .styled(style -> style.withColor(0xB56BFF)));
            }
        });
    }
}
