package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.util.AnimationUtil;

class MarketWish(val Filter: String, val Option: String) {
    companion object {
        private const val WAIT_SECONDS: Float = 3.0f;
    }

    private var Before: String? = null;
    private var Clicks: Int = 0;
    private var ClickedAt: Long = System.nanoTime();

    fun Next(Item: MarketItem?): MarketPress? {
        if (Item == null || Item.Choice == Before) return null;
        return MarketPress(Item, Item.ButtonTo(Option));
    }

    fun IsOver(Item: MarketItem?): Boolean {
        if (Item == null || Item.Choice == Option || Option !in Item.Options) return true;
        return AnimationUtil.SecondsSince(ClickedAt) > WAIT_SECONDS || (Clicks >= Item.Options.size && Item.Choice != Before);
    }

    fun Clicked(Item: MarketItem) {
        Before = Item.Choice;
        Clicks++;
        ClickedAt = System.nanoTime();
    }
}
