package dev.sirplancake.client.hud;

import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.util.RenderUtil;
import net.minecraft.client.Minecraft;
import kotlin.math.abs;

object PanelPush {
    fun Spot(Panel: PanelHUD): Box {
        val Home: Box = Panel.Home();
        if (!DungeonMapHUD.Visible() || !Panel.Visible()) return Home;
        val Panels: List<PanelHUD> = HUDManager.ELEMENTS.filterIsInstance<PanelHUD>().filter(HUDElement::Visible);
        val Bounds: IntArray = DungeonMapHUD.Bounds();
        val Map: Box = Box(DungeonMapHUD.Left(), DungeonMapHUD.Top(), Bounds[0], Bounds[1]);
        return Spread(Map, Panels.map(PanelHUD::Home), RenderUtil.ScalePixels(PanelHUD.MARGIN))[Panels.indexOf(Panel)];
    }

    fun Spread(Map: Box, Homes: List<Box>, Gap: Int): List<Box> {
        val Spots: MutableList<Box> = Homes.toMutableList();
        val Settled: MutableList<Box> = mutableListOf(Map);
        val Waiting: MutableSet<Int> = Homes.indices.toMutableSet();
        while (true) {
            val Next: Int = Waiting.firstOrNull {
                Index: Int -> Settled.any {
                    Other: Box -> Touches(Spots[Index], Other);
                };
            } ?: return Spots;
            Waiting.remove(Next);
            Spots[Next] = Away(Spots[Next], Settled, Gap);
            Settled.add(Spots[Next]);
        }
    }

    private fun Away(Spot: Box, Settled: List<Box>, Gap: Int): Box {
        val Screen: Window = Minecraft.getInstance().window;
        return Settled.flatMap {
            Other: Box -> listOf(
                At(Spot, Other.Right + Gap, Spot.Top),
                At(Spot, Other.Left - Gap - Spot.Width, Spot.Top),
                At(Spot, Spot.Left, Other.Bottom + Gap),
                At(Spot, Spot.Left, Other.Top - Gap - Spot.Height)
            );
        }.filter {
            Place: Box -> Place.Left >= 0 && Place.Top >= 0 && Place.Right <= Screen.width && Place.Bottom <= Screen.height && Settled.none {
                Other: Box -> Touches(Place, Other);
            };
        }.minByOrNull {
            Place: Box -> abs(Place.Left - Spot.Left) + abs(Place.Top - Spot.Top);
        } ?: Spot;
    }

    private fun At(Spot: Box, Left: Int, Top: Int): Box {
        return Box(Left, Top, Spot.Width, Spot.Height);
    }

    private fun Touches(First: Box, Second: Box): Boolean {
        return First.Left < Second.Right && Second.Left < First.Right && First.Top < Second.Bottom && Second.Top < First.Bottom;
    }
}
