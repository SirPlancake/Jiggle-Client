package dev.sirplancake.client.hud;

import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.module.dungeons.misc.DungeonMapModule;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.util.RenderUtil;
import net.minecraft.client.Minecraft;
import kotlin.math.abs;

object PanelPush {
    private const val NEAR: Int = 48;

    fun Spot(Panel: PanelHUD): Box {
        if (!DungeonMapModule.Enabled || !Panel.Editable()) return Panel.Home();
        val Pushed: Boolean = DungeonMapHUD.Live() && Panel.Visible();
        val Panels: List<PanelHUD> = HUDManager.ELEMENTS.filterIsInstance<PanelHUD>().filter(if (Pushed) HUDElement::Visible else HUDElement::Editable);
        val Map: Box = MapBox(DungeonMapHUD.Bounds());
        val Homes: List<Box> = Follow(Map, Panels.map(PanelHUD::Home), Panels.map(::Planned), RenderUtil.ScalePixels(NEAR));
        return (if (Pushed) Spread(Map, Homes, RenderUtil.ScalePixels(PanelHUD.MARGIN)) else Homes)[Panels.indexOf(Panel)];
    }

    private fun Planned(Panel: PanelHUD): Box {
        return MapBox(if (Panel.Untouched()) intArrayOf(RenderUtil.ScalePixels(PanelHUD.MAP_WIDTH), RenderUtil.ScalePixels(PanelHUD.MAP_HEIGHT)) else DungeonMapHUD.FullBounds());
    }

    private fun MapBox(Bounds: IntArray): Box {
        return Box(DungeonMapHUD.Left(), DungeonMapHUD.Top(), Bounds[0], Bounds[1]);
    }

    fun Follow(Map: Box, Homes: List<Box>, Planned: List<Box>, Near: Int): List<Box> {
        val Spots: MutableList<Box> = Homes.toMutableList();
        for (Index: Int in Homes.indices) {
            val Next: Box = Closer(Homes[Index], Planned[Index], Map, Near);
            val Free: Boolean = Spots.indices.none {
                Other: Int -> Other != Index && Touches(Next, Spots[Other]);
            };
            if (Free) Spots[Index] = Next;
        }
        return Spots;
    }

    private fun Closer(Home: Box, Planned: Box, Map: Box, Near: Int): Box {
        val Beside: Boolean = Home.Left - Planned.Right in 0..Near && Home.Top < Planned.Bottom && Home.Bottom > Planned.Top;
        val Below: Boolean = Home.Top - Planned.Bottom in 0..Near && Home.Left < Planned.Right && Home.Right > Planned.Left;
        return At(Home, Home.Left + if (Beside) minOf(0, Map.Right - Planned.Right) else 0, Home.Top + if (Below) minOf(0, Map.Bottom - Planned.Bottom) else 0);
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
