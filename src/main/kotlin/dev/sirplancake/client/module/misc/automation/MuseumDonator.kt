package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.ChatUtil;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

class MuseumGift(val ID: String, val Name: String, val Pieces: List<String>, val Names: List<String>, val Worn: List<String>);

object MuseumDonator {
    private const val HOME: String = "Your Museum";
    private const val MUSEUM: String = "Museum";
    private const val CONFIRM: String = "Confirm";
    private const val LOAD_WAIT: Long = 500L;
    private const val ANSWER_TIMEOUT: Long = 6000L;
    private const val REOPEN_RETRY: Long = 2000L;
    private const val USE_MILLIS: Long = 5000L;
    private const val REACH: Double = 2.5;
    private const val NAME_REACH: Double = 1.5;
    private const val MAX_REFUSALS: Int = 2;
    private val NPCS: List<String> = listOf("Madame Eleanor", "Curator");

    private val Refused: MutableMap<String, String> = linkedMapOf();
    private val Logged: MutableSet<String> = linkedSetOf();
    private val Reminded: MutableSet<String> = linkedSetOf();
    private var Active: Boolean = false;
    private var Paused: Boolean = false;
    private var Target: MuseumGift? = null;
    private var Confirmed: Boolean = false;
    private var Donated: Boolean = false;
    private var Count: Int = 0;
    private var Misses: Int = 0;
    private var NextAt: Long = 0L;
    private var ActedAt: Long = 0L;
    private var UsedAt: Long = 0L;
    private var SeenMenu: String = "";
    private var SeenAt: Long = 0L;
    private var ClickedMenu: String = "";
    private var ClickedSpot: Vec3? = null;
    private var ClickedAt: Long = 0L;
    private var Spot: Vec3? = null;
    private var SpotWorld: Int = 0;
    private var VisitWorld: Int = 0;

    fun RememberClick(Place: Vec3) {
        ClickedSpot = Place;
        ClickedAt = System.currentTimeMillis();
    }

    fun OnManualClose() {
        if (!Active) return;
        End("Stopped donating, you closed the menu.");
        Paused = true;
    }

    fun Hear(Name: String, Book: MuseumBook) {
        val Waiting: MuseumGift = Target ?: return;
        if (Book.Matches(Waiting.ID, Name)) Donated = true;
    }

    fun Reset() {
        Active = false;
        Paused = false;
        Target = null;
        Refused.clear();
    }

    fun Tick(Game: Minecraft, Delay: Long, Ready: () -> List<MuseumGift>, OnDone: () -> Unit) {
        val Now: Long = System.currentTimeMillis();
        if (Now < NextAt) return;
        NextAt = Now + Delay;
        if (World(Game) != VisitWorld) {
            VisitWorld = World(Game);
            Refused.clear();
        }
        val Menu: String = Menu();
        if (Menu != SeenMenu) {
            SeenMenu = Menu;
            SeenAt = Now;
        }
        val Waiting: MuseumGift? = Target;
        if (Waiting != null) return Await(Waiting, Menu, Now);
        if (Game.gui.screen() == null) return Look(Game, Now, Ready, OnDone);
        if (Menu.isEmpty() || Now - SeenAt < LOAD_WAIT) return;
        val Title: String = ExperimentMenu.Title();
        if (Title.startsWith(HOME)) RememberSpot(Game, Now);
        if (Paused || !Title.startsWith(HOME) && !(Active && Title.contains(MUSEUM))) return;
        Give(Menu, Now, Ready(), OnDone);
    }

    private fun Give(Menu: String, Now: Long, Gifts: List<MuseumGift>, OnDone: () -> Unit) {
        val Next: MuseumGift? = Gifts.firstOrNull(::IsOpen);
        if (Next == null) {
            if (!Active) return Remind(Gifts);
            ExperimentMenu.Close();
            return Complete(Gifts, OnDone);
        }
        if (!Active) {
            Active = true;
            Count = 0;
            Misses = 0;
        }
        val Place: Slot = ExperimentMenu.OwnSlots().firstOrNull {
            Entry: Slot -> ExperimentMenu.SkyBlockID(Entry.item) == Next.Pieces.first();
        } ?: return;
        LogMenu("museum");
        Log("donating " + Next.Name + " from slot " + Place.index);
        Target = Next;
        Confirmed = false;
        Donated = false;
        ActedAt = Now;
        ClickedMenu = Menu;
        ExperimentMenu.LeftClick(Place);
    }

    private fun IsOpen(Gift: MuseumGift): Boolean {
        return Gift.ID !in Refused && Gift.Worn.isEmpty();
    }

    private fun Remind(Gifts: List<MuseumGift>) {
        val Worn: List<String> = Gifts.flatMap(MuseumGift::Worn);
        Reminded.retainAll(Worn.toSet());
        if (Reminded.addAll(Worn)) ChatUtil.Send(TakeOff(Worn));
    }

