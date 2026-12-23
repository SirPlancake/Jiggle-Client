package dev.sirplancake.client.hud.chat;

import dev.sirplancake.client.module.misc.render.CustomChatModule;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

object ChatTabs {
    const val HEIGHT: Float = 16.0f;
    private const val INSET: Float = 3.0f;
    private const val TEXT_INSET: Float = 6.0f;
    private const val CAP_HEIGHT: Float = 7.0f;
    private const val RADIUS: Float = 3.0f;
    private const val DOT: Float = 3.0f;
    private const val SLIDE_RATE: Float = 20.0f;
    private const val SEARCH: String = "Search";
    private const val HOVER: Int = 0x14FFFFFF;
    private const val SELECTED: Int = 0x26FFFFFF;

    private class Tab(val Channel: ChatChannel?, val Label: String, val Left: Int, val Right: Int);

    private var SlideLeft: Float = -1.0f;
    private var SlideRight: Float = -1.0f;

    fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, MouseX: Int, MouseY: Int, Opacity: Float, Seconds: Float) {
        val Tabs: List<Tab> = Layout(Left, Right);
        val High: Int = Top + ChatHUD.Scaled(INSET);
        val Low: Int = Top + ChatHUD.Scaled(HEIGHT);
        val Hovered: Tab? = if (MouseY in High..<Low) At(Tabs, MouseX) else null;
        Tabs.firstOrNull {
            Item: Tab -> Item.Channel == ChatChannels.Active();
        }?.let {
            Item: Tab ->
            val Fresh: Boolean = SlideLeft < 0.0f;
            SlideLeft = if (Fresh) (Item.Left - Left).toFloat() else ChatHUD.Ease(SlideLeft, (Item.Left - Left).toFloat(), SLIDE_RATE, Seconds);
            SlideRight = if (Fresh) (Item.Right - Left).toFloat() else ChatHUD.Ease(SlideRight, (Item.Right - Left).toFloat(), SLIDE_RATE, Seconds);
            RenderUtil.RoundedFill(Graphics, Left + SlideLeft.toInt(), High, Left + SlideRight.toInt(), Low, ChatHUD.Scaled(RADIUS), RenderUtil.WithAlpha(SELECTED, Opacity));
        };
        Tabs.forEach {
            Item: Tab ->
            val Chosen: Boolean = Item.Channel == ChatChannels.Active() || (Item.Channel == null && ChatInput.Searching);
            if (Item.Channel == null && Chosen) RenderUtil.RoundedFill(Graphics, Item.Left, High, Item.Right, Low, ChatHUD.Scaled(RADIUS), RenderUtil.WithAlpha(SELECTED, Opacity));
            if (Item === Hovered && !Chosen) RenderUtil.RoundedFill(Graphics, Item.Left, High, Item.Right, Low, ChatHUD.Scaled(RADIUS), RenderUtil.WithAlpha(HOVER, Opacity));
            val Color: Int = if (Chosen) Item.Channel?.Color ?: CustomChatModule.Accent.Value else ThemeUtil.MUTED_FOREGROUND;
            val TextLeft: Int = Item.Left + (Item.Right - Item.Left - RenderUtil.TextWidth(Item.Label, ChatHUD.Unit())) / 2;
            RenderUtil.Text(Graphics, Item.Label, TextLeft, High + (Low - High - ChatHUD.Scaled(CAP_HEIGHT)) / 2, RenderUtil.WithAlpha(Color, Opacity), ChatHUD.Unit());
            if (Item.Channel != null && ChatChannels.HasUnread(Item.Channel)) DrawDot(Graphics, Item, High, Item.Channel.Color, Opacity);
        };
    }

    fun Click(Left: Int, Right: Int, MouseX: Int): Boolean {
        val Item: Tab = At(Layout(Left, Right), MouseX) ?: return false;
        if (Item.Channel == null) ChatInput.ToggleSearch() else ChatChannels.Select(Item.Channel);
        return true;
    }

    private fun DrawDot(Graphics: GuiGraphicsExtractor, Item: Tab, High: Int, Color: Int, Opacity: Float) {
        val Size: Int = ChatHUD.Scaled(DOT);
        val Edge: Int = ChatHUD.Scaled(1.0f);
        RenderUtil.RoundedFill(Graphics, Item.Right - Size - Edge, High + Edge, Item.Right - Edge, High + Edge + Size, Size / 2, RenderUtil.WithAlpha(Color, Opacity));
    }

    private fun At(Tabs: List<Tab>, MouseX: Int): Tab? {
        return Tabs.firstOrNull {
            Item: Tab -> MouseX in Item.Left..<Item.Right;
        };
    }

    private fun Layout(Left: Int, Right: Int): List<Tab> {
        val Full: List<String> = ChatChannels.Shown().map(ChatChannel::Label) + SEARCH;
        val Inset: Int = ChatHUD.Scaled(INSET);
        val Fits: Boolean = Full.sumOf(::Width) + Inset * 2 <= Right - Left;
        val Labels: List<String> = if (Fits) Full else Full.map {
            Label: String -> if (Label == ChatChannel.PRIVATE.Label) "DM" else Label.take(1);
        };
        var Start: Int = Left + Inset;
        val Tabs: List<Tab> = ChatChannels.Shown().mapIndexed {
            Index: Int, Channel: ChatChannel ->
            val Item: Tab = Tab(Channel, Labels[Index], Start, Start + Width(Labels[Index]));
            Start = Item.Right;
            Item;
        };
        return Tabs + Tab(null, Labels.last(), Right - Inset - Width(Labels.last()), Right - Inset);
    }

    private fun Width(Label: String): Int {
        return RenderUtil.TextWidth(Label, ChatHUD.Unit()) + ChatHUD.Scaled(TEXT_INSET) * 2;
    }
}