    private fun TakeOff(Worn: List<String>): String {
        return "I can't donate what you're wearing, so take off your " + Worn.joinToString(" and ") + " first.";
    }

    private fun Await(Gift: MuseumGift, Menu: String, Now: Long) {
        if (Donated) {
            Count++;
            Misses = 0;
            Target = null;
            return;
        }
        if (Now - ActedAt > ANSWER_TIMEOUT) return Refuse(Gift);
        if (Confirmed || Menu.isEmpty() || Menu == ClickedMenu || Now - SeenAt < LOAD_WAIT) return;
        LogMenu("after clicking");
        val Button: Int = ExperimentMenu.Slots().indexOfFirst {
            Entry: Slot -> ExperimentMenu.Name(Entry.item).startsWith(CONFIRM);
        };
        if (Button < 0 || !Mentions(Gift)) return;
        Confirmed = true;
        ActedAt = Now;
        ExperimentMenu.Click(Button);
    }

    private fun Mentions(Gift: MuseumGift): Boolean {
        return ExperimentMenu.Slots().any {
            Entry: Slot -> (ExperimentMenu.Lore(Entry.item) + ExperimentMenu.Name(Entry.item)).any {
                Line: String -> Gift.Names.any(Line::contains);
            };
        };
    }

    private fun Refuse(Gift: MuseumGift) {
        Log("no answer for " + Gift.Name + ", confirmed " + Confirmed + ", menu " + Describe());
        Refused[Gift.ID] = Gift.Name;
        Target = null;
        Misses++;
        if (Misses < MAX_REFUSALS && ExperimentMenu.Title().contains(MUSEUM)) return;
        End("Stopped.");
        Paused = true;
    }

    private fun End(Why: String) {
        Active = false;
        Target = null;
        val Failed: String = if (Refused.isEmpty()) "" else "I couldn't donate " + Refused.values.joinToString(" and ") + ".";
        val Result: String = listOf(Why, Failed, Count.toString() + if (Count == 1) " donation made." else " donations made.").filter(String::isNotEmpty).joinToString(" ");
        Log("ended: " + Result);
        ChatUtil.Send(Result);
    }

    private fun Complete(Gifts: List<MuseumGift>, OnDone: () -> Unit) {
        val Worn: List<String> = Gifts.flatMap(MuseumGift::Worn);
        Reminded.addAll(Worn);
        End(if (Worn.isNotEmpty()) TakeOff(Worn) else if (Refused.isEmpty()) "Donated everything I crafted." else "");
        if (Count > 0) OnDone();
    }

    private fun Look(Game: Minecraft, Now: Long, Ready: () -> List<MuseumGift>, OnDone: () -> Unit) {
        if (!LooksAtNPC(Game)) {
            Paused = false;
            return;
        }
        if (Paused || Now - UsedAt < REOPEN_RETRY) return;
        val Gifts: List<MuseumGift> = Ready();
        if (Gifts.none(::IsOpen)) {
            if (Active) Complete(Gifts, OnDone) else Remind(Gifts);
            return;
        }
        UsedAt = Now;
        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(Game.options.keyUse));
    }

    private fun LooksAtNPC(Game: Minecraft): Boolean {
        val Hit: HitResult? = Game.hitResult;
        if (Hit !is EntityHitResult) return false;
        val Known: Vec3? = Spot;
        if (Known != null && SpotWorld == World(Game) && Hit.entity.boundingBox.center.distanceTo(Known) <= REACH) return true;
        val Around: List<Entity> = Game.level?.getEntities(null, Hit.entity.boundingBox.inflate(NAME_REACH)) ?: return false;
        return Around.any {
            Body: Entity -> NPCS.any(Body.name.string::contains);
        };
    }

    private fun RememberSpot(Game: Minecraft, Now: Long) {
        if (Now - ClickedAt > USE_MILLIS) return;
        Spot = ClickedSpot;
        SpotWorld = World(Game);
    }

    private fun World(Game: Minecraft): Int {
        return System.identityHashCode(Game.level);
    }

    private fun Menu(): String {
        val ID: Int = ExperimentMenu.Screen()?.menu?.containerId ?: return "";
        return ID.toString() + " " + ExperimentMenu.Title();
    }

    private fun LogMenu(Label: String) {
        if (!Logged.add(Label + " " + ExperimentMenu.Title())) return;
        Log(Label + " menu " + Describe());
    }

    private fun Describe(): String {
        return "\"" + ExperimentMenu.Title() + "\" " + ExperimentMenu.Slots().filter {
            Entry: Slot -> !ExperimentMenu.IsFiller(Entry.item);
        }.joinToString(" | ") {
            Entry: Slot -> Entry.index.toString() + " " + ExperimentMenu.Name(Entry.item) + " " + ExperimentMenu.Lore(Entry.item);
        };
    }

    private fun Log(Text: String) {
        JiggleClient.LOGGER.info("Museum Donator: {}", Text);
    }
}